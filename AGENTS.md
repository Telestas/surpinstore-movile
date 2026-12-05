# AGENTS.md

Guía permanente para agentes de código (Codex u otros) que trabajen en este repositorio. Léela completa antes de modificar nada.

## 1. Descripción del proyecto

Aplicación Android nativa para una empresa que comienza a importar contenedores de productos varios a Cuba. Gestiona el **inventario de almacén** (entradas de mercancía) y las **ventas/facturación**.

- Versión 1: un solo usuario, un solo teléfono, **sin backend**.
- Futuro: varios usuarios y sincronización en la nube. El diseño actual debe facilitarlo (ver sección 5).

## 2. Stack tecnológico

| Área | Decisión |
|---|---|
| Plataforma | Solo Android (minSdk 26, targetSdk la última estable) |
| Lenguaje | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Arquitectura | MVVM + Clean Architecture ligera (`data` / `domain` / `ui`) |
| Inyección de dependencias | Hilt |
| Navegación | Navigation Compose |
| Asincronía | Coroutines + Flow |
| Base de datos | Room (SQLite), **offline-first** |
| Preferencias | DataStore |
| Escáner | CameraX + ML Kit Barcode Scanning |
| Imágenes | Compresión propia + Coil para mostrarlas |
| Dependencias | Gradle Version Catalog (`libs.versions.toml`) |

No añadas librerías nuevas sin una razón clara; anótala en el README si lo haces.

## 3. Estructura sugerida de paquetes

```
app/src/main/java/<package>/
├── data/
│   ├── local/        (Room: entities, daos, database, converters)
│   ├── repository/   (implementaciones)
│   ├── backup/       (import/export JSON y CSV)
│   └── settings/     (DataStore)
├── domain/
│   ├── model/
│   ├── repository/   (interfaces)
│   └── usecase/
├── ui/
│   ├── theme/        (Color.kt, Type.kt, Theme.kt)
│   ├── navigation/
│   ├── components/   (componentes reutilizables)
│   └── <feature>/    (home, products, scanner, nomenclators, sales, reports, settings)
├── di/
└── util/
```

## 4. Branding (obligatorio)

El directorio `branding/` contiene el logo, los colores y los estilos oficiales.

- **No inventes colores ni tipografías** si existen en `branding/`.
- Traduce esa paleta a `Color.kt`, `Type.kt` y `Theme.kt` (Material 3).
- Si faltan colores de estado (error, éxito, advertencia), propón unos coherentes con la paleta y documéntalos en el README.
- Usa el logo en el splash, en la pantalla de inicio y en la factura PDF. Genera el icono de la app a partir del logo.
- No modifiques los archivos originales de `branding/`; cópialos a `res/` cuando los necesites.

## 5. Reglas de datos (preparar la sincronización futura)

- **Todos los IDs son UUID (`String`)**. Nunca autoincrement.
- Toda entidad incluye `createdAt`, `updatedAt` (epoch millis) e `isDeleted` (borrado lógico). Actualiza `updatedAt` en cada modificación.
- Los repositorios se exponen mediante **interfaces** en `domain/repository`, para poder añadir una fuente remota después sin tocar la UI.
- El código de barras es **único entre productos no eliminados**.
- **Toda modificación de stock** ocurre dentro de una transacción de Room que además registre un `StockMovement`. Nunca actualices `stock` directamente desde la UI.
- Las ventas y sus movimientos de stock se crean en **una sola transacción**.
- Anular una venta devuelve el stock y registra el movimiento correspondiente.
- Las migraciones de Room deben ser explícitas (sin `fallbackToDestructiveMigration` en release).
- El JSON de respaldo incluye un campo `schemaVersion`; la importación debe validarlo.

### Entidades principales
`Category`, `Unit`, `Container` (lote), `Product`, `StockMovement`, `Sale`, `SaleItem`. Los ajustes de empresa van en DataStore.

## 6. Funcionalidades de la v1

