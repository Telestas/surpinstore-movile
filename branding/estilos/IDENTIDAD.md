# Identidad visual de Surpin

Identidad tomada de `../surpinstore-frontend` y adaptada para Surpin.

Para esta aplicación se utiliza **Surpin**: `branding/logos-finales/surpin.svg`
y su vista PNG. La S del símbolo sustituye la inicial de Surpin. El SVG contiene
texto editable en Lato Black Italic, por lo que necesita esa fuente para verse
como el original; el PNG conserva la apariencia de referencia.

## Colores principales

| Uso | Color |
| --- | --- |
| Acciones principales y marca | Azul `#073B8C` |
| Acentos de marca | Rojo `#E52432` |
| Fondo | Blanco brisa `#F4F8FC` |
| Texto principal | Tinta `#14243A` |
| Tarjetas y superficies | Blanco `#FFFFFF` |

El frontend usa azul para acciones, rojo para acentos y superficies claras.
También define el rojo de marca por separado del color semántico de error,
aunque actualmente comparten valor. Los demás colores semánticos y sus valores
exactos en OKLCH están en `brand.css`, copia de los tokens del frontend. Sus
variables de color contienen canales OKLCH y deben envolverse con `oklch()`.

## Estilo

- Tipografía de interfaz: Geist con alternativas sans-serif del sistema. La fuente
  original del logotipo es Lato Black Italic; su licencia está en `branding/`.
- Botones y llamadas a la acción con forma de píldora; tarjetas con radio de
  `1.25rem` y radio base de `0.875rem`.
- Jerarquía tipográfica fluida con `clamp()`, sombras discretas y movimiento de
  150, 250 y 400 ms. Respetar la preferencia de movimiento reducido.
- El frontend contempla una variante editorial opcional con Fraunces para títulos;
  Geist es la opción predeterminada.

`brand.css` es una referencia copiada, aún no está vinculada a una aplicación.
Cuando se seleccione la tecnología de la aplicación, adaptar sus tokens a ella.
