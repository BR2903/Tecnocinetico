"""Genera Tecnocinetico_Lore.pdf (raíz del repo) a partir de LORE.md.

Uso (desde forge-1.20.1-47.4.10-mdk):  python tools/lore_pdf.py
Necesita reportlab. Entiende el Markdown que usa LORE.md: títulos #/##/###, párrafos, listas "- ", citas "> ",
tablas "|", separadores "---", **negrita**, *cursiva* y `código`. Fuentes Georgia/Segoe de Windows (si faltan,
Helvetica). Estilo: grafito con acentos rojos del Capataz.
"""
import re
from pathlib import Path
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (HRFlowable, ListFlowable, ListItem, PageBreak, Paragraph, SimpleDocTemplate, Spacer,
                                Table, TableStyle)

ROOT = Path(__file__).resolve().parents[2]
SRC, OUT = ROOT / "LORE.md", ROOT / "Tecnocinetico_Lore.pdf"
RED, INK, GREY = colors.HexColor("#B3261E"), colors.HexColor("#1F2125"), colors.HexColor("#5A5E66")

FONTS = {"body": "Helvetica", "bold": "Helvetica-Bold", "italic": "Helvetica-Oblique", "head": "Helvetica-Bold"}
try:
    win = Path("C:/Windows/Fonts")
    for name, file in (("Georgia", "georgia.ttf"), ("Georgia-Bold", "georgiab.ttf"), ("Georgia-Italic", "georgiai.ttf"),
                       ("Georgia-BoldItalic", "georgiaz.ttf"), ("Segoe-Bold", "segoeuib.ttf")):
        pdfmetrics.registerFont(TTFont(name, str(win / file)))
    pdfmetrics.registerFontFamily("Georgia", normal="Georgia", bold="Georgia-Bold", italic="Georgia-Italic",
                                  boldItalic="Georgia-BoldItalic")
    FONTS = {"body": "Georgia", "bold": "Georgia-Bold", "italic": "Georgia-Italic", "head": "Segoe-Bold"}
except Exception:
    pass

S = {
    "title": ParagraphStyle("t", fontName=FONTS["head"], fontSize=30, leading=36, textColor=INK, alignment=TA_CENTER, spaceAfter=6),
    "sub": ParagraphStyle("s", fontName=FONTS["italic"], fontSize=11, leading=15, textColor=GREY, alignment=TA_CENTER, spaceAfter=18),
    "h2": ParagraphStyle("h2", fontName=FONTS["head"], fontSize=17, leading=22, textColor=RED, spaceBefore=14, spaceAfter=8),
    "h3": ParagraphStyle("h3", fontName=FONTS["head"], fontSize=13, leading=17, textColor=INK, spaceBefore=10, spaceAfter=6),
    "p": ParagraphStyle("p", fontName=FONTS["body"], fontSize=10.5, leading=15.5, textColor=INK, spaceAfter=7),
    "quote": ParagraphStyle("q", fontName=FONTS["italic"], fontSize=11, leading=16, textColor=RED, leftIndent=18,
                            rightIndent=18, spaceBefore=4, spaceAfter=10),
    "cell": ParagraphStyle("c", fontName=FONTS["body"], fontSize=9.5, leading=13, textColor=INK),
    "foot": ParagraphStyle("f", fontName=FONTS["italic"], fontSize=9, leading=13, textColor=GREY),
}


def inline(t):
    t = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    t = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", t)
    t = re.sub(r"(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])", r"<i>\1</i>", t)
    t = re.sub(r"`(.+?)`", r'<font color="#5A5E66">\1</font>', t)
    return t


def build():
    lines = SRC.read_text(encoding="utf-8").splitlines()
    story, para, bullets, quote, table = [], [], [], [], []
    first_h2 = True

    def flush():
        nonlocal para, bullets, quote, table
        if para:
            story.append(Paragraph(inline(" ".join(para)), S["p"]))
        if bullets:
            story.append(ListFlowable([ListItem(Paragraph(inline(b), S["p"]), leftIndent=14, value="•") for b in bullets],
                                      bulletType="bullet", bulletColor=RED, leftIndent=14))
        if quote:
            story.append(Paragraph(inline(" ".join(quote)), S["quote"]))
        if table:
            rows = [[Paragraph(inline(c.strip()), S["cell"]) for c in r.strip().strip("|").split("|")] for r in table
                    if not re.match(r"^\|[\s\-|]+\|$", r.strip())]
            tb = Table(rows, colWidths=[3.6 * cm, 12.4 * cm], hAlign="LEFT")
            tb.setStyle(TableStyle([("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#ECECEE")),
                                    ("LINEBELOW", (0, 0), (-1, -1), 0.4, colors.HexColor("#C9CBD0")),
                                    ("VALIGN", (0, 0), (-1, -1), "TOP"), ("TOPPADDING", (0, 0), (-1, -1), 4),
                                    ("BOTTOMPADDING", (0, 0), (-1, -1), 4)]))
            story.extend([tb, Spacer(1, 8)])
        para, bullets, quote, table = [], [], [], []

    for raw in lines:
        line = raw.rstrip()
        if line.startswith("# "):
            flush()
            story.extend([Spacer(1, 5 * cm), Paragraph(inline(line[2:].split("—")[0].strip()), S["title"])])
        elif line.startswith("## "):
            flush()
            if not first_h2:
                story.append(PageBreak())
            first_h2 = False
            story.append(Paragraph(inline(line[3:]), S["h2"]))
            story.append(HRFlowable(width="100%", thickness=1, color=RED, spaceAfter=8))
        elif line.startswith("### "):
            flush()
            story.append(Paragraph(inline(line[4:]), S["h3"]))
        elif line.strip() == "---":
            flush()
            story.append(Spacer(1, 10))
        elif line.startswith("> "):
            if para or bullets:
                flush()
            quote.append(line[2:])
        elif line.startswith("|"):
            table.append(line)
        elif line.startswith("- "):
            if para or quote:
                flush()
            bullets.append(line[2:])
        elif line.startswith("  ") and bullets:
            bullets[-1] += " " + line.strip()
        elif not line.strip():
            flush()
        elif line.startswith("*") and line.endswith("*") and story and len(story) <= 3:
            story.append(Paragraph(inline(line.strip("*")), S["sub"]))
        else:
            if bullets or quote:
                flush()
            para.append(line)
    flush()

    def page(c, doc):
        c.saveState()
        c.setFillColor(RED)
        c.rect(0, A4[1] - 0.35 * cm, A4[0], 0.35 * cm, fill=1, stroke=0)
        c.setFont(FONTS["body"], 8)
        c.setFillColor(GREY)
        c.drawString(2 * cm, 1.2 * cm, "TECNOCINÉTICO · El lore")
        c.drawRightString(A4[0] - 2 * cm, 1.2 * cm, str(doc.page))
        c.restoreState()

    SimpleDocTemplate(str(OUT), pagesize=A4, leftMargin=2.5 * cm, rightMargin=2.5 * cm, topMargin=2.2 * cm,
                      bottomMargin=2.2 * cm, title="Tecnocinético — El lore", author="Bryan Amaya").build(
        story, onFirstPage=page, onLaterPages=page)
    print("ok", OUT)


if __name__ == "__main__":
    build()
