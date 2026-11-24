# Prompt para Antigravity — VetCare v1 completo (backend + frontend)

> **Antes de pegar este prompt:**
> 1. Copia `HU-VetCare-SDD.md` en la carpeta del proyecto, en la ruta `docs/specs/HU-VetCare-SDD.md`.
> 2. Crea en la raíz del proyecto el archivo `.env` con tus datos de MongoDB Atlas (ver la sección CONFIGURACIÓN). Ese archivo no se sube a GitHub.

---

## ROL Y CONTEXTO

Actúa como un desarrollador full stack senior experto en Java, Spring Boot, microservicios, MongoDB y Thymeleaf. Vas a construir la **primera versión funcional completa de VetCare**, un sistema de gestión para una clínica veterinaria: el **backend** (5 microservicios API REST) y el **frontend** (aplicación web con **Thymeleaf**, como un módulo Spring Boot más) que los consume.

El proyecto se trabaja con Scrum y **Spec-Driven Development (SDD)**. La especificación oficial está en `docs/specs/HU-VetCare-SDD.md`: léela completa antes de empezar. Es la fuente de verdad. Los nombres de endpoints, estados, reglas de negocio y criterios de aceptación (escenarios Gherkin) de ese documento son los que debes implementar.

Ya creé un proyecto base con **Spring Starter Project** (Spring Tools 5.4), con nombre `vetcare` y grupo `com.vetcare`, en esta carpeta. Reestrúctralo como se indica abajo. El proyecto se seguirá abriendo y ejecutando desde Spring Tools (Eclipse), así que el resultado debe poder importarse con *File → Import → Existing Maven Projects*.

## OBJETIVO DE ESTA VERSIÓN

Un sistema que compile, se ejecute localmente contra **MongoDB Atlas** y permita recorrer desde la interfaz web el **flujo central completo**:

```
Cita → Consulta → Orden de laboratorio → Fórmula → Despacho en farmacia → Hospitalización (opcional) → Factura → Pago
```

Cada uno de los 10 roles debe tener su propia vista en el frontend. Prioriza las historias de prioridad **Alta** del documento SDD; las de prioridad Media o Baja impleméntalas cuando el flujo central ya funcione completo.

**Fuera de alcance por ahora:** Docker, docker-compose, `render.yaml` y el despliegue en la nube. Se agregarán en una versión posterior, así que deja todo configurable por variables de entorno para que esa migración sea directa.

## STACK OBLIGATORIO

**Backend**
- Java 17
- Spring Boot **4.x**: usa la versión que ya trae el `pom.xml` del proyecto base y no la bajes a 3.x.
  - Escribe el código para Spring Boot 4 / Spring Framework 7: usa los *starters* y paquetes vigentes de esa versión, no APIs que estén deprecadas o se eliminaron desde Spring Boot 3.
  - Spring Boot 4 usa **Jackson 3** por defecto. No mezcles dependencias que traigan Jackson 2 si no es necesario.
  - Antes de agregar cualquier dependencia, verifica que su versión sea compatible con Spring Boot 4.
- Maven, como **proyecto multimódulo** (un `pom.xml` padre)
- Spring Data MongoDB contra **MongoDB Atlas** (una base de datos distinta por microservicio, todas en el mismo clúster)
- Spring Security con JWT usando el soporte nativo de Spring: `spring-boot-starter-oauth2-resource-server` (Nimbus), con firma HS256 a partir de `JWT_SECRET`. No uses la librería `jjwt`.
- springdoc-openapi **3.x** (`springdoc-openapi-starter-webmvc-ui`), que es la línea compatible con Spring Boot 4; la 2.x es solo para Spring Boot 3. Swagger UI en `/swagger-ui.html`.
- Bean Validation (`spring-boot-starter-validation`)
- Lombok
- Spring Boot Actuator (`/actuator/health`)
- JUnit 5 y Mockito para las pruebas
- Comunicación entre servicios con `RestClient` de Spring

**Frontend (módulo `vetcare-web`)**
- Spring Boot 4 con **Thymeleaf** (Spring MVC, renderizado en el servidor)
- Thymeleaf Layout Dialect (`nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect`) para la plantilla base, en una versión compatible con Thymeleaf 3.1+
- Spring Security en el módulo web para el inicio de sesión y la protección de rutas por rol
- `thymeleaf-extras-springsecurity` en la versión compatible con Spring Security 7, para usar `sec:authorize` en las vistas. Si no existe una versión compatible, expón el usuario y el rol al modelo con un `@ControllerAdvice` y no uses el extra
- Bootstrap 5 y Bootstrap Icons por CDN, y Chart.js por CDN solo para las gráficas del tablero
- Llamadas a los microservicios con `RestClient`, desde el servidor (el navegador nunca llama directamente a las APIs)

