# Museful · Alpha 0.3.1

Museful es una aplicación independiente de Android que pone dos accesos personales sobre los botones del asistente y Muse en el inicio de WhatsApp. Usa la accesibilidad de Android y no modifica los APK de WhatsApp.

Esta primera versión ofrece Secure Notes, RemindMe, chat por número, respuestas rápidas con frases propias y acceso a una aplicación instalada. Los perfiles Personal, WhatsApp y A tu gusto guardan combinaciones independientes. Cada botón de WhatsApp se puede reemplazar, tapar o dejar como está. Los botones no cambian la posición de los chats. El modo discreto, traductor, QR, calculadora y división de gastos del mockup no están implementados en esta alpha.

La introducción explica de dónde nace la app y todo lo que hace. Se puede repetir desde la pantalla principal. «Aspecto de Museful» cambia las pantallas entre sistema, claro y oscuro, sin afectar a la capa sobre WhatsApp.

## Instalación manual

Requiere Android 11 o posterior. El paquete provisional es io.github.d4vram369.museful. La APK de entrega es una compilación release no depurable, firmada con una clave local de desarrollo privada. No es una publicación en una tienda.

Instala únicamente Museful, sin desinstalar ni reemplazar WhatsApp.

```bash
adb devices -l
adb -d install -r Museful-0.3.1-alpha.apk
adb -d shell am start -n io.github.d4vram369.museful/.HomeActivity
```

En Museful puedes abrir las notas y recordatorios sin accesibilidad. Para probar los botones, abre sus ajustes de accesibilidad y autoriza el servicio manualmente tras leer la descripción. Android puede exigir autorizar ajustes restringidos para una app instalada fuera de una tienda. No se modifica esa autorización mediante ADB. El interruptor de la aplicación permite pausar la capa.

El detector exige la presencia de fab_third, extended_mini_fab, fab y search_bar_inner_layout de com.whatsapp, con geometría coherente. Si no reconoce la pantalla, no coloca botones. Necesita validación física con tu versión de WhatsApp, el teclado y el tamaño de letra elegido. La capa se retira al bloquear el dispositivo o cambiar de aplicación. Su funcionamiento con TalkBack todavía no está verificado.

## Secure Notes

Las notas se guardan en un fichero AES-256-GCM. La clave permanece en Android Keystore y exige biometría fuerte o credencial del dispositivo con autorización temporal. La interfaz se bloquea al perder el foco de actividad y tras unos 55 segundos de uso. La ventana impide capturas mediante FLAG_SECURE. No se guardan borradores automáticamente.

No hay copia ni exportación en esta versión. Desinstalar, borrar datos o perder la clave puede hacer irrecuperables las notas. Los errores de clave o de autenticación del fichero no borran ni reemplazan la bóveda. No guardes información importante antes de probar el desbloqueo, guardado y bloqueo en el dispositivo.

Desde una nota nueva, «Recordarme» guarda primero el texto y abre un recordatorio de título genérico. El texto de la nota no viaja en el Intent ni en la notificación. Esta alpha no implementa enlaces persistentes entre cada nota y su aviso.

El teclado es una aplicación externa al almacenamiento de Museful. Se solicita que no aprenda del contenido, pero su comportamiento depende del teclado. El cifrado y FLAG_SECURE no protegen contra un dispositivo comprometido.

## RemindMe

Los títulos se cifran con otra clave del Keystore que no exige biometría para poder notificar en segundo plano. Los avisos muestran solo «Tienes un recordatorio pendiente». La lista se abre dentro de Museful sin autenticación biométrica. No es una segunda bóveda.

Se usa AlarmManager con alarmas exactas y se reprograma tras reiniciar. Los avisos no dependen de WhatsApp. En Android 12, si se niega el permiso de alarmas exactas, el horario pasa a ser aproximado. Forzar la detención de Museful cancela los avisos programados. Requiere permiso de notificaciones. Los avisos permanecen en la lista hasta completarlos o cancelarlos. Un recordatorio vencido y no completado puede volver a notificarse al reiniciar.

## Compilación y pruebas

JDK 21, Android SDK 36 y Gradle 8.13. El código de la app es Java 17 y no incorpora dependencias de ejecución externas. El Wrapper puede descargar sus herramientas de compilación.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
bash test-host.sh
./gradlew :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug
```

Las 16 comprobaciones host prueban el formato de cifrado, IV distintos, recuperación del contenido, rechazo de corrupción, clave errónea y geometría de los botones. No prueban el Keystore ni el servicio en un teléfono. Lint final produjo 0 errores y 1 aviso por targetSdk 36 frente a API 37.

Se incluye una APK de instrumentación firmada con la misma clave que la alpha. Es opcional y utiliza un fichero de prueba temporal. Su ejecución requiere instalarla manualmente en el mismo usuario que Museful.

```bash
adb -d install -r Museful-device-checks.apk
adb -d shell am instrument -w io.github.d4vram369.museful.test/io.github.d4vram369.museful.DeviceChecks
```

El resultado esperado contiene PASS Keystore persistence, corruption rejection and scheduling failure preservation. Estas pruebas físicas no se ejecutaron durante la preparación de la entrega. La autenticación biométrica y los avisos deben probarse desde la interfaz.

## Estado y licencia

Alpha para evaluación local. No se instaló automáticamente, no se activó accesibilidad y no se cambió WhatsApp durante su desarrollo. La licencia queda pendiente de elección del autor. No se aplica automáticamente la licencia sugerida en la conversación.
