# Reglas de trabajo de AGDI

## Identidad visual

- Aplica siempre la skill `agdi-visual-identity` en el panel administrativo y en el sello «Powered by AGDI». Usa Montserrat y los colores `#F5DD27`, `#F8E663`, `#C8B109`, `#F4780B`, `#F8A863`, `#000000` y `#FFFFFF`.
- Aplica siempre la skill `vida-fitness-visual-identity` en la landing pública y el portal del cliente. Usa Montserrat o Poppins y los colores `#00E676`, `#FF3D00`, `#1E1E1E` y `#FFFFFF`.

## Git y autoría

- Trabaja únicamente en ramas `feat/<feature-name>` con nombres en inglés. Fusiona cada etapa en `main` una vez verificada.
- Usa exclusivamente la identidad y las credenciales locales de Git del usuario. Está prohibido agregar a Codex o a cualquier IA como contribuidor o mediante `Co-authored-by`.

## Idioma

- Escribe todo el código fuente en inglés, incluidos clases, métodos, variables, endpoints, rutas, DTO, entidades, tablas y columnas SQL. Mantén el código limpio y evita comentarios innecesarios.
- Escribe los textos de interfaz y el `README.md` en español. Conserva los nombres y sellos oficiales de marca.

## Arquitectura dual

- Usa la bandera de entorno `useMock` en Angular. En GitHub Pages debe ser `true`, con datos de demostración en `sessionStorage` y un botón para reiniciarlos.
- En desarrollo con el backend local debe ser `false`. Consume la API Spring Boot con H2.
