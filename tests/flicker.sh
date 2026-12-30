#!/usr/bin/env bash
# Prueba física: con el inicio de WhatsApp en pantalla y sin tocar el móvil, la capa no debe recrearse.
# Solo lee nombres de ventanas; no captura la pantalla.
set -euo pipefail
ids=$(adb -d shell 'for i in 1 2 3 4 5 6 7 8 9 10 11 12; do dumpsys SurfaceFlinger --list; sleep 0.2; done' \
    | grep -oE '[0-9a-f]+ Museful#[0-9]+' | sort -u || true)
count=$(grep -c . <<<"$ids" || true)
if (( count == 0 )); then echo 'SIN CAPA: abre el inicio de WhatsApp y revisa el permiso'; exit 2; fi
if (( count > 2 )); then echo "FALLO: $count ventanas distintas en unos segundos; la capa parpadea"; exit 1; fi
echo "PASS: $count ventanas estables"