No agregues otras tecnologías (ni Eureka, ni Kafka, ni API Gateway, ni React u otro framework de JavaScript, ni bases de datos distintas de MongoDB) sin preguntarme.

## ESTRUCTURA DEL REPOSITORIO

```
vetcare/
├── pom.xml                      ← padre (packaging pom), versiones centralizadas
├── .env.example                 ← plantilla de variables (sí se sube a GitHub)
├── .env                         ← valores reales (NO se sube: va en .gitignore)
├── .gitignore                   ← Java, Maven, Eclipse/STS (.project, .classpath, .settings, target), .env
├── README.md
├── docs/specs/HU-VetCare-SDD.md
├── vetcare-common/              ← librería compartida (no es un servicio)
├── ms-pacientes/          puerto 8081  base: vetcare_pacientes
├── ms-agenda/             puerto 8082  base: vetcare_agenda
├── ms-historia-clinica/   puerto 8083  base: vetcare_historia
├── ms-farmacia/           puerto 8084  base: vetcare_farmacia
├── ms-facturacion/        puerto 8085  base: vetcare_facturacion
└── vetcare-web/          puerto 8080  ← frontend Thymeleaf (módulo Maven, sin base de datos propia)
```

Elimina la clase principal y la carpeta `src` que generó el asistente en la raíz: la raíz queda solo como pom padre. Las dependencias que traía el proyecto base se reparten así: Spring Data MongoDB va en los 5 microservicios y Thymeleaf va solo en `vetcare-web`. Cada microservicio es un módulo con su propia clase `@SpringBootApplication`, dentro del paquete `com.vetcare.<servicio>`, y escanea también `com.vetcare.common`.

Cada microservicio sigue esta organización de paquetes: `com.vetcare.<servicio>.{controller, service, repository, model, dto, client, config, exception}`.

- Los controladores reciben y devuelven **DTO**, nunca los documentos de MongoDB directamente.
- La lógica y las reglas de negocio van **solo en la capa service**.
- Usa `@Valid` en todos los DTO de entrada.

## MÓDULO vetcare-common

Contiene lo que comparten los 5 servicios:

1. **Rol** (enum): `RECEPCIONISTA, VETERINARIO, AUXILIAR, LABORATORIO, FARMACIA, PELUQUERIA, CAJERO, PROPIETARIO, PROVEEDOR, ADMINISTRADOR`.
2. **Seguridad JWT:**
   - `JwtService` que **genera** los tokens con `NimbusJwtEncoder`. El token lleva el id del usuario (`sub`), el correo, el rol (*claim* `rol`) y, si aplica, `propietarioId` o `proveedorId`.
   - Validación con `oauth2ResourceServer().jwt()` y un `NimbusJwtDecoder` con la misma clave secreta.
   - Un `JwtAuthenticationConverter` que convierte el *claim* `rol` en la autoridad `ROLE_<ROL>`, para poder usar `@PreAuthorize("hasRole('VETERINARIO')")`.
   - Configuración base de `SecurityFilterChain`: sin sesión (stateless); deja públicos `/api/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**` y `/actuator/health`.
   - El secreto se lee de la variable de entorno `JWT_SECRET`.
3. **Manejo global de errores** (`@RestControllerAdvice`). Toda respuesta de error tiene este formato JSON:
   ```json
   { "timestamp": "...", "status": 422, "error": "Unprocessable Entity", "mensaje": "No se puede despachar sin fórmula vigente", "ruta": "/api/despachos" }
   ```
   Excepciones propias:

   | Excepción | Código HTTP |
   |---|---|
   | `RecursoNoEncontradoException` | 404 |
   | `ConflictoException` | 409 |
   | `ReglaNegocioException` | 422 |
   | `ValidacionException` | 400 |

   Los errores de Bean Validation devuelven 400 con el detalle de cada campo.
4. **Propagación del token:** un interceptor de `RestClient` que reenvía el encabezado `Authorization` en las llamadas entre servicios.
5. **Configuración de Swagger** con el esquema de seguridad Bearer, para poder autorizar con el token desde la interfaz.
6. **DTO de error compartido** (`ErrorRespuesta`), que también usa `vetcare-web` para leer los errores de las APIs.

## MICROSERVICIOS

### 1. ms-pacientes (8081)

Incluye además la **autenticación y los usuarios**.

**Documentos:**
- `Usuario`: id, nombre, correo (único), contrasenaHash (BCrypt), rol, activo, propietarioId?, proveedorId?
- `Propietario`: id, documento (único), nombre, telefono, correo, direccion, fechaRegistro
- `Mascota`: id, codigo (único, por ejemplo `M-0001`), nombre, especie, raza, sexo, fechaNacimiento, pesoKg, propietarioId, alergias[], condicionesCronicas[], estado (`ACTIVA`, `INACTIVA`, `FALLECIDA`), historialPropietarios[]

