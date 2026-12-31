<p align="center"><b>English</b> · <a href="README-ES.md">Español</a></p>

<p align="center">
  <img src="assets/banner-en.png" alt="Museful: if they stay, let them be useful. Notes and reminders in WhatsApp." width="100%">
</p>

<h1 align="center">Museful</h1>

<p align="center">
  <a href="https://github.com/D4vRAM369/Museful/releases/latest"><img alt="Latest version" src="https://img.shields.io/github/v/release/D4vRAM369/Museful?color=25644C&label=version"></a>
  <img alt="Android 11 or later" src="https://img.shields.io/badge/Android-11%2B-25644C">
  <img alt="No Internet permission" src="https://img.shields.io/badge/Internet-no%20permission-25644C">
  <a href="LICENSE"><img alt="GPL-3.0 license" src="https://img.shields.io/badge/license-GPL--3.0-25644C"></a>
</p>

<p align="center">
  <a href="#why-it-exists">Why it exists</a> ·
  <a href="#which-version-to-download">Download</a> ·
  <a href="#installation">Install</a> ·
  <a href="#privacy-and-permissions">Privacy</a> ·
  <a href="#known-limits">Limits</a> ·
  <a href="#building">Build</a>
</p>

**Two buttons of your own over the Meta AI and Muse buttons in WhatsApp.**

Museful covers them with whatever you choose: a note, a reminder or another app. It does not modify WhatsApp, needs no root and has no Internet access.

> Museful is an independent project. It is not affiliated with WhatsApp or Meta, and it does not turn off their AI: it only covers the two buttons.
>
> **The app's interface is in Spanish only for now.** This page gives the Spanish name of each option.

## Why it exists

I was fed up with the Meta AI and Muse icons, and my first idea was the simplest one: get rid of them.

