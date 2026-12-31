#!/usr/bin/env python3
"""Comprueba que los textos se leen en claro y en oscuro (contraste WCAG AA, 4,5:1)."""
import pathlib, xml.etree.ElementTree as ET
RES = pathlib.Path(__file__).parent.parent / "app/src/main/res"
load = lambda d: {c.get("name"): c.text for c in ET.parse(RES / d / "colors.xml").getroot()}
light = load("values"); dark = {**light, **load("values-night")}
PAIRS = [("text","bg"),("text","card"),("muted","bg"),("muted","card"),("primary","bg"),("on_primary","primary"),
         ("on_ai","ai"),("text","line"),("card","chat"),("on_slot_top","slot_top"),("on_slot_bottom","slot_bottom")]
def lum(h):
    v = [int(h[i:i+2],16)/255 for i in (1,3,5)]
    v = [x/12.92 if x <= .04045 else ((x+.055)/1.055)**2.4 for x in v]
    return .2126*v[0]+.7152*v[1]+.0722*v[2]
# Un color que solo cambie en un modo es un olvido, salvo los fijos de los dos botones.
assert {k for k in light if "slot" not in k} == set(load("values-night")), "faltan colores en un modo"
for mode, c in (("claro",light),("oscuro",dark)):
    for a, b in PAIRS:
        x, y = sorted((lum(c[a]),lum(c[b])),reverse=True); r = (x+.05)/(y+.05)
        assert r >= 4.5, f"{mode}: {a} sobre {b} = {r:.2f}"
print("PASS:", len(PAIRS)*2, "parejas de color legibles")