**Endpoints:**
- `POST /api/auth/login`
- `POST /api/usuarios`, `GET /api/usuarios?rol=&estado=`, `PATCH /api/usuarios/{id}/estado`
- `POST /api/propietarios`, `GET /api/propietarios?q=`, `GET /api/propietarios/{id}`, `PUT /api/propietarios/{id}`, `GET /api/propietarios/{id}/mascotas`
- `POST /api/mascotas`, `GET /api/mascotas/{id}`, `PATCH /api/mascotas/{id}/alertas`, `PATCH /api/mascotas/{id}/estado`

- `GET /api/auth/me` (datos del usuario del token)

**Reglas:**
- Documento y correo únicos (si se repiten, 409).
- No se crea una mascota sin propietario existente (404).
- Un usuario inactivo no puede iniciar sesión (401).
- La edad de la mascota se calcula en el DTO de respuesta.

### 2. ms-agenda (8082)

**Documentos:**
- `HorarioVeterinario`: veterinarioId, diasSemana[], horaInicio, horaFin, duracionCitaMin, cuposDiarios
- `Cita`: id, mascotaId, veterinarioId, fecha, hora, motivo, tipo (`CONSULTA`, `PELUQUERIA`), estado (`PENDIENTE_CONFIRMACION`, `CONFIRMADA`, `EN_ESPERA`, `EN_ATENCION`, `ATENDIDA`, `CANCELADA`), horaLlegada, motivoCancelacion, facturado

**Endpoints:**
- `POST /api/agenda/veterinarios/{id}/horario`
- `GET /api/agenda/disponibilidad?veterinarioId=&fecha=`
- `POST /api/citas`, `GET /api/citas?veterinarioId=&fecha=`
- `PATCH /api/citas/{id}` (reprogramar o cancelar)
- `PATCH /api/citas/{id}/llegada`
- `PATCH /api/citas/{id}/estado` (lo usa ms-historia-clinica)
- `GET /api/citas/pendientes-facturar?mascotaId=` y `PATCH /api/citas/{id}/facturado` (servicios de peluquería)

**Regla RN-03 (cupos por veterinario):**
- No se agenda si el veterinario ya llegó a `cuposDiarios` ese día (409, "Sin cupos disponibles").
- Tampoco si la franja ya está ocupada (409, "Franja no disponible") o fuera de su horario (422).
- Las citas `CANCELADAS` liberan el cupo.
- Peluquería maneja sus cupos aparte de los veterinarios.
- Antes de agendar, valida contra ms-pacientes que la mascota exista y esté `ACTIVA`.

### 3. ms-historia-clinica (8083)

**Documento principal:** `HistoriaClinica`, **un documento por mascota** con listas embebidas:
- `consultas[]`: id, citaId, veterinarioId, fecha, signosVitales{pesoKg, temperatura, frecuenciaCardiaca, frecuenciaRespiratoria}, anamnesis, examenFisico, diagnostico, plan, estado (`ABIERTA`, `CERRADA`), facturado
  - `ordenesLaboratorio[]`: id, examen, prioridad (`NORMAL`, `URGENTE`), estado (`PENDIENTE`, `COMPLETADA`), resultado, fechaResultado, responsable, facturado
  - `formulas[]`: id, items[{medicamentoId, nombre, dosis, frecuencia, duracionDias, cantidad, cantidadDespachada}], fechaEmision, vigenteHasta, estado (`VIGENTE`, `DESPACHADA`, `VENCIDA`, `ANULADA`)
- `vacunas[]`: vacuna, dosis, lote, fechaAplicacion, proximaDosis
- `hospitalizaciones[]`: id, motivo, cubiculo, fechaIngreso, fechaAlta, evoluciones[], estado (`ACTIVA`, `ALTA`), dias, facturado

**Documento aparte:** `EsquemaVacunacion`: especie, vacuna, numeroDosis, intervaloDias

**Endpoints:**
- `GET /api/historias/{mascotaId}`
- Consultas:
  - `POST /api/consultas` (desde una cita `EN_ESPERA`; cambia la cita a `EN_ATENCION`)
  - `POST /api/consultas/{id}/signos-vitales`, `PUT /api/consultas/{id}`
  - `PATCH /api/consultas/{id}/cerrar` (el diagnóstico es obligatorio; la cita pasa a `ATENDIDA`)
