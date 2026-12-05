# Surpin para Android

Aplicación Android nativa para inventario y ventas, diseñada para funcionar sin conexión. La etapa 1 contiene la base, la navegación y el tema; las pantallas de productos, ventas, reportes y ajustes son marcadores de posición.

## Compilación

Se requiere JDK 17 compatible con Gradle, Android SDK 37 y acceso a los repositorios de Gradle la primera vez. Configura `ANDROID_HOME` o `local.properties` (no se versiona). Ejecuta `./gradlew assembleDebug`, `./gradlew testDebugUnitTest` y `./gradlew lintDebug`. El APK se genera en `app/build/outputs/apk/debug/`.

## Publicación

La página en `landing/` se publica mediante GitHub Pages al actualizar sus archivos en `main`. Consulta automáticamente la última release pública y ofrece su archivo `Surpin.apk`; antes de la primera publicación muestra que aún no hay versiones.

Para compilar y publicar, crea una etiqueta semántica `vMAJOR.MINOR.PATCH` en el commit actual de `main` y súbela, por ejemplo `git tag v0.1.0` y `git push origin v0.1.0`. El flujo valida el formato y el commit, ejecuta compilación, pruebas y lint, y crea una release pública firmada solo si pasan. La versión de Android se deriva de la etiqueta (componentes menores y parche hasta 999). GitHub Actions no admite filtros de etiqueta con expresiones regulares completas: una etiqueta que coincida parcialmente con el filtro puede iniciar el flujo, pero la validación la rechazará antes de compilar o publicar.

El CI firma el APK de release con una clave estable guardada en secretos de GitHub. La copia local de recuperación se encuentra fuera del repositorio en `~/.local/share/surpin-signing/`; debe respaldarse de forma segura junto con su contraseña. La versión inicial `v0.1.0` utilizó otra firma de depuración: quienes la instalaron tendrán que desinstalarla antes de instalar una release firmada, perdiendo los datos locales. La app sigue en desarrollo.

## Estructura y próximas etapas

El paquete `cu.surpin.app` contiene la aplicación Hilt, la actividad y `ui/navigation` y `ui/theme`. Las siguientes etapas añadirán `data` (Room y repositorios), `domain` (modelos, interfaces y casos de uso), `di` y pantallas por funcionalidad. Room, DataStore y el escáner se incorporarán cuando se implementen sus funciones.

## Identidad y decisiones

Se usan azul `#073B8C`, rojo `#E52432`, fondo `#F4F8FC`, tinta `#14243A` y blanco, tomados de `branding/`. Geist se incluye localmente para la interfaz; el logo Surpin proviene del PNG de marca y su símbolo se usa en el icono y splash. El tema claro sigue el frontend. El rojo se usa como color de error tal como define el frontend; éxito y advertencia se definirán cuando se necesiten. Identificador provisional: `cu.surpin.app`. No hay conexión ni permisos de internet.

## Sincronización futura

Los repositorios se expondrán mediante interfaces de dominio; todas las entidades usarán UUID, `createdAt`, `updatedAt` y `isDeleted`. Las escrituras de stock y movimientos se harán en transacciones. La sincronización, los conflictos y la autenticación se diseñarán en una etapa posterior; aún no están implementados.
