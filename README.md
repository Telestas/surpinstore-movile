# Surpin para Android

Aplicación Android nativa para inventario y ventas, diseñada para funcionar sin conexión. La aplicación incluye inventario, nomencladores, ventas, reportes, respaldos, dashboard y ajustes con almacenamiento local.

## Compilación

Se requiere JDK 17 compatible con Gradle, Android SDK 37 y acceso a los repositorios de Gradle la primera vez. Configura `ANDROID_HOME` o `local.properties` (no se versiona). Ejecuta `./gradlew assembleDebug`, `./gradlew testDebugUnitTest` y `./gradlew lintDebug`. El APK se genera en `app/build/outputs/apk/debug/`.

## Publicación

La página en `landing/` se publica mediante GitHub Pages al actualizar sus archivos en `main`. Consulta automáticamente la última release pública y ofrece su archivo `Surpin.apk`; antes de la primera publicación muestra que aún no hay versiones.

Para compilar y publicar, crea una etiqueta semántica `vMAJOR.MINOR.PATCH` en el commit actual de `main` y súbela, por ejemplo `git tag v0.1.0` y `git push origin v0.1.0`. El flujo valida el formato y el commit, ejecuta compilación, pruebas y lint, y crea una release pública firmada solo si pasan. La versión de Android se deriva de la etiqueta (componentes menores y parche hasta 999). GitHub Actions no admite filtros de etiqueta con expresiones regulares completas: una etiqueta que coincida parcialmente con el filtro puede iniciar el flujo, pero la validación la rechazará antes de compilar o publicar.

El CI firma el APK de release con una clave estable guardada en secretos de GitHub. La copia local de recuperación se encuentra fuera del repositorio en `~/.local/share/surpin-signing/`; debe respaldarse de forma segura junto con su contraseña. La versión inicial `v0.1.0` utilizó otra firma de depuración: quienes la instalaron tendrán que desinstalarla antes de instalar una release firmada, perdiendo los datos locales. La app sigue en desarrollo.

## Estructura y próximas etapas

El paquete `cu.surpin.app` contiene la aplicación Hilt, la actividad y `ui/navigation` y `ui/theme`. `data` contiene Room, DataStore y repositorios locales; `domain` contiene modelos e interfaces; `di` provee dependencias con Hilt. Las siguientes etapas añadirán las pantallas por funcionalidad y el escáner.

## Identidad y decisiones

Se usan azul `#073B8C`, rojo `#E52432`, fondo `#F4F8FC`, tinta `#14243A` y blanco, tomados de `branding/`. Geist se incluye localmente para la interfaz; el logo Surpin proviene del PNG de marca y su símbolo se usa en el icono y splash. El tema claro sigue el frontend. El rojo se usa como color de error tal como define el frontend; éxito y advertencia se definirán cuando se necesiten. Identificador provisional: `cu.surpin.app`. El inventario y las ventas funcionan sin conexión; la comprobación opcional de actualizaciones utiliza internet.

## Sincronización futura

Los repositorios se exponen mediante interfaces de dominio; las entidades usan UUID, `createdAt`, `updatedAt` y `isDeleted`. Las escrituras de stock y movimientos se hacen en transacciones. La sincronización, los conflictos y la autenticación se diseñarán en una etapa posterior; aún no están implementados.

## Datos locales

Room almacena las cantidades como enteros en milésimas de unidad y los precios como centavos por unidad; los subtotales se redondean al centavo con HALF_UP. Los movimientos guardan una cantidad con signo. El código de barras se normaliza eliminando espacios exteriores y tiene un índice único parcial entre productos activos. Las ventas y sus movimientos se registran o anulan de forma transaccional. Se inicializan unidades y categorías editables. DataStore conserva los ajustes; la tasa de cambio se guarda como decimal en texto. Room y DataStore proporcionan persistencia local; Robolectric y coroutines-test permiten verificar transacciones Room sin un dispositivo. No se configura migración destructiva: las migraciones posteriores deben ser explícitas.

Las fotos de productos se guardan como JPEG comprimido en almacenamiento interno. CameraX y ML Kit Barcode Scanning incorporan el modelo de códigos a la aplicación para permitir el escaneo sin conexión; no requieren un servicio remoto. La captura de cámara usa la vista previa del proveedor de cámara del dispositivo.

Las ventas muestran carrito e historial, permiten anular y generan un PDF compartible en la caché privada. El número de factura es un UUID para evitar colisiones futuras entre dispositivos.

## Respaldos y reportes

El respaldo JSON de versión 1 incluye datos, ajustes y fotos como base64; su tamaño máximo de importación es 50 MB y cada imagen admite hasta 8 MB. Al reemplazar, se muestran los conteos y se solicita confirmación. Al combinar se conservan los ajustes actuales y se rechazan registros compartidos con diferencias, códigos duplicados o movimientos que no cuadren con el inventario. Room restaura las tablas en una transacción; DataStore es un almacenamiento separado, por lo que ante un fallo excepcional al confirmar la transacción después de guardar ajustes se deberá restaurar de nuevo. El CSV se exporta en UTF-8 con BOM, separador punto y coma y protección frente a fórmulas en hojas de cálculo. Gson se usa para el formato JSON.

El dashboard calcula el valor del inventario a precio de compra y las ventas completadas del día según la zona horaria del teléfono. El umbral global de existencias bajas se compara con el mínimo de cada producto y se aplica el mayor de ambos. La moneda y la tasa de cambio se guardan en ajustes; la tasa es informativa y no realiza conversiones automáticas.

## Actualizaciones

WorkManager consulta la última release pública de GitHub al abrir la aplicación y aproximadamente cada 24 horas cuando hay conexión. Android puede retrasar la ejecución para ahorrar batería. La comprobación solo descarga metadatos, exige una versión estable posterior y el APK esperado, y no interfiere con el trabajo sin conexión. La primera vez, Android 13 o posterior solicita permiso para notificaciones; se puede cambiar en Ajustes → Notificaciones de actualizaciones. El aviso abre la página oficial de descarga, donde el usuario descarga e instala el APK manualmente. La disponibilidad depende del acceso a GitHub y al sitio desde la conexión del dispositivo. WorkManager se usa para programar el trabajo de manera compatible con las restricciones de batería.