- Laboratorio:
  - `POST /api/consultas/{id}/ordenes-laboratorio`
  - `GET /api/ordenes-laboratorio?estado=PENDIENTE` (urgentes primero)
  - `PUT /api/ordenes-laboratorio/{id}/resultado` (un resultado completado no se modifica: 409)
- Fórmulas:
  - `POST /api/consultas/{id}/formulas`
  - `GET /api/formulas/{id}/vigencia`
  - `PATCH /api/formulas/{id}/despacho` (lo usa ms-farmacia para descontar cantidades)
- Vacunación:
  - `POST /api/esquemas-vacunacion`
  - `POST /api/historias/{mascotaId}/vacunas`
  - `GET /api/vacunas/alertas?dias=7`
- Hospitalización:
  - `POST /api/hospitalizaciones`
  - `POST /api/hospitalizaciones/{id}/evoluciones`
  - `PATCH /api/hospitalizaciones/{id}/alta`
- Facturación:
  - `GET /api/historias/{mascotaId}/pendientes-facturar`
  - `PATCH /api/historias/items/{id}/facturado`

**Reglas:**
- **RN-01 (vacunación):** al registrar una dosis, calcula `proximaDosis = fechaAplicacion + intervaloDias` según el esquema de la especie. Rechaza las vacunas que no estén en el esquema (400). Las alertas muestran las dosis de los próximos N días y las vencidas.
- **RN-02, parte clínica (fórmula vigente):**
  - La fórmula tiene una vigencia de 30 días por defecto.
  - Es vigente si `hoy <= vigenteHasta`, no está `ANULADA` y le quedan cantidades pendientes.
  - Si la mascota tiene una alergia que coincide con el medicamento, responde una advertencia y exige `confirmarAlergia=true` para emitirla.
- La consulta cerrada no se edita.
- Hospitalizar exige un cubículo libre (configura 6 cubículos, C-01 a C-06).

### 4. ms-farmacia (8084)

**Documentos:**
- `Medicamento`: id, codigo (único), nombre, presentacion, precio, stockMinimo, stockTotal
- `Lote`: id, medicamentoId, numeroLote, cantidad, fechaVencimiento
- `MovimientoInventario` (kardex): medicamentoId, loteId, tipo (`ENTRADA`, `DESPACHO`, `AJUSTE`), cantidad, saldo, responsable, fecha, referencia
- `Despacho`: id, formulaId, mascotaId, items[], fecha, responsable, facturado
- `Proveedor`: id, nit (único), nombre, contacto
- `OrdenCompra`: id, proveedorId, items[], estado (`ENVIADA`, `CONFIRMADA`, `RECIBIDA`)

**Endpoints:**
- Medicamentos y lotes:
  - `POST /api/medicamentos`, `GET /api/medicamentos`
  - `POST /api/medicamentos/{id}/lotes`
  - `GET /api/medicamentos/{id}/kardex`
  - `GET /api/medicamentos/alertas-stock`
  - `GET /api/lotes/por-vencer?dias=30`
- Despachos:
  - `POST /api/despachos`
  - `GET /api/despachos/pendientes-facturar?mascotaId=`, `PATCH /api/despachos/{id}/facturado`
- Proveedores y compras:
  - `POST /api/proveedores`
  - `POST /api/ordenes-compra`
  - `PATCH /api/proveedores/me/ordenes/{id}/confirmar`
  - `POST /api/ordenes-compra/{id}/recepcion`

**Reglas:**
- **RN-02, parte de farmacia (no despachar sin fórmula vigente):**
  - Antes de despachar, consulta `GET /api/formulas/{id}/vigencia` en ms-historia-clinica.
  - Si la fórmula no está vigente, responde 422 con "No se puede despachar sin fórmula vigente".
  - Si la cantidad supera lo pendiente de la fórmula, responde 422.
  - Después de despachar, informa la cantidad a ms-historia-clinica.
- **RN-04 (inventario):**
  - Descuenta primero del lote que vence antes (FEFO).
  - El stock nunca queda negativo; si no alcanza, responde 409 "Stock insuficiente" sin modificar nada.
  - Cada movimiento queda en el kardex.
  - No se registran lotes vencidos.
  - Cuando el stock es menor o igual a `stockMinimo`, el medicamento aparece en las alertas.
- Todo el despacho debe ser **atómico**: si algo falla, no se descuenta nada. Usa transacciones de MongoDB o valida todo antes de escribir.

### 5. ms-facturacion (8085)

**Documentos:**
- `Tarifa`: id, servicio (`CONSULTA`, `EXAMEN`, `HOSPITALIZACION_DIA`, `PELUQUERIA`), precio, historial[]
- `Factura`: id, numero (`FV-0001`), mascotaId, propietarioId, items[{tipo, referenciaId, descripcion, cantidad, valorUnitario, iva, subtotal}], subtotal, descuentoPct, iva, total, estado (`PENDIENTE`, `PAGADA`, `ANULADA`), pagos[{medio, valor, fecha}], motivoAnulacion
- `Caja`: id, cajeroId, fechaApertura, montoInicial, fechaCierre, montoContado, diferencia

