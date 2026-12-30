# Museful · Primera versión Android

El diseño interactivo aprobado se implementa en Java con APIs nativas de Android, sin dependencias externas. El paquete provisional será io.github.d4vram369.museful. La licencia queda pendiente de elección.

## Funciones
Dos botones sobre los controles identificados del asistente y Muse en la pantalla de inicio de com.whatsapp. Personal usa Secure Notes y RemindMe. WhatsApp usa chat por número y respuestas editables mediante la hoja de compartir. Ambos botones pueden abrir notas, recordatorios, estas herramientas o una aplicación con actividad de lanzamiento. Cada perfil guarda su propia pareja. No se envían mensajes automáticamente.

Secure Notes es una bóveda local con AES-GCM de Android Keystore y autenticación fuerte o credencial del dispositivo. Se bloquea al abandonar la actividad y a los 60 segundos. No hay recuperación ni sincronización en esta versión. Los cambios se guardan explícitamente. Un error de clave o fichero no borra el contenido ni crea otra bóveda automáticamente.

RemindMe permite crear y cancelar avisos. Los títulos se almacenan cifrados con una clave separada del Keystore. Las notificaciones ocultan el título. Los horarios son aproximados y pueden retrasarse por ahorro de batería. Tras reiniciar se reprograman. Se necesita permiso de notificaciones.

## Privacidad y límites
Sin Internet, lectura de contactos, root, Shizuku, Xposed ni modificación de WhatsApp. El usuario activa accesibilidad manualmente. El servicio solo examina identificadores y coordenadas del árbol de WhatsApp en su inicio. Retira ventanas al cambiar de aplicación o pantalla. No vincula notas a contactos ni cambia la búsqueda. Las ventanas no recolocan la lista y pueden cubrir su contenido.

La actividad de notas usa FLAG_SECURE. No se garantiza protección frente a dispositivos comprometidos. Las copias Android están desactivadas. No se solicita instalación ni se activa ningún servicio por ADB. Las funciones adicionales del mockup quedan fuera de esta primera versión.
