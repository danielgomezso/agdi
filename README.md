# AGDI · Administrador y Gestor de Gimnasios

Proyecto de portafolio para Vida Fitness, un gimnasio ficticio. La Etapa 0 incluye la landing, la vista inicial del portal del cliente y una comprobación de servicio en el panel administrativo.

## Ejecutar en local

Instala Java 21 y una versión de Node.js [compatible con Angular 22](https://angular.dev/reference/versions).

1. En `backend/`, ejecuta `./mvnw spring-boot:run` o `.\mvnw.cmd spring-boot:run` en Windows. Spring Boot inicia en el puerto 8080 y usa H2 en memoria.
2. En `frontend/`, ejecuta `npm ci` y `npm start`.
3. Abre [http://localhost:4200](http://localhost:4200). En **Administración**, selecciona **Comprobar servicio** para consultar la API mediante el proxy de Angular.

## Verificar y compilar

- Backend. En `backend/`, ejecuta `./mvnw clean verify` o `.\mvnw.cmd clean verify` en Windows.
- Frontend local. En `frontend/`, ejecuta `npm run build`. La configuración usa `useMock: false`.
- GitHub Pages. En `frontend/`, ejecuta `npm run build:pages` y publica el contenido de `frontend/dist/agdi-frontend/browser/` bajo `/agdi/`. La compilación activa `useMock: true`. Las rutas usan el fragmento de la URL y la demo guarda las comprobaciones en `sessionStorage`. **Reiniciar demo** borra ese estado.

Los scripts SQL y el diagrama entidad-relación se alojarán en `database/`. La documentación ampliada se alojará en `docs/`.