**Endpoints:**
- `PUT /api/tarifas/{id}`, `GET /api/tarifas`
- Facturas:
  - `POST /api/facturas` (recibe `mascotaId`)
  - `PATCH /api/facturas/{id}/descuento`
  - `POST /api/facturas/{id}/pagos`
  - `PATCH /api/facturas/{id}/anular`
  - `GET /api/facturas/{id}`
- Caja: `POST /api/cajas/apertura`, `POST /api/cajas/cierre`

**Reglas:**
- Para facturar, consulta los ítems pendientes en ms-historia-clinica (consultas cerradas, exámenes completados, hospitalizaciones con alta), ms-farmacia (despachos) y ms-agenda (peluquería). Arma una sola factura y marca cada ítem como facturado.
- Un ítem nunca se factura dos veces.
- Los descuentos de más del 20 % requieren el rol `ADMINISTRADOR` (si no, 403).
- La factura pasa a `PAGADA` cuando la suma de los pagos es igual al total; se permiten pagos mixtos.
- Al anular, se exige un motivo y los ítems vuelven a pendientes.

### Endpoints adicionales para el frontend (vetcare-web)

Además de los anteriores, agrega estos endpoints, que necesitan las vistas:

- **Portal del propietario** (rol `PROPIETARIO`): devuelven **solo** datos del `propietarioId` del token y responden 403 si se pide algo ajeno.
  - ms-pacientes: `GET /api/portal/mascotas`
  - ms-agenda: `GET /api/portal/citas`, `POST /api/portal/citas` (queda `PENDIENTE_CONFIRMACION`)
  - ms-historia-clinica: `GET /api/portal/mascotas/{id}/vacunas`, `GET /api/portal/mascotas/{id}/documentos` (fórmulas y resultados)
  - ms-facturacion: `GET /api/portal/facturas`
- **Portal del proveedor** (rol `PROVEEDOR`): ms-farmacia `GET /api/proveedores/me/ordenes`.
- **Indicadores para el tablero del administrador**: un `GET /api/reportes/resumen?desde=&hasta=` en cada servicio:
  - ms-agenda: citas atendidas y ocupación de cupos por veterinario.
  - ms-historia-clinica: consultas y hospitalizaciones activas.
  - ms-farmacia: despachos y medicamentos en alerta de stock.
  - ms-facturacion: ingresos por servicio y por medio de pago.
- **Listas para formularios**:
  - ms-pacientes: `GET /api/usuarios?rol=VETERINARIO` para elegir veterinario.
  - ms-historia-clinica: `GET /api/hospitalizaciones?estado=ACTIVA` y `GET /api/consultas?estado=ABIERTA&veterinarioId=`.
  - ms-facturacion: `GET /api/facturas?estado=&mascotaId=`.

## SEGURIDAD POR ROL (resumen)

| Rol | Puede |
|---|---|
| RECEPCIONISTA | Propietarios, mascotas y citas |
| VETERINARIO | Consultas, fórmulas, órdenes, vacunas y hospitalización |
| AUXILIAR | Signos vitales y evoluciones |
| LABORATORIO | Órdenes y resultados |
| FARMACIA | Medicamentos, lotes y despachos |
| PELUQUERIA | Citas de peluquería |
| CAJERO | Facturas, pagos y caja |
| PROPIETARIO | Solo lectura de **sus** mascotas, citas, vacunas y facturas (valida `propietarioId` del token) |
| PROVEEDOR | Solo **sus** órdenes de compra |
| ADMINISTRADOR | Todo |

Aplica los permisos con `@PreAuthorize`. Sin token responde 401; con un rol sin permiso, 403.

## CONFIGURACIÓN CON MONGODB ATLAS

Se usa **un solo clúster de MongoDB Atlas** (el gratuito M0 es suficiente) y cada microservicio usa su propia base de datos dentro de él.

El archivo `.env` de la raíz tiene este formato. Crea también `.env.example` con los mismos nombres y valores de ejemplo:

```properties
MONGODB_URI=mongodb+srv://USUARIO:CONTRASENA@CLUSTER.xxxxx.mongodb.net/?retryWrites=true&w=majority
JWT_SECRET=una-clave-larga-de-al-menos-32-caracteres
```

Cada servicio tiene un `application.yml` así (cambiando el puerto y el nombre de la base):

