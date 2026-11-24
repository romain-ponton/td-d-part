"""Génère le dossier Word depuis le Markdown, le modèle et les figures versionnés."""
from pathlib import Path
import argparse
from copy import deepcopy
from collections import OrderedDict
import json
import re
import struct
import zipfile
import xml.etree.ElementTree as E

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'target/dossier-modelisation'
IMAGES = ROOT / 'docs/figures'
SOURCE = ROOT / 'Consignes/Modele_Dossier_de_modelisation.docx'
FINAL = ROOT / 'Consignes/Modele_Dossier_de_modelisation_PONTON_SUN_PORTAILLER.docx'
DEST = OUT / 'Dossier_VeloCite_Equipe.docx'
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--appliquer', action='store_true', help='Remplacer le dossier rempli dans Consignes après génération.')
parser.add_argument('--sortie', type=Path, help='Écrire la version de contrôle à cet emplacement.')
args = parser.parse_args()
if args.sortie:
    DEST = args.sortie.resolve()
if DEST.resolve() in (SOURCE.resolve(), FINAL.resolve()):
    parser.error('Utilisez --appliquer pour remplacer le dossier rempli ; le modèle vierge doit être conservé.')
DEST.parent.mkdir(parents=True, exist_ok=True)
CHECK_COUNT = len(re.findall(r'^\s*verifier\("', (ROOT / 'src/main/java/fr/td/Verifications.java').read_text(encoding='utf-8'), re.M))

W = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'
R = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships'
REL = 'http://schemas.openxmlformats.org/package/2006/relationships'
CT = 'http://schemas.openxmlformats.org/package/2006/content-types'
WP = 'http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing'
A = 'http://schemas.openxmlformats.org/drawingml/2006/main'
PIC = 'http://schemas.openxmlformats.org/drawingml/2006/picture'
NS = {'w': W, 'r': R, 'wp': WP, 'a': A, 'pic': PIC}
for prefix, uri in NS.items():
    E.register_namespace(prefix, uri)
E.register_namespace('dcterms', 'http://purl.org/dc/terms/')
E.register_namespace('cp', 'http://schemas.openxmlformats.org/package/2006/metadata/core-properties')


def tag(name):
    prefix, local = name.split(':')
    return '{' + NS[prefix] + '}' + local


def child(parent, element_name, **attrs):
    return E.SubElement(parent, tag(element_name), {tag(k) if ':' in k else k: str(v) for k, v in attrs.items()})


def clean(text):
    text = re.sub(r'\[([^\]]+)\]\([^)]+\)', r'\1', text)
    return text.replace('**', '')


def run(parent, text, bold=False, color=None, size=None, code=False):
    r = child(parent, 'w:r')
    props = child(r, 'w:rPr')
    child(props, 'w:rFonts', **{'w:ascii': 'Consolas' if code else 'Calibri', 'w:hAnsi': 'Consolas' if code else 'Calibri'})
    if bold:
        child(props, 'w:b')
    if color:
        child(props, 'w:color', **{'w:val': color})
    if size:
        child(props, 'w:sz', **{'w:val': size})
    if code and not size:
        child(props, 'w:sz', **{'w:val': 18})
    for i, part in enumerate(text.split('\n')):
        if i:
            child(r, 'w:br')
        t = child(r, 'w:t')
        t.set('{http://www.w3.org/XML/1998/namespace}space', 'preserve')
        t.text = part
    return r


def paragraph(text='', style='DossierNormal', bold=False, color=None, size=None, center=False):
    p = E.Element(tag('w:p'))
    pp = child(p, 'w:pPr')
    child(pp, 'w:pStyle', **{'w:val': style})
    if center:
        child(pp, 'w:jc', **{'w:val': 'center'})
    parts = re.split(r'(`[^`]+`)', clean(text))
    for part in parts:
        if not part:
            continue
        is_code = part.startswith('`') and part.endswith('`')
        run(p, part[1:-1] if is_code else part, bold, color, size, is_code)
    return p


