#!/usr/bin/env python3
"""Génère les dessins du logo (docs/DESIGN.md) pour l'app Android.

Usage : python3 scripts/brand_assets.py  (depuis la racine du dépôt ; demande fontTools)

Symbole (logo en verre, à la façon de HeyWatchlist) : le triangle de lecture
aux coins arrondis devient un objet en verre dépoli à filet bleu ; les deux
ondes sont bleues, l'extérieure plus légère. Fond sombre à halo bleu pour
l'icône et la bannière TV. Le mot « Hey Stream » de la bannière est tracé
depuis Plus Jakarta Sans ExtraBold (police du studio).
"""

from pathlib import Path

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "android/app/src/main/res"
# Verre dépoli (blanc à 22 %), bleu d'accent, onde extérieure (bleu à 60 %), texte, fond.
GLASS, BLUE, OUTER, TEXT, BG = "#38FFFFFF", "#FF4F9CF7", "#994F9CF7", "#FFF5F5F8", "#FF0C0C0F"
# Halo bleu du fond : bleu d'accent à 40 % au centre, transparent au bord.
HALO_START, HALO_END = "#664F9CF7", "#004F9CF7"

# Boîte du symbole (unités du dessin), traits compris.
X0, Y0, X1, Y1 = 34.0, 28.5, 110.0, 91.5
WORDMARK = "Hey Stream"
# Triangle (40,38) (72,60) (40,82) élargi de 4, coins en arc de rayon 4 : le contour du verre.
TRIANGLE = (
    "M42.266,34.704 L74.266,56.704 A4,4 0 0 1 74.266,63.296 L42.266,85.296 "
    "A4,4 0 0 1 36,82 L36,38 A4,4 0 0 1 42.266,34.704 Z"
)


def symbol(fill=GLASS, edge=BLUE, inner=BLUE, outer=OUTER, indent="        "):
    return "\n".join(
        indent + line
        for line in [
            f'<path android:pathData="{TRIANGLE}" android:fillColor="{fill}"',
            f'    android:strokeColor="{edge}" android:strokeWidth="3.3" android:strokeLineJoin="round" />',
            f'<path android:pathData="M84,43 A24,24 0 0 1 84,77" android:strokeColor="{inner}"',
            '    android:strokeWidth="7.5" android:strokeLineCap="round" />',
            f'<path android:pathData="M94,33 A38,38 0 0 1 94,87" android:strokeColor="{outer}"',
            '    android:strokeWidth="7.5" android:strokeLineCap="round" />',
        ]
    )


def backdrop(width, height):
    """Fond sombre et son halo bleu, en haut à gauche (comme l'icône de HeyWatchlist)."""
    rect = f"M0,0h{width}v{height}h-{width}z"
    return "\n".join(
        [
            f'    <path android:pathData="{rect}" android:fillColor="{BG}" />',
            f'    <path android:pathData="{rect}">',
            '        <aapt:attr name="android:fillColor">',
            '            <gradient android:type="radial"',
            f'                android:centerX="{width * 30 / 108:.1f}" android:centerY="{height * 24 / 108:.1f}"',
            f'                android:gradientRadius="{max(width, height) * 84 / 108:.1f}"',
            f'                android:startColor="{HALO_START}" android:endColor="{HALO_END}" />',
            "        </aapt:attr>",
            "    </path>",
        ]
    )


def vector(comment, width, height, body):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {comment} Généré par scripts/brand_assets.py. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        # L'espace de noms aapt ne sert qu'aux dégradés (halo du fond).
        + ('    xmlns:aapt="http://schemas.android.com/aapt"\n' if "aapt:" in body else "")
        + f'    android:width="{width}dp" android:height="{height}dp"\n'
        f'    android:viewportWidth="{width}" android:viewportHeight="{height}">\n'
        f"{body}\n"
        "</vector>\n"
    )


def group(scale, tx, ty, body):
    return (
        f'    <group android:scaleX="{scale:.4f}" android:scaleY="{scale:.4f}"\n'
        f'        android:translateX="{tx:.3f}" android:translateY="{ty:.3f}">\n'
        f"{body}\n"
        "    </group>"
    )


def fitted(size, box, fill=True):
    """Symbole centré dans un carré `size`, sur `box` de sa largeur."""
    w, h = X1 - X0, Y1 - Y0
    scale = size * box / max(w, h)
    tx = size / 2 - (X0 + w / 2) * scale
    ty = size / 2 - (Y0 + h / 2) * scale
    return scale, tx, ty


def wordmark_path(font_size):
    font = TTFont(ROOT / "android/app/src/main/res/font/plus_jakarta_sans_extrabold.ttf")
    glyphs, cmap = font.getGlyphSet(), font.getBestCmap()
    upm = font["head"].unitsPerEm
    scale = font_size / upm
    tracking = -0.02 * font_size
    pen = SVGPathPen(glyphs)
    x = 0.0
    for ch in WORDMARK:
        name = cmap[ord(ch)]
        glyphs[name].draw(TransformPen(pen, (scale, 0, 0, -scale, x, 0)))
        x += glyphs[name].width * scale + tracking
    return pen.getCommands(), x - tracking


def main():
    draw = RES / "drawable"
    w, h = X1 - X0, Y1 - Y0
    (draw / "ic_logo.xml").write_text(
        vector("Logo en verre : symbole.", round(w, 1), round(h, 1), group(1, -X0, -Y0, symbol()))
    )
    # Icône adaptative : le symbole remplit le cercle du lanceur (72 dp) sans être rogné.
    (draw / "ic_launcher_background.xml").write_text(
        vector("Fond de l'icône d'app : sombre, halo bleu.", 108, 108, backdrop(108, 108))
    )
    s, tx, ty = fitted(108, 0.55)
    (draw / "ic_launcher_foreground.xml").write_text(
        vector("Icône d'app, logo en verre.", 108, 108, group(s, tx, ty, symbol()))
    )
    (draw / "ic_launcher_monochrome.xml").write_text(
        vector(
            "Icône thématique (Android 13+), logo en verre : le triangle en contour.",
            108,
            108,
            group(s, tx, ty, symbol("#00000000", "#FFFFFFFF", "#FFFFFFFF", "#FFFFFFFF")),
        )
    )
    # Bannière Android TV 320 × 180 : symbole et mot, centrés.
    font_size = 31
    path, text_w = wordmark_path(font_size)
    sym_h = 72
    sym_s = sym_h / h
    sym_w = w * sym_s
    gap = 16
    left = (320 - (sym_w + gap + text_w)) / 2
    banner = "\n".join(
        [
            backdrop(320, 180),
            group(sym_s, left - X0 * sym_s, 90 - sym_h / 2 - Y0 * sym_s, symbol()),
            f'    <group android:translateX="{left + sym_w + gap:.3f}" android:translateY="{90 + font_size * 0.36:.3f}">',
            f'        <path android:pathData="{path}" android:fillColor="{TEXT}" />',
            "    </group>",
        ]
    )
    (draw / "banner.xml").write_text(vector("Bannière Android TV, logo en verre.", 320, 180, banner))


if __name__ == "__main__":
    main()
