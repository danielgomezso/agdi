# AGDI · Administrador y Gestor de Gimnasios

Proyecto de portafolio para Vida Fitness, un gimnasio ficticio. El backend de la Etapa 2 ofrece una API REST con Spring Boot, H2 y autenticación JWT para administración, entrenamiento, nutrición y clientes.

## Ejecutar en local

Instala Java 21 y una versión de Node.js [compatible con Angular 22](https://angular.dev/reference/versions).

1. En `backend/`, ejecuta `./mvnw spring-boot:run` o `.\mvnw.cmd spring-boot:run` en Windows. Spring Boot inicia en el puerto 8080 y usa H2 en memoria.
2. En `frontend/`, ejecuta `npm ci` y `npm start`.
3. Abre [http://localhost:4200](http://localhost:4200) y usa el formulario de acceso o de registro. Angular redirige las llamadas de `/api` a `http://localhost:8080/api` mediante su proxy local.

## Verificar y compilar

- Backend. En `backend/`, ejecuta `./mvnw clean verify` o `.\mvnw.cmd clean verify` en Windows.
- Frontend local. En `frontend/`, ejecuta `npm run build -- --configuration development`. Esta configuración usa `useMock: false`.
- Demo de producción. En `frontend/`, ejecuta `npm run build` para compilar con `useMock: true`. El acceso rápido incluye administración, entrenamiento, nutrición y dos estados de cliente. También puedes probar el formulario tradicional con los correos de la tabla y la contraseña pública `VidaFitnessDemo!`.
- GitHub Pages. Ejecuta `npm run build:pages` y publica el contenido de `frontend/dist/agdi-frontend/browser/` bajo `/agdi/`. Las rutas usan el fragmento de la URL.

La demo conserva el estado de Vida Fitness en `sessionStorage` al recargar la misma pestaña. **Reiniciar datos de demo** restaura los datos iniciales y cierra la sesión de esa pestaña.

## Landing y portal de Vida Fitness

La landing lee el CMS desde `/api/landing`. Para editar su contenido en el backend local, usa `/api/admin/landing/entries` con una sesión de administración. En `benefits`, separa las fichas con punto y coma y escribe cada una como `Título|Descripción`. En `team`, usa `Nombre|Puesto|Descripción`. Las sedes y sus horarios se leen del catálogo, y los mapas de la demo señalan las zonas de las sedes ficticias. Los enlaces a Instagram y Facebook apuntan inicialmente a las páginas principales de cada red.

El cliente guarda su propia rutina por día en `/api/profile/personal-routine/{dia}`. El administrador recibe las solicitudes de cambio en la lista de pendientes del panel. Cuando el estado es `OVERDUE`, el portal pone la ficha y el estado de cuenta en modo de consulta y desactiva las reservas y la edición de la rutina personal. La nutrición se muestra al habilitarla y el plan se consulta tal como lo publica el profesional.

## API de la Etapa 2

H2 carga el esquema y los datos de demostración de `database/` en cada arranque. Para habilitar el acceso de una cuenta de demostración, define su variable de entorno antes de iniciar el backend. Usa una contraseña de al menos 12 caracteres y hasta 72 bytes en UTF-8.

| Rol | Correo | Variable de entorno |
| --- | --- | --- |
| Administrador | `sofia.mora@vidafitness.example` | `AGDI_DEMO_ADMIN_PASSWORD` |
| Entrenador | `diego.solano@vidafitness.example` | `AGDI_DEMO_TRAINER_PASSWORD` |
| Nutricionista | `andrea.chaves@vidafitness.example` | `AGDI_DEMO_NUTRITIONIST_PASSWORD` |
| Cliente | `mariana.jimenez@example.com` | `AGDI_DEMO_CLIENT_PASSWORD` |

Envía `email` y `password` a `POST /api/auth/login` y usa el `accessToken` devuelto en el encabezado `Authorization: Bearer <token>`. El token dura una hora. El backend genera una clave al arrancar. Puedes definir `AGDI_JWT_SECRET` con una clave aleatoria de al menos 32 bytes codificada en Base64.

| Función | Rutas principales |
| --- | --- |
| Registro y perfil | `GET /api/branches`, `GET /api/auth/registration-packages`, `POST /api/auth/register`, `GET /api/profile` y `POST /api/admin/clients` |
| Cupos y sedes | `GET /api/branches/{id}/slots?weekOf=AAAA-MM-DD`, `GET` y `POST /api/reservations`, `PUT /api/admin/branches/{id}/closure` y `PUT /api/admin/branches/{id}/availability` |
| Pagos y morosidad | `GET /api/billing` para el cliente y `GET /api/admin/clients/{id}/billing`, `POST /api/admin/clients/{id}/payments` y `PUT /api/admin/clients/{id}/overdue-override` para el administrador |
| Solicitudes de cambio | `GET` y `POST /api/change-requests`, `GET /api/admin/change-requests` y `PUT /api/admin/change-requests/{id}/review` |
| Entrenamiento y nutrición | `/api/exercises`, `/api/clients/{id}/routines`, `/api/training-rules`, `/api/clients/{id}/measurements`, `/api/clients/{id}/nutrition-plans` y `/api/admin/features/nutrition` |
| Asistencia y landing | `POST /api/attendance/check-in`, `POST /api/attendance/check-out`, `GET /api/admin/attendance?month=AAAA-MM`, `GET /api/landing` y `/api/admin/landing/entries` |

Los cupos duran una hora desde la apertura de cada turno. La consulta semanal abarca de lunes a domingo y usa la zona horaria de la sede. El cierre excepcional impide nuevas reservas y conserva las existentes.

El plazo de pago termina el día 5 en la zona horaria de Costa Rica. Un pago del mes o la cobertura vigente de un paquete anterior al vencimiento del plazo satisfacen el período. El administrador puede usar `WAIVED` para levantar el bloqueo de reservas, `ENFORCED` para aplicarlo y `AUTOMATIC` para volver a la regla mensual. La nutrición se habilita con la bandera global o con la del cliente en `/api/admin/clients/{id}/features/nutrition`.