def widths_for(rows):
    n = len(rows[0])
    if n == 9:
        return [2300, 500, 500, 500, 500, 500, 500, 650, 3688]
    if n == 2:
        return [2450, 7188]
    if n == 3:
        return [1900, 2100, 5638] if rows[0][0] == 'Règle' else [2200, 2100, 5338]
    if n == 4:
        return [650, 3450, 2650, 2888]
    if n == 5:
        return [1900, 2850, 1950, 1500, 1438]
    if n == 6:
        return [500, 1350, 1800, 2000, 1200, 2788]
    return [9638 // n] * (n - 1) + [9638 - (9638 // n) * (n - 1)]


def table(rows, widths=None, header=True):
    widths = widths or widths_for(rows)
    tbl = E.Element(tag('w:tbl'))
    props = child(tbl, 'w:tblPr')
    child(props, 'w:tblW', **{'w:w': sum(widths), 'w:type': 'dxa'})
    child(props, 'w:tblLayout', **{'w:type': 'fixed'})
    borders = child(props, 'w:tblBorders')
    for side in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        child(borders, 'w:' + side, **{'w:val': 'single', 'w:sz': 4, 'w:color': 'BFBFBF'})
    margins = child(props, 'w:tblCellMar')
    for side in ('top', 'left', 'bottom', 'right'):
        child(margins, 'w:' + side, **{'w:w': 90, 'w:type': 'dxa'})
    grid = child(tbl, 'w:tblGrid')
    for width in widths:
        child(grid, 'w:gridCol', **{'w:w': width})
    for row_index, values in enumerate(rows):
        assert len(values) == len(widths), values
        row = child(tbl, 'w:tr')
        row_props = child(row, 'w:trPr')
        child(row_props, 'w:cantSplit')
        is_header = header and row_index == 0
        if is_header:
            child(row_props, 'w:tblHeader')
        for col_index, value in enumerate(values):
            cell = child(row, 'w:tc')
            cell_props = child(cell, 'w:tcPr')
            child(cell_props, 'w:tcW', **{'w:w': widths[col_index], 'w:type': 'dxa'})
            child(cell_props, 'w:vAlign', **{'w:val': 'top'})
            if is_header or (not header and col_index == 0):
                child(cell_props, 'w:shd', **{'w:val': 'clear', 'w:fill': 'DEEAF6'})
            cell.append(paragraph(str(value), 'DossierTable', bold=is_header or (not header and col_index == 0)))
    return tbl


def blocks(text):
    lines = text.splitlines()
    result = []
    i = 0
    while i < len(lines):
        line = lines[i].strip()
        if not line:
            i += 1
            continue
        if line.startswith('!['):
            image = re.fullmatch(r'!\[([^\]]+)\]\(([^)]+)\)', line)
            if not image:
                raise ValueError('Image Markdown invalide : ' + line)
            result.append(('image', (image.group(1), Path(image.group(2)).stem)))
            i += 1
        elif line.startswith('```'):
            language = line.strip('`')
            code = []
            i += 1
            while i < len(lines) and not lines[i].strip().startswith('```'):
                code.append(lines[i])
                i += 1
            result.append(('diagram' if language == 'mermaid' else 'code', '\n'.join(code)))
            i += 1
        elif line.startswith('|'):
            rows = []
            while i < len(lines) and lines[i].strip().startswith('|'):
                values = [c.strip() for c in lines[i].strip().strip('|').split('|')]
                if not all(re.fullmatch(r':?-+:?', c) for c in values):
                    rows.append(values)
                i += 1
            result.append(('table', rows))
        elif line.startswith('### '):
            result.append(('heading', line[4:]))
            i += 1
        elif line.startswith('- '):
            result.append(('paragraph', '• ' + line[2:]))
            i += 1
        else:
            para = [line]
            i += 1
            while i < len(lines) and lines[i].strip() and not lines[i].lstrip().startswith(('|', '```', '### ', '- ')):
                para.append(lines[i].strip())
                i += 1
            result.append(('paragraph', ' '.join(para)))
    return result


OUT.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(SOURCE) as archive:
    package = {info.filename: archive.read(info.filename) for info in archive.infolist()}

original_doc = E.fromstring(package['word/document.xml'])
original_body = original_doc.find('w:body', NS)
section_properties = deepcopy(original_body.find('w:sectPr', NS))
titles = [element for element in original_body if element.tag == tag('w:p')
          and re.match(r'^[1-9]\. ', ''.join(element.itertext()))]
assert len(titles) == 9
title_texts = [''.join(t.text or '' for t in element.findall('.//w:t', NS)) for element in titles]

doc = E.Element(tag('w:document'))
body = child(doc, 'w:body')
styles = E.fromstring(package['word/styles.xml'])
styles.attrib.pop('{http://schemas.openxmlformats.org/markup-compatibility/2006}Ignorable', None)


def add_style(style_id, font_size, color='233341', bold=False, before=0, after=100, keep=False, page=False, outline=None):
    old = styles.find("w:style[@w:styleId='" + style_id + "']", NS)
    if old is not None:
        styles.remove(old)
    style = child(styles, 'w:style', **{'w:type': 'paragraph', 'w:styleId': style_id})
    child(style, 'w:name', **{'w:val': style_id})
    pp = child(style, 'w:pPr')
    child(pp, 'w:spacing', **{'w:before': before, 'w:after': after, 'w:line': 250, 'w:lineRule': 'auto'})
    if keep:
        child(pp, 'w:keepNext')
        child(pp, 'w:keepLines')
    if page:
        child(pp, 'w:pageBreakBefore')
    if outline is not None:
        child(pp, 'w:outlineLvl', **{'w:val': outline})
    rp = child(style, 'w:rPr')
    child(rp, 'w:rFonts', **{'w:ascii': 'Calibri', 'w:hAnsi': 'Calibri'})
    child(rp, 'w:sz', **{'w:val': font_size})
    child(rp, 'w:color', **{'w:val': color})
    child(rp, 'w:lang', **{'w:val': 'fr-FR'})
    if bold:
        child(rp, 'w:b')


add_style('DossierNormal', 21)
add_style('DossierTitle', 40, '1F4E79', True, after=180, keep=True)
add_style('DossierSubtitle', 24, '167D8D', True, after=200, keep=True)
add_style('DossierSection', 28, '1F4E79', True, after=150, keep=True, page=True, outline=0)
add_style('DossierSubsection', 23, '1F4E79', True, before=180, after=100, keep=True, outline=1)
add_style('DossierSmall', 18, '667584', after=100)
add_style('DossierTable', 19, after=30)
add_style('DossierCode', 16, after=0)

relationships = E.fromstring(package['word/_rels/document.xml.rels'])
image_index = 0


def picture(name, description):
    global image_index
    image_index += 1
    data = (IMAGES / (name + '.png')).read_bytes()
    width, height = struct.unpack('>II', data[16:24])
    cx, cy = 6_100_000, int(6_100_000 * height / width)
    rid = 'rIdDossierImage' + str(image_index)
    filename = 'dossier-' + name + '.png'
    package['word/media/' + filename] = data
    E.SubElement(relationships, '{' + REL + '}Relationship', {
        'Id': rid, 'Type': R + '/image', 'Target': 'media/' + filename})
    p = paragraph('', center=True)
    drawing = child(child(p, 'w:r'), 'w:drawing')
    inline = child(drawing, 'wp:inline', distT=0, distB=0, distL=0, distR=0)
    child(inline, 'wp:extent', cx=cx, cy=cy)
    child(inline, 'wp:docPr', id=100 + image_index, name=name, descr=description)
    locks = child(inline, 'wp:cNvGraphicFramePr')
    child(locks, 'a:graphicFrameLocks', noChangeAspect=1)
    graphic = child(inline, 'a:graphic')
    graphic_data = child(graphic, 'a:graphicData', uri=PIC)
    pic = child(graphic_data, 'pic:pic')
    nv = child(pic, 'pic:nvPicPr')
    child(nv, 'pic:cNvPr', id=image_index, name=filename)
    child(nv, 'pic:cNvPicPr')
    fill = child(pic, 'pic:blipFill')
    child(fill, 'a:blip', **{'r:embed': rid})
    child(child(fill, 'a:stretch'), 'a:fillRect')
    shape = child(pic, 'pic:spPr')
    transform = child(shape, 'a:xfrm')
    child(transform, 'a:off', x=0, y=0)
    child(transform, 'a:ext', cx=cx, cy=cy)
    child(child(shape, 'a:prstGeom', prst='rect'), 'a:avLst')
    body.append(p)
    body.append(paragraph(description, 'DossierSmall'))


body.append(paragraph('Dossier de modélisation', 'DossierTitle'))
body.append(paragraph('VéloCité — Romain Ponton, Raphaël Portailler et David Sun', 'DossierSubtitle'))
body.append(table([
    ['Sujet', 'VéloCité — service de vélos électriques en libre-service de Tours'],
    ['Équipe', 'Romain Ponton, Raphaël Portailler et David Sun'],
    ['Lien du code', 'https://github.com/romain-ponton/td-d-part'],
    ['Version', '24 novembre 2026 — fin du jour 3 : agrégats, domain service, policy et scénarios'],
], [2300, 7338], header=False))
body.append(paragraph('Dossier établi à partir des sujets VéloCité des jours 1, 2 et 3 et du code Java du projet. Les exemples pédagogiques et encadrés de consignes du modèle ont été retirés.'))
body.append(paragraph(f'{CHECK_COUNT} vérifications réussies, dont SC1 à SC3, l’ACL PaySûr, les deux domain services et les deux policies. Le code est découpé en un package par contexte. Les photos du mur d’Event Storming et du dessin du modèle n’ont pas été fournies : les figures sont des schémas reconstitués.'))
body.append(paragraph('Les neuf sections', 'DossierSubsection'))
body.append(table([['N°', 'Section', 'Étape']] + [[str(i), text.split('. ', 1)[1], day]
    for i, (text, day) in enumerate(zip(title_texts, ['J1', 'J1 / J2', 'J2', 'J2', 'J2 / J3', 'J3', 'J3', 'J1 / J2 / J3', 'Tout le module']), 1)],
    [650, 6500, 2488]))

markdown = (ROOT / 'docs/Dossier_modelisation.md').read_text(encoding='utf-8')
sections = list(re.finditer(r'^## ([1-9])\. (.+)$', markdown, re.M))
assert len(sections) == 9
for position, match in enumerate(sections):
    number = int(match.group(1))
    content = markdown[match.end():sections[position + 1].start() if position + 1 < len(sections) else len(markdown)]
    body.append(paragraph(title_texts[number - 1], 'DossierSection'))
    day = {1: 'Rempli au : J1', 2: 'Rempli au : J1, regroupé par contexte au J2',
           3: 'Rempli au : J2', 4: 'Rempli au : J2',
           5: 'Rempli au : J2', 6: 'Rempli au : J3',
           7: 'Rempli au : J3 — scénarios rejoués dans le code', 8: 'Rempli au : J1 (le modèle v1), puis J2 et J3',
           9: 'Rempli au : tout au long du module'}[number]
    body.append(paragraph(day, 'DossierSmall'))
    for kind, value in blocks(content):
        if kind == 'image':
            picture(value[1], value[0])
        elif kind == 'code':
            for source_line in value.splitlines():
                p = paragraph('', 'DossierCode')
                run(p, source_line, size=16, code=True)
                body.append(p)
            body.append(paragraph('', 'DossierSmall'))
        elif kind == 'heading':
            body.append(paragraph(value, 'DossierSubsection'))
            if number == 8 and value.startswith('8.1'):
                picture('modele-v1', 'Modèle v1 conservé, établi avant réception du dossier client ; le terme historique CyclisteId est conservé dans cet instantané.')
        elif kind == 'diagram':
            if number == 3:
                picture('core-domain-chart', 'Positionnement proposé des sous-domaines selon leur complexité et leur différenciation.')
            elif number == 5:
                picture('contextes-partenaires', 'Context map, partie 1 : systèmes externes et contexte d’intégrations.')
                picture('contextes-coeur', 'Context map, partie 2 : relations entre contextes métier ; chaque flèche va de U vers D.')
            elif number == 6:
                picture('modele-courant', 'Modèle courant : Usager, Vélo et Réservation comme racines ; Location comme entité interne immuable d’Usager.')
        elif kind == 'table' and number == 2 and value[0][0] == 'Contexte':
            grouped = OrderedDict()
            for row in value[1:]:
                grouped.setdefault(row[0], []).append(row[1:])
            for context, rows in grouped.items():
                body.append(paragraph('Contexte : ' + context, 'DossierSubsection'))
                body.append(table([value[0][1:]] + rows))
                body.append(paragraph('', 'DossierSmall'))
        elif kind == 'table' and number == 4 and value[0][0] == 'Canvas':
            for column in range(1, len(value[0])):
                body.append(paragraph('Contexte n° ' + str(column) + ' — ' + value[0][column], 'DossierSubsection'))
                body.append(table([['Rubrique', 'Contenu']] + [[row[0], row[column]] for row in value[1:]]))
                body.append(paragraph('', 'DossierSmall'))
        elif kind == 'table':
            if number == 8 and len(value[0]) == 1:
                value = [['N°', 'Constat de la révision après lecture du dossier client']] + [[str(i), row[0]] for i, row in enumerate(value[1:], 1)]
            body.append(table(value))
            body.append(paragraph('', 'DossierSmall'))
        elif kind == 'paragraph':
            if number == 8 and '[modele-v1.md]' in value:
                value = 'Le fichier docs/modele-v1.md conserve la première proposition réalisée avec le résumé, avant ajout du dossier client. Le diagramme v1 est reproduit ci-dessus, sans correction. Le modèle courant figure en section 6.'
            if number == 1 and value.startswith('VéloCité exploite'):
                value = value.replace('. Ses ', '.\nSes ').replace('. La supervision', '.\nLa supervision').replace('. Deux camionnettes', '.\nDeux camionnettes').replace('. Le système', '.\nLe système')
            body.append(paragraph(value))

body.append(section_properties)

def xml(element):
    return E.tostring(element, encoding='utf-8', xml_declaration=True)

package['word/document.xml'] = xml(doc)
package['word/styles.xml'] = xml(styles)
package['word/_rels/document.xml.rels'] = xml(relationships)
content_types = E.fromstring(package['[Content_Types].xml'])
if not any(e.get('Extension') == 'png' for e in content_types):
    E.SubElement(content_types, '{' + CT + '}Default', {'Extension': 'png', 'ContentType': 'image/png'})
package['[Content_Types].xml'] = xml(content_types)

header = E.Element(tag('w:hdr'))
header.append(paragraph('VéloCité — Dossier de modélisation', 'DossierSmall'))
package['word/header1.xml'] = xml(header)
footer = E.Element(tag('w:ftr'))
p = paragraph('Romain Ponton · Raphaël Portailler · David Sun     |     Page ', 'DossierSmall', center=True)
field = child(p, 'w:fldSimple', **{'w:instr': 'PAGE'})
run(field, '1', size=18)
footer.append(p)
package['word/footer1.xml'] = xml(footer)

core = E.fromstring(package['docProps/core.xml'])
DC = 'http://purl.org/dc/elements/1.1/'
CP = 'http://schemas.openxmlformats.org/package/2006/metadata/core-properties'
for uri, local, value in [(DC, 'title', 'Dossier de modélisation — VéloCité'),
                           (DC, 'creator', 'Romain Ponton ; Raphaël Portailler ; David Sun'),
                           (DC, 'subject', 'Modélisation DDD du service VéloCité'),
                           (CP, 'lastModifiedBy', 'Romain Ponton ; Raphaël Portailler ; David Sun')]:
    node = core.find('{' + uri + '}' + local)
    if node is None:
        node = E.SubElement(core, '{' + uri + '}' + local)
    node.text = value
package['docProps/core.xml'] = xml(core)

with zipfile.ZipFile(DEST, 'w', zipfile.ZIP_DEFLATED) as archive:
    for name, data in package.items():
        archive.writestr(name, data)
with zipfile.ZipFile(DEST) as archive:
    assert archive.testzip() is None
    for name in archive.namelist():
        if name.endswith('.xml') or name.endswith('.rels'):
            E.fromstring(archive.read(name))
text = '\n'.join(t.text or '' for t in doc.findall('.//w:t', NS))
assert 'Romain Ponton, Raphaël Portailler et David Sun' in text
for phrase in ('À vous', 'Exemple : MédiaTech', 'Insérez ici', 'Prénom Nom', 'Ce qui est attendu'):
    assert phrase not in text, phrase
assert image_index == 6
(OUT / 'verification_structure.json').write_text(json.dumps({
    'fichier': str(DEST), 'sections': 9, 'images': image_index,
    'tableaux': len(doc.findall('.//w:tbl', NS)), 'auteurs': ['Romain Ponton', 'Raphaël Portailler', 'David Sun'],
    'contenu_caracteres': len(text)}, ensure_ascii=False, indent=2), encoding='utf-8')
print('Document rempli et valide : 9 sections,', image_index, 'figures,', len(doc.findall('.//w:tbl', NS)), 'tableaux.')
print(DEST.name)

if args.appliquer:
    if FINAL.exists():
        backup = OUT / 'Dossier_rempli_avant_revision.docx'
        backup.write_bytes(FINAL.read_bytes())
    pending = FINAL.with_suffix('.rempli.tmp')
    try:
        pending.write_bytes(DEST.read_bytes())
        pending.replace(FINAL)
    except PermissionError as error:
        if pending.exists():
            pending.unlink()
        raise SystemExit('Fermez le dossier Word dans Consignes puis relancez avec --appliquer. La version générée reste disponible : ' + str(DEST)) from error
    print('Dossier dans Consignes actualisé.')