With root, you can. Several projects already do it, such as [**FuckMetaX**](https://github.com/fzer0x/FuckMetaX) by [@fzer0x](https://github.com/fzer0x), which works great. But my main phone is not rooted and, with a locked bootloader, the options are far more limited.

So I turned the idea around: if I could not remove them, I could at least stop seeing them and make them useful. That is how Museful was born: *Muse* + *useful*.

> **Is your phone rooted?** Use FuckMetaX: it is an Xposed module that disables Meta AI inside WhatsApp. Museful is for those who cannot go that far.

## What it looks like

| Your tools | The two buttons | What each one does |
| :---: | :---: | :---: |
| <img src="assets/inicio.png" alt="Museful home screen with Secure Notes, RemindMe, Chat sin guardar and Respuestas rápidas" width="250"> | <img src="assets/botones.png" alt="Personal profile: Secure Notes on top, over Meta AI, and RemindMe below, over Muse" width="250"> | <img src="assets/opciones.png" alt="List of seven options for the Meta AI button" width="250"> |

These are screenshots of the app. The WhatsApp screen in the banner is a recreation, so that nobody's chats are shown.

## What you can put on each button

| Option | In the app | What it does |
| --- | --- | --- |
| **Secure Notes** | Secure Notes | Encrypted notes. They open with your fingerprint or PIN and lock when you leave. |
| **RemindMe** | RemindMe | Alerts you at the time you choose without showing the text in the notification. |
| **Unsaved chat** | Chat sin guardar | Message a number without adding it to your contacts. |
| **Quick replies** | Respuestas rápidas | Pick one of your phrases, edit it and send it to any chat. |
| **Open app** | Abrir aplicación | Opens the installed app you choose. |
| **Remove button** | Quitar botón | Covers it with WhatsApp's background color. |
| **Keep WhatsApp's** | Dejar el de WhatsApp | Leaves it as it is. |

There are three profiles (Personal, WhatsApp and A tu gusto, "your way"), each with its own pair of buttons. You can also open the tools from the app itself.

## Which version to download

| Version | Who it is for | Accessibility |
| --- | --- | --- |
| **Full** (`Museful-….apk`) | You want the two buttons over WhatsApp | Required |
| **Basic** (`Museful-…-basic.apk`) | You only want the tools | Does not include that service |

The full version installs over the basic one and keeps your data. You cannot have both at once.

## Installation

You need Android 11 or later.

1. Download the APK from [Releases](https://github.com/D4vRAM369/Museful/releases/latest).
2. Open it on your phone. Android will ask for permission to install from your browser or file manager.
3. Open Museful and follow the introduction.
4. In the full version, turn on the Museful service in the Accessibility settings.

If Android does not let you turn on the service, open **Settings → Apps → Museful**, tap the three-dot menu and choose **Allow restricted settings**. Android sets this limit on apps installed from outside a store.

**Play Protect may block the full version** because it declares an accessibility service. You do not need to turn Play Protect off: you can use the basic version, or install the full one from a computer with USB debugging enabled:

```bash
adb install -r Museful-<version>.apk
```

### Verify the APK

Compare the SHA-256 fingerprint of the signing certificate with this one:

```text
c6863c829b122d841f538c6479e939c7d76c3809f0ee558fd3e73e393c846e75
```

```bash
apksigner verify --print-certs Museful-<version>.apk
```

### Updating

Install the new APK over the old one: your data is kept. Museful has no Internet access, so it cannot tell you about new versions. To find out, choose **Watch → Custom → Releases** on this page.

## Privacy and permissions

The Accessibility permission is broad: it allows reading the active window, including your conversations. Museful uses it only to find the two buttons and place itself over them. It does not record conversations and, without Internet permission, it cannot send anything on its own. The code is here for you to check, above all [`MuseService.java`](app/src/layer/java/io/github/d4vram369/museful/MuseService.java).

| Permission | What for |
| --- | --- |
| Accessibility (full version only) | Finding the two buttons and drawing over them |
| Notifications | Showing reminders |
| Exact alarms | Alerting you at the chosen time |
| Run at startup | Scheduling reminders again after a restart |
| Biometrics | Opening your notes with your fingerprint |

You can pause the buttons from the app at any time without removing the permission.

### How your data is stored

- **Notes:** encrypted with AES-256-GCM. The key lives in the Android Keystore and requires your fingerprint or screen lock. The session closes when you leave or after 55 seconds; if you were writing, the draft is kept encrypted.
- **Reminders:** encrypted with a different key that does not ask for your fingerprint, so that Museful can alert you in the background. The list opens without authentication, so do not use it for secrets.
- **Screenshots:** blocked in notes, reminders, unsaved chat, quick replies and backup.

Encryption does not protect a phone that is already compromised, nor what your keyboard may record.

## Backup

**Uninstalling Museful deletes everything that is not in an exported backup.** Make one from **Copia de seguridad → Exportar o importar** (Backup → Export or import).

The backup holds your notes, reminders, phrases and settings in a file encrypted with a password you choose. Importing it adds its content to what you already have, without deleting or duplicating anything. Settings are replaced.

**If you forget the password, nobody can open the backup.**

## Known limits

- **It depends on WhatsApp's layout.** If an update changes the screen and Museful does not recognize it, the buttons are not placed.
- **Tested on a single phone:** Pixel 9a with Android 17. Other models and versions may behave differently.
- **WhatsApp Business** does not work with the buttons.
- **The buttons do not move your chats,** so they may cover the time of one of them.
- **The original buttons may show for an instant** when you go back from Updates to Chats, and also in Recents. On Android 13 or earlier, also when unlocking the phone.
- **With TalkBack** the buttons work, but the original ones show when you switch tabs.
- **Force-stopping** Museful cancels scheduled reminders.
- **The interface is in Spanish only.**

## Building

You need JDK 21 and Android SDK 36. The app is written in Java and has no external dependencies.

```bash
git clone https://github.com/D4vRAM369/Museful.git
cd Museful
./gradlew :app:assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug/`. Its signature differs from the official one: to install it you must uninstall Museful first, so export a backup before you do.

To run the checks:

```bash
bash test-host.sh
python3 tests/colors_check.py
./gradlew :app:lintDebug
```

| Folder | Contents |
| --- | --- |
| `app/src/main` | The app and its tools |
| `app/src/layer` | The service that places the buttons; the basic version does not compile it |
| `tests` | Tests that run on the computer |

## Contributing

If the buttons stop appearing or the original ones show through, open an [issue](https://github.com/D4vRAM369/Museful/issues), in English or Spanish, with your phone, your Android and WhatsApp versions, and the steps to reproduce it. **Do not upload screenshots that show your conversations.**

## License

Copyright © 2026 D4vRAM369.

Museful is free software under the [GNU GPL v3.0](LICENSE). You can use, study, modify and share it. If you distribute a modified version, you must also offer its source code under the same license. It comes with no warranty.