```yaml
spring:
  config:
    import: "optional:file:../.env[.properties],optional:file:./.env[.properties]"
  application:
    name: ms-pacientes
  data:
    mongodb:
      uri: ${MONGODB_URI}
      database: vetcare_pacientes
      auto-index-creation: true
server:
  port: ${PORT:8081}
jwt:
  secret: ${JWT_SECRET}
  expiracion-minutos: 480
services:
  pacientes.url: ${PACIENTES_URL:http://localhost:8081}
  agenda.url: ${AGENDA_URL:http://localhost:8082}
  historia.url: ${HISTORIA_URL:http://localhost:8083}
  farmacia.url: ${FARMACIA_URL:http://localhost:8084}
  facturacion.url: ${FACTURACION_URL:http://localhost:8085}
```

- `vetcare-web` usa el mismo esquema en el puerto `8080`, pero sin la sección `spring.data.mongodb` (no depende de Spring Data MongoDB).
- El `import` del `.env` permite ejecutar cada servicio desde Spring Tools (*Run As → Spring Boot App*) sin configurar variables a mano.
- Nunca escribas credenciales reales en el código ni en los `application.yml`.
- Atlas es un *replica set*, así que las transacciones de MongoDB funcionan. Activa `MongoTransactionManager` en ms-farmacia y ms-facturacion para las operaciones que deben ser atómicas.
- Los índices únicos (correo, documento, código, NIT) se declaran con `@Indexed(unique = true)`.

## FRONTEND CON THYMELEAF (módulo `vetcare-web`, puerto 8080)

### Cómo funciona

`vetcare-web` es una aplicación Spring MVC con Thymeleaf. **No tiene base de datos**: todo lo lee y lo escribe llamando por `RestClient` a los 5 microservicios, con las URL de la sección `services` de su `application.yml`. También importa el `.env`, igual que los demás servicios.

1. **Inicio de sesión:** formulario propio en `/login`.
   - Un `AuthenticationProvider` personalizado llama a `POST /api/auth/login` de ms-pacientes.
   - Si responde bien, crea la autenticación con el rol (`ROLE_<ROL>`) y guarda el **token JWT en la sesión HTTP** del usuario.
   - Cerrar sesión invalida la sesión.
2. **Token:** un interceptor de `RestClient` toma el token de la sesión y agrega `Authorization: Bearer <token>` a cada llamada.
   - Si una API responde 401, se cierra la sesión y se redirige al login con el aviso "Tu sesión expiró".
3. **Rutas por rol:** el `SecurityFilterChain` del módulo web protege las rutas por prefijo, y el menú lateral muestra solo las opciones del rol (`sec:authorize`).

   | Prefijo | Roles |
   |---|---|
   | `/recepcion/**` | RECEPCIONISTA |
   | `/veterinario/**` | VETERINARIO |
   | `/auxiliar/**` | AUXILIAR |
   | `/laboratorio/**` | LABORATORIO |
   | `/farmacia/**` | FARMACIA |
   | `/peluqueria/**` | PELUQUERIA |
   | `/caja/**` | CAJERO |
   | `/portal/**` | PROPIETARIO |
   | `/proveedor/**` | PROVEEDOR |
   | `/admin/**` | ADMINISTRADOR |

   El ADMINISTRADOR puede entrar a todas las rutas. Al iniciar sesión, cada rol llega a su página de inicio.
4. **Errores de las APIs:** un manejador central convierte las respuestas de error (`ErrorRespuesta`) en una `ApiException` con el `mensaje`.
   - Los controladores la capturan y muestran el mensaje con *flash attributes* (patrón Post/Redirect/Get) en una alerta Bootstrap. Así el usuario ve mensajes como "Sin cupos disponibles" o "No se puede despachar sin fórmula vigente".
   - Los errores de validación se muestran junto a cada campo del formulario.
5. **Formularios:** cada formulario usa un objeto *form* con Bean Validation (`th:object`, `th:field`, `th:errors`) y valida también en el servidor antes de llamar a la API.

### Estructura

```
vetcare-web/src/main/
├── java/com/vetcare/web/
│   ├── config/        ← SecurityConfig, RestClientConfig, AuthenticationProvider
│   ├── client/        ← un cliente por microservicio (PacientesClient, AgendaClient…)
│   ├── controller/    ← un controlador por área (RecepcionController, VeterinarioController…)
│   ├── dto/ y form/   ← objetos para recibir y enviar datos
│   └── exception/     ← ApiException y manejador global de errores de vista
└── resources/
    ├── templates/
    │   ├── layout/base.html            ← plantilla con barra lateral, navbar y alertas
    │   ├── fragments/                  ← menú, paginación, badges de estado, modales de confirmación
    │   ├── auth/login.html
    │   └── recepcion/ veterinario/ auxiliar/ laboratorio/ farmacia/
    │       peluqueria/ caja/ portal/ proveedor/ admin/   ← una carpeta de vistas por área
    └── static/css/vetcare.css y static/js/vetcare.js
```

