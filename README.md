<p align="center">
  <img src="assets/banner.png" alt="Museful: si se quedan, que sirvan. Notas y recordatorios en WhatsApp." width="100%">
</p>

<h1 align="center">Museful</h1>

<p align="center">
  <a href="https://github.com/D4vRAM369/Museful/releases/latest"><img alt="Última versión" src="https://img.shields.io/github/v/release/D4vRAM369/Museful?color=25644C&label=versi%C3%B3n"></a>
  <img alt="Android 11 o posterior" src="https://img.shields.io/badge/Android-11%2B-25644C">
  <img alt="Sin permiso de Internet" src="https://img.shields.io/badge/Internet-sin%20permiso-25644C">
  <a href="LICENSE"><img alt="Licencia GPL-3.0" src="https://img.shields.io/badge/licencia-GPL--3.0-25644C"></a>
</p>

<p align="center">
  <a href="#por-qué-existe">Por qué existe</a> ·
  <a href="#qué-versión-descargar">Descargar</a> ·
  <a href="#instalación">Instalar</a> ·
  <a href="#privacidad-y-permisos">Privacidad</a> ·
  <a href="#límites-conocidos">Límites</a> ·
  <a href="#compilar">Compilar</a> ·
  <a href="#in-english">English</a>
</p>

**Dos botones tuyos encima de los de Meta AI y Muse en WhatsApp.**

Museful los tapa con lo que tú elijas: una nota, un recordatorio u otra app. No modifica WhatsApp, no necesita root y no tiene acceso a Internet.

> Museful es un proyecto independiente. No tiene relación con WhatsApp ni con Meta, y no desactiva su IA: solo tapa sus dos botones.

## Por qué existe

Estaba harto de los iconos de Meta AI y Muse, y mi primera idea fue la más simple: eliminarlos y ya.