1. **Productos**: lista con buscador y filtros, formulario (código, descripción, unidad, cantidad, foto, precios, categoría, lote), escáner, **validación de duplicados** (ofrecer "Sumar cantidad" o "Ver/Editar"), detalle con historial, ajuste de stock.
2. **Nomencladores**: CRUD de categorías, unidades y lotes/contenedores. No permitir eliminar elementos en uso (o avisar). Datos iniciales editables.
3. **Ventas**: carrito, validación de stock, confirmación (cliente opcional, método de pago, descuento), factura PDF compartible, historial, anulación.
4. **Reportes**: listado de productos con cantidades, exportar/importar JSON propio (combinar o reemplazar), exportar CSV compatible con Excel (UTF-8 con BOM, separador adecuado para Excel en español).
5. **Inicio y Ajustes**: dashboard (ventas del día, stock bajo, valor del inventario), datos de empresa, moneda, tasa de cambio, umbral de stock bajo.
6. **Fuera de la v1** (dejar la estructura preparada, no implementar): login por PIN, multiusuario, sincronización en la nube.

## 7. Convenciones de código

- **Interfaz en español; código, clases, variables y commits en inglés** (los mensajes de commit pueden ir en español si el equipo lo prefiere, pero sé consistente).
- Ningún texto visible hardcodeado: todo en `res/values/strings.xml`.
- Cada pantalla maneja los estados **cargando, vacío y error**.
- ViewModels exponen `StateFlow` inmutable; la UI no contiene lógica de negocio.
- Composables pequeños, reutilizables y con previews cuando aporten valor.
- Sin `!!` salvo justificación; manejar nulos explícitamente.
- Dinero: usar `BigDecimal` o enteros en centavos, **nunca `Float`/`Double`** para cálculos monetarios.
- Fechas: guardar en epoch millis (UTC) y formatear solo en la UI.

## 8. Diseño y usabilidad

- Se usará en un almacén: **botones grandes, buen contraste, textos legibles**, a veces con poca luz o con las manos ocupadas.
- Respetar Material 3 y soportar modo claro/oscuro si el branding lo permite.
- Accesibilidad básica: `contentDescription` en iconos, áreas táctiles mínimas de 48 dp.
- Navegación inferior: Inicio, Productos, Ventas, Reportes, Ajustes.
- Si existe una carpeta `design/` con pantallas de referencia (Stitch u otra), respétalas visualmente.

## 9. Rendimiento y entorno

- El público usa teléfonos modestos o antiguos y conectividad limitada: la app **nunca debe depender de internet**.
- Comprimir las fotos (por ejemplo, máx. ~1280 px y calidad JPEG ~80) y guardarlas en almacenamiento interno de la app.
- Listas con `LazyColumn` y paginación o consultas eficientes si crecen.
- Pedir permisos (cámara) solo cuando se necesiten y manejar el caso de rechazo.
- Antes de proponer servicios en la nube, verificar que estén disponibles en Cuba.

## 10. Forma de trabajar

1. Antes de empezar una etapa, muestra un plan breve.
2. Trabaja por **etapas**, con commits pequeños y mensajes claros:
   - Etapa 1: proyecto base, Gradle, Hilt, navegación, tema con branding.
   - Etapa 2: capa de datos Room, repositorios, datos iniciales.
   - Etapa 3: nomencladores.
   - Etapa 4: productos (lista, formulario, escáner, duplicados, detalle, ajuste de stock).
   - Etapa 5: ventas y facturación PDF.
   - Etapa 6: reportes, exportar/importar.
   - Etapa 7: dashboard, ajustes, pulido.
3. Al terminar cada etapa ejecuta y verifica:
   ```
   ./gradlew assembleDebug
   ./gradlew testDebugUnitTest
   ./gradlew lintDebug
   ```
4. No avances a la siguiente etapa si el proyecto no compila o los tests fallan.
5. Si algo es ambiguo, toma la decisión más simple, anótala en el README (sección "Decisiones") y continúa. Pregunta solo si es un bloqueo real.
6. No hagas refactors masivos ni cambies decisiones de este archivo sin que se pida.
7. No subas al repositorio claves, `local.properties`, keystores ni archivos generados.

## 11. Pruebas mínimas obligatorias

Tests unitarios para la lógica crítica:

- Validación de código de barras duplicado.
- Descuento de stock al vender y rechazo cuando no hay existencias.
- Anulación de venta (devolución de stock y movimiento).
- Cálculo de subtotales, descuento y total.
- Exportación e importación (JSON de ida y vuelta, validación de versión de esquema).
- Generación del CSV (codificación y separadores).

## 12. Documentación

Mantén el `README.md` actualizado con:

- Cómo compilar y ejecutar el proyecto.
- Estructura de paquetes.
- Paleta y tipografías tomadas de `branding/`.
- Decisiones tomadas ante ambigüedades.
- Cómo preparar la sincronización futura (UUID, `updatedAt`, `isDeleted`, interfaces de repositorio).