### Diseño

- Interfaz en español, limpia y responsive, con la misma plantilla en todas las páginas.
- Color principal verde azulado (`#2A8C82`), barra lateral oscura (`#134E4A`) y logo de texto "VetCare" con el ícono de una huella (`bi-heart-pulse` o similar).
- Cada estado (cita, consulta, fórmula, factura) se muestra con un badge de color, definido en un fragmento reutilizable.
- Fechas en formato `dd/MM/yyyy` y valores en pesos colombianos (`$ 55.000`), con `#temporals` y `#numbers`.
- Confirmación (modal de Bootstrap) antes de acciones irreversibles: cancelar cita, cerrar consulta, anular factura.
- Tablas con búsqueda y paginación.

### Pantallas por rol

| Rol | Pantallas |
|---|---|
| Todos | **Login** (con una tabla de los usuarios de prueba visible solo cuando `app.datos-semilla` es `true`), **Mi perfil** y **Cambiar contraseña** |
| RECEPCIONISTA | **Propietarios:** buscar, crear, editar y ver sus mascotas. **Mascotas:** crear, editar e inactivar. **Agenda:** vista por día y veterinario con las franjas libres y los cupos restantes; agendar, reprogramar, cancelar con motivo y registrar llegada. **Alertas de vacunas** con el teléfono del propietario |
| VETERINARIO | **Mi agenda del día** con los pacientes en espera. **Atender consulta**, una pantalla con pestañas de Bootstrap: Signos vitales · Anamnesis y examen · Diagnóstico y plan · Órdenes de laboratorio · Fórmula (si hay alergia, alerta y casilla de confirmación) · Vacunas · Hospitalizar · Cerrar consulta. **Historia clínica** de la mascota como línea de tiempo (consultas, vacunas, exámenes, fórmulas, hospitalizaciones). **Esquemas de vacunación** |
| AUXILIAR | **Signos vitales** de las consultas abiertas. **Hospitalizados:** lista por cubículo y registro de evoluciones |
| LABORATORIO | **Órdenes pendientes** (urgentes primero, resaltadas) y **registrar resultado** |
| FARMACIA | **Inventario** con stock, lotes y alertas de stock mínimo resaltadas. **Lotes por vencer**. **Kardex** de cada medicamento. **Despachar:** buscar la fórmula, ver su vigencia y las cantidades pendientes y despachar; si no está vigente, el botón queda deshabilitado con el motivo. **Proveedores** y **órdenes de compra** (con la cantidad sugerida y la recepción de mercancía) |
| PELUQUERIA | **Agenda de peluquería** con sus propios cupos y **finalizar servicio** con observaciones |
| CAJERO | **Facturar:** elegir la mascota, ver los ítems pendientes de todos los servicios, generar la factura, aplicar descuento y registrar uno o varios pagos. **Facturas:** buscar, ver detalle, anular con motivo e imprimir (vista de impresión con CSS `@media print`). **Caja:** apertura y cierre con la diferencia |
| PROPIETARIO | **Portal:** panel con mis mascotas, próximas citas y vacunas pendientes; **carné de vacunación**; **solicitar cita**; **resultados y fórmulas**; **mis facturas** |
| PROVEEDOR | **Mis órdenes de compra** y **confirmar fecha de entrega** |
| ADMINISTRADOR | **Tablero** con tarjetas de indicadores y dos gráficas con Chart.js (los datos se pasan del modelo a JavaScript con `th:inline="javascript"`). **Usuarios:** crear, filtrar por rol y activar o desactivar. **Horarios y cupos** de los veterinarios y de peluquería. **Tarifas**. Acceso a todas las pantallas de los demás roles |

## DATOS SEMILLA

Usa un `CommandLineRunner` en cada servicio que se ejecute solo si las colecciones están vacías y la propiedad `app.datos-semilla` es `true` (por defecto `true`). Las mascotas, citas y fórmulas semilla deben quedar enlazadas entre servicios con los mismos ids, para que el flujo se pueda probar de inmediato. Debe crear:

- En ms-pacientes:
  - Un usuario por cada rol, con contraseña `Vetcare123*` y correos tipo `admin@vetcare.com`, `vet@vetcare.com`, etc.
  - 2 propietarios y 3 mascotas.
- En ms-agenda: el horario de un veterinario (lunes a viernes de 8:00 a 12:00, 8 cupos).
- En ms-historia-clinica: el esquema de vacunación canino (rabia: 1 dosis cada 365 días; múltiple: 3 dosis cada 21 días).
- En ms-farmacia: 5 medicamentos con lotes.
- En ms-facturacion: las tarifas.

