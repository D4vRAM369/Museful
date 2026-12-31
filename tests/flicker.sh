#!/usr/bin/env bash
# Prueba física: con el inicio de WhatsApp en pantalla y sin tocar el móvil, la capa no debe recrearse.
# Solo lee nombres de ventanas; no captura la pantalla.
# Compara las lecturas entre sí: el número de ventanas depende de la configuración, pero deben ser siempre las mismas.
set -euo pipefail
sets=$(adb -d shell 'for i in 1 2 3 4 5 6 7 8 9 10 11 12; do echo "LECTURA"; dumpsys SurfaceFlinger --list; sleep 0.2; done' | python3 -c '
import re,sys
for part in sys.stdin.read().split("LECTURA")[1:]:
    print(" ".join(sorted(set(re.findall(r"[0-9a-f]+ Museful#(\d+)",part)))) or "ninguna")')
if ! grep -qv ninguna <<<"$sets"; then echo 'SIN CAPA: abre el inicio de WhatsApp y revisa el permiso'; exit 2; fi
different=$(sort -u <<<"$sets" | wc -l)
if (( different > 1 )); then echo "FALLO: las ventanas cambiaron con el móvil quieto; la capa parpadea"; sort <<<"$sets" | uniq -c; exit 1; fi
echo "PASS: $(head -n 1 <<<"$sets" | wc -w) ventanas estables en $(wc -l <<<"$sets") lecturas"