Con root se puede. Ya hay varios proyectos que lo hacen, como [**FuckMetaX**](https://github.com/fzer0x/FuckMetaX), de [@fzer0x](https://github.com/fzer0x), que funciona genial. Pero mi móvil principal no tiene root y, con el bootloader bloqueado, las posibilidades son mucho más limitadas.

Así que le di la vuelta: si no podía quitarlos, al menos podía dejar de verlos y convertirlos en algo útil. Así nació Museful: *Muse* + *useful*, «útil» en inglés.

> **¿Tienes root?** Usa FuckMetaX: es un módulo de Xposed que desactiva Meta AI dentro de WhatsApp. Museful es para quien no puede llegar hasta ahí.

## Cómo se ve

| Tus herramientas | Los dos botones | Qué hace cada uno |
| :---: | :---: | :---: |
| <img src="assets/inicio.png" alt="Portada de Museful con Secure Notes, RemindMe, Chat sin guardar y Respuestas rápidas" width="250"> | <img src="assets/botones.png" alt="Perfil Personal: Secure Notes arriba, sobre Meta AI, y RemindMe abajo, sobre Muse" width="250"> | <img src="assets/opciones.png" alt="Lista de siete opciones para el botón de Meta AI" width="250"> |

Son capturas de la app. El WhatsApp del banner es una recreación, para no enseñar chats de nadie.

## Qué puedes poner en cada botón

| Opción | Qué hace |
| --- | --- |
| **Secure Notes** | Notas cifradas. Se abren con huella o PIN y se bloquean al salir. |
| **RemindMe** | Te avisa a la hora que elijas sin enseñar el texto en la notificación. |
| **Chat sin guardar** | Escribe a un número sin añadirlo a tus contactos. |
| **Respuestas rápidas** | Elige una frase tuya, retócala y mándala al chat que quieras. |
| **Abrir aplicación** | Abre la app instalada que elijas. |
| **Quitar botón** | Lo tapa con el color de fondo de WhatsApp. |
| **Dejar el de WhatsApp** | Se queda como está. |

Hay tres perfiles (Personal, WhatsApp y A tu gusto), cada uno con su pareja de botones. Las herramientas también se abren desde la propia app.

## Qué versión descargar

| Versión | Para quién | Accesibilidad |
| --- | --- | --- |
| **Completa** (`Museful-….apk`) | Quieres los dos botones sobre WhatsApp | La necesita |
| **Basic** (`Museful-…-basic.apk`) | Solo quieres las herramientas | No incluye ese servicio |

La completa se instala encima de la basic y conserva tus datos. No pueden estar las dos a la vez.

## Instalación

Necesitas Android 11 o posterior.

1. Descarga el APK desde [Releases](https://github.com/D4vRAM369/Museful/releases/latest).
2. Ábrelo en el móvil. Android te pedirá permiso para instalar desde el navegador o el gestor de archivos.
3. Abre Museful y sigue la introducción.
4. En la versión completa, activa el servicio de Museful en los ajustes de Accesibilidad.

Si Android no te deja activar el servicio, abre **Ajustes → Aplicaciones → Museful**, toca el menú de tres puntos y elige **Permitir ajustes restringidos**. Android pone ese límite a las apps instaladas fuera de una tienda.

**Play Protect puede bloquear la versión completa** porque declara un servicio de accesibilidad. No hace falta que desactives Play Protect: puedes usar la basic o instalar la completa desde un ordenador, con la depuración USB activada:

```bash
adb install -r Museful-<versión>.apk
```

### Comprobar el APK

Compara la huella SHA-256 del certificado de firma con esta:

```text
c6863c829b122d841f538c6479e939c7d76c3809f0ee558fd3e73e393c846e75
```

```bash
apksigner verify --print-certs Museful-<versión>.apk
```

### Actualizar

Instala el APK nuevo encima: conserva tus datos. Como Museful no tiene acceso a Internet, no puede avisarte de las versiones nuevas. Para enterarte, pulsa **Watch → Custom → Releases** en esta página.

## Privacidad y permisos

El permiso de Accesibilidad es amplio: permite consultar la ventana activa, también tus conversaciones. Museful lo usa solo para localizar los dos botones y colocarse encima. No registra conversaciones y, como no tiene permiso de Internet, no puede enviar nada por su cuenta. El código está aquí para que lo compruebes, sobre todo [`MuseService.java`](app/src/layer/java/io/github/d4vram369/museful/MuseService.java).

| Permiso | Para qué |
| --- | --- |
| Accesibilidad (solo la completa) | Localizar los dos botones y ponerse encima |
| Notificaciones | Mostrar los recordatorios |
| Alarmas exactas | Avisarte a la hora elegida |
| Iniciar con el móvil | Volver a programar los avisos tras reiniciar |
| Biometría | Abrir tus notas con la huella |

Puedes pausar los botones cuando quieras desde la app, sin quitar el permiso.

### Cómo se guardan tus datos

- **Notas:** cifradas con AES-256-GCM. La clave está en Android Keystore y exige huella o el bloqueo de pantalla. La sesión se cierra al salir o a los 55 segundos; si estabas escribiendo, el borrador se conserva cifrado.
- **Recordatorios:** cifrados con otra clave que no pide huella, para poder avisarte en segundo plano. Su lista se abre sin autenticación, así que no la uses para secretos.
- **Capturas:** bloqueadas en las notas, los recordatorios, el chat sin guardar, las respuestas rápidas y la copia de seguridad.

El cifrado no protege un móvil ya comprometido ni lo que registre tu teclado.

## Copia de seguridad

**Al desinstalar Museful se pierde todo lo que no esté en una copia exportada.** Haz una desde **Copia de seguridad → Exportar o importar**.

La copia incluye notas, recordatorios, frases y ajustes en un archivo cifrado con la contraseña que elijas. Al importarla, el contenido se suma al que ya tienes, sin borrar ni repetir nada. Los ajustes sí se sustituyen.

**Si olvidas la contraseña, nadie puede abrir la copia.**

## Límites conocidos

- **Depende del diseño de WhatsApp.** Si una actualización cambia la pantalla y Museful no la reconoce, no coloca los botones.
- **Probado en un solo móvil:** Pixel 9a con Android 17. Otros modelos y versiones pueden comportarse distinto.
- **WhatsApp Business** no es compatible con los botones.
- **Los botones no mueven tus chats,** así que pueden cubrir la hora de alguno.
- **Los originales pueden verse un instante** al volver con «atrás» de Novedades a Chats, y también en Recientes. En Android 13 o anterior, además, al desbloquear el móvil.
- **Con TalkBack** los botones funcionan, pero los originales se ven al cambiar de pestaña.
- **Forzar la detención** de Museful cancela los avisos programados.
- **La interfaz está solo en español.**

## Compilar

Necesitas JDK 21 y Android SDK 36. La app está escrita en Java y no usa dependencias externas.

```bash
git clone https://github.com/D4vRAM369/Museful.git
cd Museful
./gradlew :app:assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`. Lleva una firma distinta a la oficial: para instalarlo tienes que desinstalar antes Museful, así que exporta primero una copia.

Para pasar las comprobaciones:

```bash
bash test-host.sh
python3 tests/colors_check.py
./gradlew :app:lintDebug
```

| Carpeta | Contenido |
| --- | --- |
| `app/src/main` | La app y sus herramientas |
| `app/src/layer` | El servicio que coloca los botones; la basic no lo compila |
| `tests` | Pruebas que se ejecutan en el ordenador |

## Contribuir

Si los botones dejan de aparecer o los originales asoman, abre una [incidencia](https://github.com/D4vRAM369/Museful/issues) con tu móvil, tu versión de Android, la de WhatsApp y los pasos para repetirlo. **No subas capturas donde se vean tus conversaciones.**

## Licencia

Copyright © 2026 D4vRAM369.

Museful es software libre bajo la [GNU GPL v3.0](LICENSE). Puedes usarlo, estudiarlo, modificarlo y compartirlo. Si distribuyes una versión modificada, tienes que ofrecer también su código con la misma licencia. Se entrega sin garantía.

## In English

Museful is an Android app that places two buttons of your own over the Meta AI and Muse buttons in WhatsApp: encrypted notes, private reminders, a chat with an unsaved number, quick replies or any app you choose. I was fed up with those two icons and wanted them gone. With root you can do that: [FuckMetaX](https://github.com/fzer0x/FuckMetaX) by [@fzer0x](https://github.com/fzer0x) works great. My main phone is not rooted, so I turned them into something useful instead.

Museful does not modify WhatsApp, needs no root and has no Internet permission. The full version uses an accessibility service only to find those two buttons and draw over them. The interface is in Spanish only.

Museful is an independent project, not affiliated with WhatsApp or Meta. It covers the buttons; it does not turn off their AI.
