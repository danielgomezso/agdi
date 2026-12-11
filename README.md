# AGDI · Administrador y Gestor de Gimnasios

AGDI centraliza la operación de Vida Fitness, un gimnasio ficticio con sedes en Costa Rica. El proyecto integra un sitio público, un portal de clientes y espacios de trabajo para el personal y la administración.

## Demo interactiva

Explora la aplicación completa en [GitHub Pages](https://danielgomezso.github.io/agdi/) o ejecútala en local con Spring Boot y H2. En Pages puedes iniciar sesión con los accesos rápidos, cambiar de rol desde el formulario de acceso y recorrer los flujos con datos de prueba. **Reiniciar datos de demo** restaura los datos iniciales y cierra la sesión de esa pestaña.

| Perfil | Funcionalidades |
| --- | --- |
| Visitante | Consulta paquetes, equipo, sedes, horarios, cierres y contacto. Puede registrarse en el gimnasio. |
| Cliente | Consulta su estado de cuenta, reserva cupos, gestiona su rutina personal, revisa las rutinas asignadas y solicita un cambio de sede o paquete. Puede consultar nutrición cuando tiene acceso al módulo. |
| Entrenamiento | Consulta clientes asignados, administra el catálogo de ejercicios y las rutinas y registra entradas y salidas. |
| Nutrición | Consulta clientes habilitados de su sede, registra mediciones, prepara planes nutricionales y registra entradas y salidas. |
| Administración | Registra clientes, pagos y métodos de pago, controla la morosidad y las restricciones, revisa solicitudes, configura nutrición, consulta reportes, edita la landing y gestiona sedes, personal y asistencia. |

## Recursos del repositorio

| Carpeta | Contenido |
| --- | --- |
| [`frontend/`](frontend/) | Aplicación Angular con rutas por rol, sitio público, portal y panel administrativo. |
| [`backend/`](backend/) | API REST de Spring Boot, repositorios JPA y pruebas. |
| [`database/`](database/) | Scripts SQL portables [de esquema](database/01_schema.sql) y [datos iniciales](database/02_seed_data.sql), y [Diagrama Entidad-Relación (ERD)](database/erd.md). Los scripts se validan con H2. Otros motores pueden requerir adaptar funciones, secuencias y tipos específicos. |
| [`docs/`](docs/) | [PDF de especificaciones del proyecto](docs/agdi-especificaciones.pdf), con arquitectura, reglas de operación y alcances de los reportes. |

## Stack y arquitectura

- **Angular 22 y TypeScript** para la interfaz adaptable. El enrutamiento con fragmentos permite abrir enlaces directos bajo `/agdi/`.
- **Java 21, Spring Boot 4, Spring Data JPA y H2** para la API y el modelo relacional. H2 se inicializa con los scripts de `database/` mediante Flyway y conserva los cambios en el archivo local `data/agdi_db.mv.db` entre reinicios.
- **JWT y control de acceso por roles (RBAC)**. Spring Security valida el token y verifica el rol vigente en cada solicitud. Los servicios limitan el acceso del personal a los clientes de su sede.
- **Aislamiento financiero**. El cliente consulta sus propios pagos. El registro de pagos, los ajustes de restricciones y los reportes financieros requieren autorización administrativa. Los montos se agrupan por moneda y el registro conserva el importe de cada cobro.
- **Arquitectura dual**. Con `useMock: true`, GitHub Pages ejecuta la aplicación sin servidor y guarda los cambios de demostración en `sessionStorage`. Con `useMock: false`, `ng serve` usa el proxy de Angular para consumir `/api` en el backend local. La demo usa datos ficticios y su control de sesiones funciona en el navegador.

El plazo de pago abarca los días **1 al 5**, inclusive, en la zona horaria de Costa Rica. El administrador puede liberar o aplicar manualmente las restricciones de la cuenta para reservar cupos y editar el perfil y la rutina personal y volver a la regla automática. El reporte mensual presenta ingresos por fecha de cobro, morosidad al corte y clientes activos según su sede registrada. La ocupación estima la capacidad mensual con el horario y cupo vigentes de cada sede.

## Credenciales de acceso en modo demo

| Usuario | Correo | Rol | Contraseña |
| --- | --- | --- | --- |
| Sofía Mora | `sofia.mora@vidafitness.example` | Administración | `VidaFitnessDemo!` |
| Diego Solano | `diego.solano@vidafitness.example` | Entrenamiento | `VidaFitnessDemo!` |
| Valeria Rojas | `valeria.rojas@vidafitness.example` | Entrenamiento | `VidaFitnessDemo!` |
| Andrea Chaves | `andrea.chaves@vidafitness.example` | Nutrición | `VidaFitnessDemo!` |
| Mariana Jiménez | `mariana.jimenez@example.com` | Cliente | `VidaFitnessDemo!` |
| Luis Vargas | `luis.vargas@example.com` | Cliente moroso en la demo | `VidaFitnessDemo!` |
| Camila Méndez | `camila.mendez@example.com` | Cliente | `VidaFitnessDemo!` |
| Daniel Aguilar | `daniel.aguilar@example.com` | Cliente | `VidaFitnessDemo!` |

## Instalación y ejecución local

Requisitos previos: Git, JDK 21 con `JAVA_HOME`, Node.js 26 y npm. Los wrappers de Maven vienen incluidos.

```bash
git clone https://github.com/danielgomezso/agdi.git
cd agdi
```

### Backend y consola H2

En una terminal Bash, activa las cuatro cuentas locales de prueba y arranca Spring Boot.

```bash
cd backend
export AGDI_DEMO_ADMIN_PASSWORD='VidaFitnessDemo!'
export AGDI_DEMO_TRAINER_PASSWORD='VidaFitnessDemo!'
export AGDI_DEMO_NUTRITIONIST_PASSWORD='VidaFitnessDemo!'
export AGDI_DEMO_CLIENT_PASSWORD='VidaFitnessDemo!'
export SPRING_PROFILES_ACTIVE=h2-console
./mvnw spring-boot:run
```

En PowerShell, desde `agdi`:

```powershell
cd backend
$env:AGDI_DEMO_ADMIN_PASSWORD = 'VidaFitnessDemo!'
$env:AGDI_DEMO_TRAINER_PASSWORD = 'VidaFitnessDemo!'
$env:AGDI_DEMO_NUTRITIONIST_PASSWORD = 'VidaFitnessDemo!'
$env:AGDI_DEMO_CLIENT_PASSWORD = 'VidaFitnessDemo!'
$env:SPRING_PROFILES_ACTIVE = 'h2-console'
.\mvnw.cmd spring-boot:run
```

Usa los correos de Sofía, Diego, Andrea y Mariana para estas cuentas locales. Los passwords de la tabla son públicos para la demostración. El backend requiere las variables de entorno para activar las cuentas iniciales.

- API local en [http://localhost:8080/api/status](http://localhost:8080/api/status).
- [Consola H2](http://localhost:8080/h2-console) con el perfil local `h2-console`. Selecciona `org.h2.Driver`, URL JDBC `jdbc:h2:file:./data/agdi_db`, usuario `sa` y contraseña vacía. El perfil sirve la aplicación en la interfaz local.
- Para usar la API directamente, envía `email` y `password` a `POST /api/auth/login`. Usa el token de una hora en `Authorization: Bearer <token>`.

### Frontend

Desde `agdi`, abre otra terminal y ejecuta:

```bash
cd frontend
npm install
npx ng serve
```

Abre [http://localhost:4200](http://localhost:4200). `npm start` también ejecuta `ng serve` mediante el CLI local.

### Compilación y GitHub Pages

- Backend, desde `backend/`: `./mvnw clean verify` o `.\mvnw.cmd clean verify` en Windows.
- Frontend, desde `frontend/`: `npm run build:pages` ejecuta `ng build --configuration production --base-href /agdi/` y genera `dist/agdi-frontend/browser/`.
- El workflow [Deploy to GitHub Pages](.github/workflows/deploy.yml) compila y publica el artefacto con cada push a `main`. El origen de publicación en **Settings → Pages → Build and deployment** es **GitHub Actions**. [Documentación de GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages).