## PRUEBAS

Pruebas unitarias con JUnit 5 y Mockito para **cada regla de negocio**, tomando los escenarios Gherkin del documento SDD como casos de prueba. Como mínimo:

- RN-01: el cálculo de la próxima dosis; rechazar una vacuna fuera del esquema.
- RN-02: despacho con fórmula vigente (pasa); fórmula vencida (422); cantidad mayor a la formulada (422).
- RN-03: cita con cupo (pasa); sin cupo (409); franja ocupada (409).
- RN-04: descuento FEFO; stock insuficiente (409) sin modificar el inventario; alerta de stock mínimo.
- Facturación: no facturar dos veces el mismo ítem; estado `PAGADA` con pago mixto.

Pon en cada prueba un comentario con el ID de la historia (por ejemplo, `// HU-053 Escenario: Fórmula no vigente`).

## FORMA DE TRABAJO (IMPORTANTE)

1. **Primero** lee `docs/specs/HU-VetCare-SDD.md` y genera un plan de implementación y una lista de tareas. Muéstramelos antes de escribir código.
2. Trabaja **por fases**. Al terminar cada fase ejecuta `mvn clean install` en la raíz y corrige los errores antes de continuar.
   - Fase 1: pom padre, `vetcare-common`, `.gitignore`, `.env.example`, y verificar la conexión a Atlas.
   - Fase 2: ms-pacientes con autenticación JWT.
   - Fase 3: ms-agenda.
   - Fase 4: ms-historia-clinica.
   - Fase 5: ms-farmacia.
   - Fase 6: ms-facturacion.
   - Fase 7: pruebas de las reglas de negocio (`mvn test` en verde).
   - Fase 8: `vetcare-web` base (módulo, clientes REST, login con sesión, seguridad por rol, plantilla base, menú y manejo de errores).
   - Fase 9: pantallas de recepción, veterinario, auxiliar y laboratorio.
   - Fase 10: pantallas de farmacia, peluquería, cajero, propietario, proveedor y administrador.
   - Fase 11: README y revisión final del flujo completo desde la interfaz.
3. No dejes métodos vacíos, pantallas "en construcción" ni comentarios del tipo `// TODO implementar`. Si algo queda fuera de esta versión, anótalo en el README, en una sección "Pendiente para la siguiente versión".
4. Si una instrucción de este prompt contradice el documento SDD, sigue el SDD y avísame.
5. Al final, el `README.md` debe explicar:
   - Cómo crear el clúster gratuito en MongoDB Atlas, el usuario de base de datos, permitir la IP (Network Access) y copiar la cadena de conexión al `.env`.
   - Cómo importar el proyecto en **Spring Tools** (*File → Import → Existing Maven Projects*) y arrancar los 6 módulos ejecutables (*Run As → Spring Boot App*, o desde el *Boot Dashboard*). También cómo arrancarlos por consola con `mvn -pl ms-pacientes spring-boot:run`.
   - Cómo ejecutar el frontend: arrancar `vetcare-web` como los demás (*Run As → Spring Boot App*) después de los 5 microservicios y abrir `http://localhost:8080`.
   - La URL de Swagger de cada servicio.
   - La tabla de usuarios de prueba.
   - Una **guía paso a paso para probar el flujo completo desde la interfaz**, indicando con qué usuario entrar en cada paso: recepcionista agenda la cita y registra la llegada → veterinario atiende, ordena examen → laboratorio registra el resultado → veterinario formula y cierra la consulta → farmacia despacha → veterinario hospitaliza y da de alta → cajero factura y registra el pago → propietario ve su factura en el portal.

## CRITERIOS DE ACEPTACIÓN DE ESTA VERSIÓN

- [ ] `mvn clean install` termina sin errores en la raíz y el proyecto se importa en Spring Tools sin errores.
- [ ] Los 5 servicios arrancan conectados a MongoDB Atlas y `/actuator/health` responde `UP`.
- [ ] Cada servicio muestra su Swagger UI y permite autorizar con el token.
- [ ] `vetcare-web` arranca en `http://localhost:8080` y todas las vistas Thymeleaf cargan sin errores de plantilla.
- [ ] Cada uno de los 10 roles inicia sesión y ve solo su menú y sus pantallas.
- [ ] El flujo completo de la guía del README funciona de principio a fin **desde la interfaz web**.
- [ ] Los errores de las reglas de negocio se muestran al usuario con su mensaje (por ejemplo, intentar despachar una fórmula vencida).
- [ ] Todas las pruebas de las reglas RN-01 a RN-04 pasan.
- [ ] No hay credenciales en el código: `.env` está en `.gitignore`.
