# Especificación de historias de usuario — VetCare (SDD)

> Documento de **Spec-Driven Development**: la especificación es la fuente de verdad. Cada historia de usuario define *qué* debe hacer el sistema y *cómo se verifica* (criterios en Gherkin), antes de escribir el código.

| Campo | Valor |
|---|---|
| Proyecto | VetCare – Sistema de Gestión para Clínica Veterinaria |
| Gerente del proyecto | Bryan Garcia |
| Patrocinador | Julian Barney Jaimes |
| Versión | 1.0 |
| Fecha | 3 de noviembre de 2026 |
| Estado | Aprobada para desarrollo |
| Metodología | Scrum · 4 sprints de 1 semana · 20 historias por sprint |
| Total | 8 épicas · 80 historias de usuario |

---

## 1. Contexto y objetivo

VetCare gestiona el flujo completo de atención de una clínica veterinaria con una historia clínica única por mascota:

```
Cita → Consulta → Órdenes de laboratorio → Fórmula → Hospitalización (opcional) → Facturación
```

El sistema se construye con **microservicios API REST en Java Spring Boot**, gestionados con **Maven**, persistidos en **MongoDB**, documentados con **Swagger (OpenAPI)**, versionados en **GitHub** y desplegados en **Render**. La historia clínica se modela como un documento por mascota con consultas, vacunas, exámenes y fórmulas embebidas, lo que encaja de forma natural con MongoDB.

## 2. Actores

| Rol | Responsabilidad principal |
|---|---|
| Recepcionista | Registra propietarios y mascotas, agenda citas y registra llegadas. |
| Veterinario | Atiende consultas, diagnostica, ordena exámenes, formula y hospitaliza. |
| Auxiliar veterinario | Registra signos vitales y el seguimiento de hospitalizados. |
| Laboratorio | Procesa órdenes y registra resultados. |
| Farmacia | Administra el inventario de medicamentos y despacha fórmulas. |
| Peluquería | Agenda y registra servicios de baño y estética. |
| Cajero | Factura, recibe pagos y cierra caja. |
| Propietario | Consulta en el portal a sus mascotas, citas, vacunas, documentos y facturas. |
| Proveedor | Consulta y confirma órdenes de compra. |
| Administrador | Gestiona usuarios, tarifas, cupos y reportes. |
| Equipo de desarrollo | Actor técnico de las historias de infraestructura, calidad y despliegue. |

## 3. Arquitectura de referencia

| Microservicio | Responsabilidad | Base de datos (MongoDB) | Ruta base |
|---|---|---|---|
| ms-pacientes | Propietarios y mascotas | vetcare_pacientes | `/api/propietarios, /api/mascotas` |
| ms-agenda | Horarios, cupos, citas y peluquería | vetcare_agenda | `/api/agenda, /api/citas` |
| ms-historia-clinica | Consultas, vacunas, laboratorio, fórmulas y hospitalización | vetcare_historia | `/api/historias, /api/consultas, /api/formulas, /api/hospitalizaciones` |
| ms-farmacia | Medicamentos, lotes, despachos, proveedores y compras | vetcare_farmacia | `/api/medicamentos, /api/despachos, /api/proveedores, /api/ordenes-compra` |
| ms-facturacion | Tarifas, facturas, pagos y caja | vetcare_facturacion | `/api/facturas, /api/tarifas, /api/cajas` |

La seguridad (JWT y roles) es transversal: cada microservicio valida el token y los permisos del rol. Los microservicios se comunican por REST (por ejemplo, ms-farmacia consulta en ms-historia-clinica la vigencia de una fórmula antes de despachar).

## 4. Reglas de negocio

| ID | Regla | Descripción | Historias que la implementan |
|---|---|---|---|
| RN-01 | Esquema de vacunación con fechas | Cada especie tiene un esquema de vacunas con número de dosis e intervalo en días. Al aplicar una dosis, el sistema calcula la fecha de la siguiente y alerta las próximas a vencer o vencidas. | HU-036, HU-037, HU-038, HU-039, HU-071, HU-077, HU-080 |
| RN-02 | No despachar sin fórmula vigente | Farmacia solo despacha medicamentos respaldados por una fórmula médica vigente (no vencida, no anulada y con cantidades pendientes). Nunca se despacha más de lo formulado. | HU-045, HU-046, HU-053, HU-077, HU-080 |
| RN-03 | Cupos por veterinario | Cada veterinario tiene un horario y un número máximo de citas por día. No se agenda una cita sin cupo disponible ni en una franja ya ocupada. | HU-017, HU-021, HU-022, HU-023, HU-024, HU-025, HU-028, HU-073, HU-077, HU-080 |
| RN-04 | Control de inventario de medicamentos | Cada movimiento (entrada, despacho, ajuste) actualiza el stock por lote. El stock nunca queda negativo, se despacha primero el lote que vence antes (FEFO) y se alerta cuando el stock llega al mínimo. | HU-051, HU-052, HU-053, HU-054, HU-055, HU-056, HU-058, HU-060, HU-077, HU-080 |

## 5. Convenciones

- **Formato:** *Como* [rol] *quiero* [acción] *para que* [beneficio].
- **Criterios de aceptación:** escenarios Gherkin en español (`Dado / Cuando / Entonces`); cada escenario se convierte en una prueba automatizada.
- **Prioridad:** Alta, Media o Baja (MoSCoW simplificado).
- **Puntos de historia:** escala del equipo de 8, 16, 24 y 32.
- **Códigos HTTP:** 200/201 éxito · 400 validación · 401 sin autenticar · 403 sin permiso · 404 no existe · 409 conflicto de estado o duplicado · 413 archivo muy grande · 422 regla de negocio incumplida.

## 6. Plan de sprints

| Sprint | Fechas | Épicas | Historias | Puntos |
|---|---|---|---|---|
| 1 | 3 – 9 nov 2026 | Seguridad, usuarios y roles · Pacientes y propietarios | HU-001 a HU-020 (20) | 240 |
| 2 | 10 – 16 nov 2026 | Agenda, citas y cupos · Historia clínica y vacunación | HU-021 a HU-040 (20) | 296 |
| 3 | 17 – 23 nov 2026 | Laboratorio, fórmulas y hospitalización · Farmacia, inventario y proveedores | HU-041 a HU-060 (20) | 280 |
| 4 | 24 – 30 nov 2026 | Facturación y caja · Portal del propietario, reportes y despliegue | HU-061 a HU-080 (20) | 296 |

## 7. Historias de usuario

### Épica 1 — Seguridad, usuarios y roles

**Sprint:** 1 (3 – 9 nov 2026) · **Microservicio:** Transversal (seguridad JWT en cada microservicio) · **Historias:** HU-001 a HU-010

#### HU-001 — Crear usuarios del personal con un rol asignado

> **Como** administrador, **quiero** crear usuarios del personal con un rol asignado, **para que** cada empleado acceda solo a las funciones de su área.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `POST /api/usuarios` | — |

**Criterio principal:** El correo es único y el rol debe ser uno de los 10 roles definidos.

```gherkin
# language: es
Característica: HU-001 crear usuarios del personal con un rol asignado

  Escenario: Crear usuario válido
    Dado que soy Administrador autenticado
    Cuando registro un usuario con correo nuevo y rol "VETERINARIO"
    Entonces el sistema guarda el usuario activo y responde 201

  Escenario: Correo duplicado
    Dado que ya existe un usuario con el correo "ana@vetcare.com"
    Cuando intento registrar otro usuario con ese correo
    Entonces el sistema responde 409 con el mensaje "El correo ya está registrado"
```

#### HU-002 — Iniciar sesión con mi correo y contraseña

> **Como** usuario del sistema, **quiero** iniciar sesión con mi correo y contraseña, **para que** obtenga un token que me permita usar el sistema según mi rol.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `POST /api/auth/login` | — |

**Criterio principal:** Credenciales válidas devuelven un token JWT con expiración; inválidas responden 401.

```gherkin
# language: es
Característica: HU-002 iniciar sesión con mi correo y contraseña

  Escenario: Inicio de sesión exitoso
    Dado que tengo un usuario activo
    Cuando envío mi correo y contraseña correctos
    Entonces recibo un token JWT con mi rol y su fecha de expiración

  Escenario: Credenciales inválidas
    Dado que tengo un usuario activo
    Cuando envío una contraseña incorrecta
    Entonces el sistema responde 401 sin indicar cuál dato falló
```

#### HU-003 — Restringir cada endpoint según el rol del usuario

> **Como** administrador, **quiero** restringir cada endpoint según el rol del usuario, **para que** se eviten accesos no autorizados a información clínica y financiera.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 24 | `Configuración Spring Security` | — |

**Criterio principal:** Un usuario sin permiso recibe 403 y sin token recibe 401.

```gherkin
# language: es
Característica: HU-003 restringir cada endpoint según el rol del usuario

  Escenario: Acceso permitido
    Dado que soy Veterinario autenticado
    Cuando consulto una historia clínica
    Entonces el sistema responde 200 con la información

  Escenario: Acceso denegado
    Dado que soy Cajero autenticado
    Cuando intento registrar un diagnóstico
    Entonces el sistema responde 403 "Acceso denegado"
```

#### HU-004 — Desactivar usuarios del personal

> **Como** administrador, **quiero** desactivar usuarios del personal, **para que** quien ya no trabaja en la clínica pierda el acceso.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 8 | `PATCH /api/usuarios/{id}/estado` | — |

**Criterio principal:** Un usuario inactivo no puede iniciar sesión y su historial se conserva.

```gherkin
# language: es
Característica: HU-004 desactivar usuarios del personal

  Escenario: Desactivar usuario
    Dado que existe un usuario activo
    Cuando cambio su estado a inactivo
    Entonces el usuario queda inactivo y sus registros anteriores se conservan

  Escenario: Login de usuario inactivo
    Dado que un usuario fue desactivado
    Cuando intenta iniciar sesión
    Entonces el sistema responde 401 "Usuario inactivo"
```

#### HU-005 — Cambiar mi contraseña

> **Como** usuario del sistema, **quiero** cambiar mi contraseña, **para que** mantenga mi cuenta segura.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `PUT /api/usuarios/me/contrasena` | — |

**Criterio principal:** Exige la contraseña actual y una nueva de mínimo 8 caracteres con letras y números.

```gherkin
# language: es
Característica: HU-005 cambiar mi contraseña

  Escenario: Cambio exitoso
    Dado que estoy autenticado
    Cuando envío mi contraseña actual y una nueva válida
    Entonces la contraseña se actualiza cifrada con BCrypt

  Escenario: Contraseña débil
    Dado que estoy autenticado
    Cuando envío una nueva contraseña de 5 caracteres
    Entonces el sistema responde 400 indicando la política de contraseñas
```

#### HU-006 — Consultar los usuarios filtrando por rol y estado

> **Como** administrador, **quiero** consultar los usuarios filtrando por rol y estado, **para que** controle el personal de cada área.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `GET /api/usuarios?rol=&estado=` | — |

**Criterio principal:** Permite filtrar por rol y estado y devuelve resultados paginados.

```gherkin
# language: es
Característica: HU-006 consultar los usuarios filtrando por rol y estado

  Escenario: Filtrar por rol
    Dado que existen usuarios de varios roles
    Cuando filtro por rol "FARMACIA"
    Entonces veo solo los usuarios de farmacia, paginados de a 10
```

#### HU-007 — Crear el repositorio en GitHub con los 5 microservicios Spring Boot gestionados con Maven

> **Como** equipo de desarrollo, **quiero** crear el repositorio en GitHub con los 5 microservicios Spring Boot gestionados con Maven, **para que** trabajemos sobre una base común y versionada.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `Repositorio GitHub` | — |

**Criterio principal:** Cada microservicio compila con mvn clean package y tiene su README.

```gherkin
# language: es
Característica: HU-007 crear el repositorio en GitHub con los 5 microservicios Spring Boot gestionados con Maven

  Escenario: Compilación de los microservicios
    Dado que clono el repositorio
    Cuando ejecuto mvn clean package en cada microservicio
    Entonces los 5 proyectos compilan sin errores
```

#### HU-008 — Conectar cada microservicio a su propia base de datos MongoDB

> **Como** equipo de desarrollo, **quiero** conectar cada microservicio a su propia base de datos MongoDB, **para que** cada servicio maneje sus datos de forma independiente.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `application.yml (spring.data.mongodb.uri)` | — |

**Criterio principal:** Cada servicio usa su propia base y la URI se lee de variables de entorno.

```gherkin
# language: es
Característica: HU-008 conectar cada microservicio a su propia base de datos MongoDB

  Escenario: Conexión por variable de entorno
    Dado que la variable MONGODB_URI está definida
    Cuando inicio el microservicio
    Entonces se conecta a su base de datos sin credenciales escritas en el código
```

#### HU-009 — Registrar una auditoría de accesos y operaciones críticas

> **Como** administrador, **quiero** registrar una auditoría de accesos y operaciones críticas, **para que** pueda rastrear quién hizo cada acción.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 16 | `GET /api/auditoria` | — |

**Criterio principal:** Guarda usuario, acción, fecha y hora en cada inicio de sesión, anulación y despacho.

```gherkin
# language: es
Característica: HU-009 registrar una auditoría de accesos y operaciones críticas

  Escenario: Registro de auditoría
    Dado que un cajero anula una factura
    Cuando la anulación se confirma
    Entonces queda un registro con usuario, acción, fecha, hora y documento afectado
```

#### HU-010 — Documentar los endpoints de autenticación y usuarios en Swagger

> **Como** equipo de desarrollo, **quiero** documentar los endpoints de autenticación y usuarios en Swagger, **para que** se puedan probar fácilmente.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `GET /swagger-ui.html` | — |

**Criterio principal:** Swagger UI muestra los endpoints y permite enviar el token Bearer.

```gherkin
# language: es
Característica: HU-010 documentar los endpoints de autenticación y usuarios en Swagger

  Escenario: Probar con token
    Dado que abro Swagger UI
    Cuando autorizo con un token válido y ejecuto un endpoint protegido
    Entonces obtengo la respuesta esperada
```

---

### Épica 2 — Pacientes y propietarios

**Sprint:** 1 (3 – 9 nov 2026) · **Microservicio:** ms-pacientes · **Historias:** HU-011 a HU-020

#### HU-011 — Registrar propietarios con documento, nombre, teléfono, correo y dirección

> **Como** recepcionista, **quiero** registrar propietarios con documento, nombre, teléfono, correo y dirección, **para que** pueda contactarlos y asociarles sus mascotas.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `POST /api/propietarios` | — |

**Criterio principal:** El documento es único y el teléfono y el correo deben tener un formato válido.

```gherkin
# language: es
Característica: HU-011 registrar propietarios con documento, nombre, teléfono, correo y dirección

  Escenario: Registro exitoso
    Dado que el documento 1098765432 no existe
    Cuando registro al propietario con datos completos
    Entonces el sistema lo guarda y responde 201 con su id

  Escenario: Documento duplicado
    Dado que el documento 1098765432 ya existe
    Cuando intento registrarlo de nuevo
    Entonces el sistema responde 409 "Propietario ya registrado"
```

#### HU-012 — Registrar una mascota con nombre, especie, raza, sexo, fecha de nacimiento y peso asociada a su propietario

> **Como** recepcionista, **quiero** registrar una mascota con nombre, especie, raza, sexo, fecha de nacimiento y peso asociada a su propietario, **para que** se pueda abrir su historia clínica.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `POST /api/mascotas` | — |

**Criterio principal:** No se registra una mascota sin propietario existente y se le asigna un código único.

```gherkin
# language: es
Característica: HU-012 registrar una mascota con nombre, especie, raza, sexo, fecha de nacimiento y peso asociada a su propietario

  Escenario: Registro de mascota
    Dado que existe el propietario con id P-001
    Cuando registro a "Max", canino, criollo
    Entonces la mascota queda activa, con código único y una historia clínica vacía

  Escenario: Propietario inexistente
    Dado que el propietario P-999 no existe
    Cuando intento registrar una mascota para él
    Entonces el sistema responde 404 "Propietario no encontrado"
```

#### HU-013 — Buscar propietarios por documento o nombre

> **Como** recepcionista, **quiero** buscar propietarios por documento o nombre, **para que** los encuentre rápido cuando llegan a la clínica.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 8 | `GET /api/propietarios?q=` | — |

**Criterio principal:** La búsqueda es parcial, no distingue mayúsculas y devuelve resultados paginados.

```gherkin
# language: es
Característica: HU-013 buscar propietarios por documento o nombre

  Escenario: Búsqueda parcial
    Dado que existe la propietaria "María Gómez"
    Cuando busco "gom"
    Entonces el resultado incluye a María Gómez
```

#### HU-014 — Actualizar los datos de contacto de un propietario

> **Como** recepcionista, **quiero** actualizar los datos de contacto de un propietario, **para que** la información se mantenga vigente.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `PUT /api/propietarios/{id}` | — |

**Criterio principal:** No permite cambiar el documento por uno que ya pertenece a otro propietario.

```gherkin
# language: es
Característica: HU-014 actualizar los datos de contacto de un propietario

  Escenario: Actualizar teléfono
    Dado que existe el propietario P-001
    Cuando cambio su teléfono
    Entonces el sistema guarda el nuevo teléfono y la fecha de modificación
```

#### HU-015 — Consultar las mascotas de un propietario

> **Como** recepcionista, **quiero** consultar las mascotas de un propietario, **para que** vea todos sus pacientes en una sola vista.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 8 | `GET /api/propietarios/{id}/mascotas` | — |

**Criterio principal:** Lista las mascotas activas con especie, raza y edad calculada.

```gherkin
# language: es
Característica: HU-015 consultar las mascotas de un propietario

  Escenario: Listar mascotas
    Dado que el propietario tiene 2 mascotas activas y 1 inactiva
    Cuando consulto sus mascotas
    Entonces veo las 2 activas con su edad calculada a la fecha
```

#### HU-016 — Registrar alergias y condiciones crónicas de la mascota

> **Como** veterinario, **quiero** registrar alergias y condiciones crónicas de la mascota, **para que** las tenga presentes al formular.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Alta | 16 | `PATCH /api/mascotas/{id}/alertas` | — |

**Criterio principal:** Las alertas quedan visibles en la ficha y en la historia clínica.

```gherkin
# language: es
Característica: HU-016 registrar alergias y condiciones crónicas de la mascota

  Escenario: Registrar alergia
    Dado que la mascota "Max" no tiene alergias
    Cuando registro alergia a la penicilina
    Entonces la alerta aparece en su ficha y en la historia clínica
```

#### HU-017 — Inactivar una mascota o registrar su fallecimiento

> **Como** recepcionista, **quiero** inactivar una mascota o registrar su fallecimiento, **para que** no se le asignen nuevas citas.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `PATCH /api/mascotas/{id}/estado` | RN-03 |

**Criterio principal:** Una mascota inactiva no admite nuevas citas y su historia clínica se conserva.

```gherkin
# language: es
Característica: HU-017 inactivar una mascota o registrar su fallecimiento

  Escenario: Mascota inactiva
    Dado que la mascota fue marcada como fallecida
    Cuando intento agendarle una cita
    Entonces el sistema rechaza la cita con el mensaje "Mascota inactiva"
```

#### HU-018 — Transferir una mascota a otro propietario

> **Como** recepcionista, **quiero** transferir una mascota a otro propietario, **para que** se refleje el cambio de dueño.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Baja | 8 | `PATCH /api/mascotas/{id}/propietario` | — |

**Criterio principal:** Guarda el historial de propietarios anteriores con la fecha del cambio.

```gherkin
# language: es
Característica: HU-018 transferir una mascota a otro propietario

  Escenario: Transferencia
    Dado que "Luna" pertenece al propietario P-001
    Cuando la transfiero al propietario P-002
    Entonces Luna aparece en P-002 y queda el registro de P-001 como propietario anterior
```

#### HU-019 — Consultar un reporte de mascotas por especie y raza

> **Como** administrador, **quiero** consultar un reporte de mascotas por especie y raza, **para que** conozca la población que atiende la clínica.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Baja | 8 | `GET /api/mascotas/reportes/especies` | — |

**Criterio principal:** Muestra el total de mascotas activas agrupado por especie y raza.

```gherkin
# language: es
Característica: HU-019 consultar un reporte de mascotas por especie y raza

  Escenario: Reporte por especie
    Dado que hay mascotas caninas y felinas registradas
    Cuando consulto el reporte
    Entonces veo los totales por especie y raza
```

#### HU-020 — Documentar la API de pacientes y propietarios en Swagger

> **Como** equipo de desarrollo, **quiero** documentar la API de pacientes y propietarios en Swagger, **para que** los demás microservicios se integren con ella.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 1 | Media | 8 | `GET /swagger-ui.html (ms-pacientes)` | — |

**Criterio principal:** Todos los endpoints tienen descripción, ejemplos y códigos de respuesta.

```gherkin
# language: es
Característica: HU-020 documentar la API de pacientes y propietarios en Swagger

  Escenario: Documentación completa
    Dado que abro Swagger de ms-pacientes
    Cuando reviso los endpoints
    Entonces cada uno muestra descripción, ejemplo y los códigos 200/201/400/404/409
```

---

### Épica 3 — Agenda, citas y cupos

**Sprint:** 2 (10 – 16 nov 2026) · **Microservicio:** ms-agenda · **Historias:** HU-021 a HU-030

#### HU-021 — Configurar el horario y el número de cupos diarios de cada veterinario

> **Como** administrador, **quiero** configurar el horario y el número de cupos diarios de cada veterinario, **para que** no se sobrecargue la agenda.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `POST /api/agenda/veterinarios/{id}/horario` | RN-03 |

**Criterio principal:** Define días, franjas horarias, duración de la cita y número máximo de citas por día.

```gherkin
# language: es
Característica: HU-021 configurar el horario y el número de cupos diarios de cada veterinario

  Escenario: Configurar cupos
    Dado que existe el veterinario V-01
    Cuando defino lunes a viernes de 8:00 a 12:00 con 8 cupos diarios y citas de 30 min
    Entonces el sistema genera las franjas disponibles

  Escenario: Cupos inválidos
    Dado que configuro un horario
    Cuando indico 0 cupos o una hora final menor a la inicial
    Entonces el sistema responde 400
```

#### HU-022 — Agendar una cita indicando mascota, veterinario, fecha, hora y motivo

> **Como** recepcionista, **quiero** agendar una cita indicando mascota, veterinario, fecha, hora y motivo, **para que** se reserve la atención.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 24 | `POST /api/citas` | RN-03 |

**Criterio principal:** Rechaza la cita si el veterinario no tiene cupo o la franja ya está ocupada.

```gherkin
# language: es
Característica: HU-022 agendar una cita indicando mascota, veterinario, fecha, hora y motivo

  Escenario: Cita con cupo
    Dado que el veterinario V-01 tiene cupos el 12/11/2026 a las 9:00
    Cuando agendo una cita para "Max"
    Entonces la cita queda Confirmada y se descuenta un cupo

  Escenario: Sin cupo
    Dado que el veterinario V-01 ya tiene 8 citas el 12/11/2026
    Cuando intento agendar otra ese día
    Entonces el sistema responde 409 "Sin cupos disponibles"

  Escenario: Franja ocupada
    Dado que la franja de las 9:00 ya está reservada
    Cuando intento agendar en esa franja
    Entonces el sistema responde 409 "Franja no disponible"
```

#### HU-023 — Consultar la disponibilidad de los veterinarios por fecha

> **Como** recepcionista, **quiero** consultar la disponibilidad de los veterinarios por fecha, **para que** ofrezca horarios libres al propietario.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `GET /api/agenda/disponibilidad?fecha=` | RN-03 |

**Criterio principal:** Muestra las franjas libres y los cupos restantes de cada veterinario.

```gherkin
# language: es
Característica: HU-023 consultar la disponibilidad de los veterinarios por fecha

  Escenario: Consultar disponibilidad
    Dado que V-01 tiene 3 citas de 8 cupos
    Cuando consulto la disponibilidad del día
    Entonces veo 5 cupos restantes y las franjas libres
```

#### HU-024 — Solicitar una cita desde el portal

> **Como** propietario, **quiero** solicitar una cita desde el portal, **para que** no tenga que llamar a la clínica.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Media | 16 | `POST /api/portal/citas` | RN-03 |

**Criterio principal:** Solo para sus mascotas y en franjas disponibles; queda Pendiente de confirmación.

```gherkin
# language: es
Característica: HU-024 solicitar una cita desde el portal

  Escenario: Solicitud desde el portal
    Dado que soy propietario autenticado y hay franjas libres
    Cuando solicito una cita para mi mascota
    Entonces la cita queda Pendiente de confirmación y reserva el cupo

  Escenario: Mascota ajena
    Dado que soy propietario autenticado
    Cuando intento solicitar una cita para una mascota que no es mía
    Entonces el sistema responde 403
```

#### HU-025 — Reprogramar o cancelar una cita

> **Como** recepcionista, **quiero** reprogramar o cancelar una cita, **para que** se libere o se mueva el cupo.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `PATCH /api/citas/{id}` | RN-03 |

**Criterio principal:** Al cancelar se libera el cupo; la cancelación exige un motivo.

```gherkin
# language: es
Característica: HU-025 reprogramar o cancelar una cita

  Escenario: Cancelar cita
    Dado que existe una cita Confirmada
    Cuando la cancelo con el motivo "Propietario no puede asistir"
    Entonces la cita queda Cancelada y el cupo vuelve a estar disponible

  Escenario: Cancelar sin motivo
    Dado que existe una cita Confirmada
    Cuando intento cancelarla sin motivo
    Entonces el sistema responde 400
```

#### HU-026 — Registrar la llegada del paciente (check-in)

> **Como** recepcionista, **quiero** registrar la llegada del paciente (check-in), **para que** el veterinario sepa que la mascota está en espera.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 8 | `PATCH /api/citas/{id}/llegada` | — |

**Criterio principal:** La cita cambia a En espera y registra la hora de llegada.

```gherkin
# language: es
Característica: HU-026 registrar la llegada del paciente (check-in)

  Escenario: Check-in
    Dado que la cita de "Max" está Confirmada para hoy
    Cuando registro su llegada
    Entonces la cita pasa a En espera con la hora de llegada
```

#### HU-027 — Ver mi agenda del día

> **Como** veterinario, **quiero** ver mi agenda del día, **para que** organice mis consultas.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 8 | `GET /api/citas?veterinarioId=&fecha=` | — |

**Criterio principal:** Lista las citas del día ordenadas por hora y con su estado.

```gherkin
# language: es
Característica: HU-027 ver mi agenda del día

  Escenario: Agenda del día
    Dado que tengo 5 citas hoy
    Cuando consulto mi agenda
    Entonces veo las 5 citas ordenadas por hora con su estado
```

#### HU-028 — Agendar servicios de baño y estética con cupos propios

> **Como** personal de peluquería, **quiero** agendar servicios de baño y estética con cupos propios, **para que** organice el trabajo del área de peluquería.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Media | 16 | `POST /api/citas/peluqueria` | RN-03 |

**Criterio principal:** Los cupos de peluquería son independientes de los cupos de los veterinarios.

```gherkin
# language: es
Característica: HU-028 agendar servicios de baño y estética con cupos propios

  Escenario: Agendar baño
    Dado que peluquería tiene cupos el sábado
    Cuando agendo un baño para "Luna"
    Entonces el cupo de peluquería se descuenta sin afectar los cupos veterinarios
```

#### HU-029 — Registrar el servicio realizado con sus observaciones

> **Como** personal de peluquería, **quiero** registrar el servicio realizado con sus observaciones, **para que** quede constancia y pase a facturación.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Media | 8 | `PATCH /api/citas/peluqueria/{id}/finalizar` | — |

**Criterio principal:** Al finalizar, el servicio queda en estado Pendiente de facturar.

```gherkin
# language: es
Característica: HU-029 registrar el servicio realizado con sus observaciones

  Escenario: Finalizar servicio
    Dado que el baño de "Luna" está en curso
    Cuando lo finalizo con observaciones
    Entonces el servicio queda Pendiente de facturar
```

#### HU-030 — Recibir un recordatorio de la cita 24 horas antes

> **Como** propietario, **quiero** recibir un recordatorio de la cita 24 horas antes, **para que** no la olvide.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Baja | 16 | `Tarea programada (@Scheduled)` | — |

**Criterio principal:** Envía un correo 24 horas antes a las citas Confirmadas.

```gherkin
# language: es
Característica: HU-030 recibir un recordatorio de la cita 24 horas antes

  Escenario: Envío de recordatorio
    Dado que tengo una cita confirmada para mañana a las 9:00
    Cuando se ejecuta la tarea programada
    Entonces recibo un correo con fecha, hora, mascota y veterinario
```

---

### Épica 4 — Historia clínica y vacunación

**Sprint:** 2 (10 – 16 nov 2026) · **Microservicio:** ms-historia-clinica · **Historias:** HU-031 a HU-040

#### HU-031 — Abrir una consulta a partir de una cita en espera

> **Como** veterinario, **quiero** abrir una consulta a partir de una cita en espera, **para que** la atención quede vinculada a la cita y a la mascota.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `POST /api/consultas` | — |

**Criterio principal:** Solo se abre desde una cita En espera, que pasa a En atención.

```gherkin
# language: es
Característica: HU-031 abrir una consulta a partir de una cita en espera

  Escenario: Abrir consulta
    Dado que la cita de "Max" está En espera
    Cuando abro la consulta
    Entonces se crea la consulta en su historia clínica y la cita pasa a En atención

  Escenario: Cita no válida
    Dado que la cita está Cancelada
    Cuando intento abrir una consulta
    Entonces el sistema responde 409
```

#### HU-032 — Registrar los signos vitales antes de la consulta

> **Como** auxiliar veterinario, **quiero** registrar los signos vitales antes de la consulta, **para que** el veterinario los tenga disponibles.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 8 | `POST /api/consultas/{id}/signos-vitales` | — |

**Criterio principal:** Registra peso, temperatura, frecuencia cardiaca y respiratoria con validación de rangos.

```gherkin
# language: es
Característica: HU-032 registrar los signos vitales antes de la consulta

  Escenario: Registro de signos
    Dado que la consulta está abierta
    Cuando registro peso 12,5 kg y temperatura 38,6 °C
    Entonces los datos quedan en la consulta

  Escenario: Valor fuera de rango
    Dado que la consulta está abierta
    Cuando registro temperatura de 60 °C
    Entonces el sistema responde 400 "Valor fuera de rango"
```

#### HU-033 — Registrar anamnesis, examen físico, diagnóstico y plan de tratamiento

> **Como** veterinario, **quiero** registrar anamnesis, examen físico, diagnóstico y plan de tratamiento, **para que** quede documentada la atención.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 24 | `PUT /api/consultas/{id}` | — |

**Criterio principal:** El diagnóstico es obligatorio para cerrar la consulta.

```gherkin
# language: es
Característica: HU-033 registrar anamnesis, examen físico, diagnóstico y plan de tratamiento

  Escenario: Registrar atención
    Dado que la consulta está abierta
    Cuando registro anamnesis, examen físico y diagnóstico
    Entonces la información se guarda en la historia clínica de la mascota
```

#### HU-034 — Consultar la historia clínica completa de una mascota

> **Como** veterinario, **quiero** consultar la historia clínica completa de una mascota, **para que** tome decisiones con sus antecedentes.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `GET /api/historias/{mascotaId}` | — |

**Criterio principal:** Muestra consultas, vacunas, exámenes y fórmulas en orden cronológico desde un único documento por mascota.

```gherkin
# language: es
Característica: HU-034 consultar la historia clínica completa de una mascota

  Escenario: Ver historia
    Dado que "Max" tiene 3 consultas y 2 vacunas
    Cuando consulto su historia clínica
    Entonces veo todo en orden cronológico, de la más reciente a la más antigua
```

#### HU-035 — Cerrar la consulta

> **Como** veterinario, **quiero** cerrar la consulta, **para que** quede inmodificable y pase a facturación.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `PATCH /api/consultas/{id}/cerrar` | — |

**Criterio principal:** Una consulta cerrada no se edita; solo admite notas aclaratorias con fecha y autor.

```gherkin
# language: es
Característica: HU-035 cerrar la consulta

  Escenario: Cerrar consulta
    Dado que la consulta tiene diagnóstico
    Cuando la cierro
    Entonces queda Cerrada y Pendiente de facturar

  Escenario: Cerrar sin diagnóstico
    Dado que la consulta no tiene diagnóstico
    Cuando intento cerrarla
    Entonces el sistema responde 400 "Diagnóstico obligatorio"
```

#### HU-036 — Definir el esquema de vacunación por especie

> **Como** veterinario, **quiero** definir el esquema de vacunación por especie, **para que** se estandarice la vacunación.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `POST /api/esquemas-vacunacion` | RN-01 |

**Criterio principal:** Cada vacuna del esquema tiene especie, número de dosis e intervalo en días.

```gherkin
# language: es
Característica: HU-036 definir el esquema de vacunación por especie

  Escenario: Definir esquema
    Dado que no existe esquema para felinos
    Cuando registro la vacuna triple felina con 3 dosis cada 21 días
    Entonces el esquema queda activo para felinos
```

#### HU-037 — Registrar la vacuna aplicada con lote y fecha

> **Como** veterinario, **quiero** registrar la vacuna aplicada con lote y fecha, **para que** lleve el control de vacunación.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Alta | 16 | `POST /api/historias/{mascotaId}/vacunas` | RN-01 |

**Criterio principal:** Calcula automáticamente la fecha de la siguiente dosis según el esquema.

```gherkin
# language: es
Característica: HU-037 registrar la vacuna aplicada con lote y fecha

  Escenario: Calcular próxima dosis
    Dado que el esquema indica un intervalo de 21 días
    Cuando registro la dosis 1 el 10/11/2026
    Entonces la próxima dosis queda programada para el 01/12/2026

  Escenario: Vacuna fuera de esquema
    Dado que la vacuna no pertenece al esquema de la especie
    Cuando intento registrarla
    Entonces el sistema responde 400
```

#### HU-038 — Consultar las vacunas próximas a vencer o vencidas

> **Como** recepcionista, **quiero** consultar las vacunas próximas a vencer o vencidas, **para que** contacte a los propietarios a tiempo.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Media | 16 | `GET /api/vacunas/alertas?dias=7` | RN-01 |

**Criterio principal:** Lista mascotas con dosis en los próximos 7 días o ya vencidas.

```gherkin
# language: es
Característica: HU-038 consultar las vacunas próximas a vencer o vencidas

  Escenario: Alertas de vacunación
    Dado que "Max" tiene una dosis para dentro de 5 días y "Luna" una vencida
    Cuando consulto las alertas
    Entonces veo a Max como Próxima y a Luna como Vencida, con el teléfono del propietario
```

#### HU-039 — Consultar el carné de vacunación de mi mascota

> **Como** propietario, **quiero** consultar el carné de vacunación de mi mascota, **para que** sepa cuándo debo vacunarla.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Media | 8 | `GET /api/portal/mascotas/{id}/vacunas` | RN-01 |

**Criterio principal:** Muestra vacunas aplicadas, fechas y próxima dosis, solo de sus mascotas.

```gherkin
# language: es
Característica: HU-039 consultar el carné de vacunación de mi mascota

  Escenario: Ver carné
    Dado que soy propietario de "Max"
    Cuando consulto su carné
    Entonces veo sus vacunas aplicadas y la fecha de la próxima dosis
```

#### HU-040 — Adjuntar archivos como radiografías o PDF a la historia clínica

> **Como** veterinario, **quiero** adjuntar archivos como radiografías o PDF a la historia clínica, **para que** se conserven las evidencias.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 2 | Baja | 16 | `POST /api/historias/{mascotaId}/adjuntos` | — |

**Criterio principal:** Acepta PDF, JPG o PNG de máximo 5 MB por archivo.

```gherkin
# language: es
Característica: HU-040 adjuntar archivos como radiografías o PDF a la historia clínica

  Escenario: Adjuntar archivo
    Dado que la consulta está abierta
    Cuando adjunto una radiografía JPG de 2 MB
    Entonces el archivo queda vinculado a la consulta

  Escenario: Archivo muy grande
    Dado que la consulta está abierta
    Cuando adjunto un archivo de 8 MB
    Entonces el sistema responde 413
```

---

### Épica 5 — Laboratorio, fórmulas y hospitalización

**Sprint:** 3 (17 – 23 nov 2026) · **Microservicio:** ms-historia-clinica · **Historias:** HU-041 a HU-050

#### HU-041 — Crear órdenes de laboratorio desde la consulta

> **Como** veterinario, **quiero** crear órdenes de laboratorio desde la consulta, **para que** solicite los exámenes necesarios.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 16 | `POST /api/consultas/{id}/ordenes-laboratorio` | — |

**Criterio principal:** La orden queda vinculada a la consulta, con prioridad y en estado Pendiente.

```gherkin
# language: es
Característica: HU-041 crear órdenes de laboratorio desde la consulta

  Escenario: Crear orden
    Dado que la consulta de "Max" está abierta
    Cuando ordeno un hemograma con prioridad Urgente
    Entonces la orden queda Pendiente y visible para laboratorio
```

#### HU-042 — Consultar las órdenes pendientes

> **Como** personal de laboratorio, **quiero** consultar las órdenes pendientes, **para que** las procese en el orden correcto.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 8 | `GET /api/ordenes-laboratorio?estado=PENDIENTE` | — |

**Criterio principal:** Lista las órdenes por prioridad (urgentes primero) y por fecha.

```gherkin
# language: es
Característica: HU-042 consultar las órdenes pendientes

  Escenario: Ordenar por prioridad
    Dado que hay una orden normal de ayer y una urgente de hoy
    Cuando consulto las pendientes
    Entonces la orden urgente aparece primero
```

#### HU-043 — Registrar los resultados de un examen

> **Como** personal de laboratorio, **quiero** registrar los resultados de un examen, **para que** el veterinario pueda consultarlos.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 16 | `PUT /api/ordenes-laboratorio/{id}/resultado` | — |

**Criterio principal:** La orden pasa a Completada con fecha y responsable; el resultado no se modifica después.

```gherkin
# language: es
Característica: HU-043 registrar los resultados de un examen

  Escenario: Registrar resultado
    Dado que la orden está Pendiente
    Cuando registro el resultado del hemograma
    Entonces la orden queda Completada con mi usuario y la fecha

  Escenario: Modificar resultado
    Dado que la orden ya está Completada
    Cuando intento cambiar el resultado
    Entonces el sistema responde 409
```

#### HU-044 — Ver los resultados de laboratorio en la historia clínica

> **Como** veterinario, **quiero** ver los resultados de laboratorio en la historia clínica, **para que** ajuste el diagnóstico.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 8 | `GET /api/historias/{mascotaId}/laboratorio` | — |

**Criterio principal:** Los resultados aparecen en la consulta asociada y se notifica al veterinario.

```gherkin
# language: es
Característica: HU-044 ver los resultados de laboratorio en la historia clínica

  Escenario: Ver resultado
    Dado que laboratorio completó el hemograma de "Max"
    Cuando abro su historia clínica
    Entonces veo el resultado en la consulta y una notificación de resultado nuevo
```

#### HU-045 — Emitir una fórmula médica con medicamento, dosis, frecuencia, duración y cantidad

> **Como** veterinario, **quiero** emitir una fórmula médica con medicamento, dosis, frecuencia, duración y cantidad, **para que** la mascota reciba su tratamiento.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 24 | `POST /api/consultas/{id}/formulas` | RN-02 |

**Criterio principal:** La fórmula tiene vigencia (30 días por defecto), usa solo medicamentos del catálogo y alerta si hay alergia registrada.

```gherkin
# language: es
Característica: HU-045 emitir una fórmula médica con medicamento, dosis, frecuencia, duración y cantidad

  Escenario: Emitir fórmula
    Dado que la consulta está abierta
    Cuando formulo amoxicilina 250 mg cada 12 h por 7 días, 14 tabletas
    Entonces se crea la fórmula Vigente hasta 30 días después

  Escenario: Alergia registrada
    Dado que la mascota es alérgica a la penicilina
    Cuando formulo amoxicilina
    Entonces el sistema muestra una alerta y exige confirmación del veterinario
```

#### HU-046 — Consultar si una fórmula está vigente

> **Como** personal de farmacia, **quiero** consultar si una fórmula está vigente, **para que** sepa si puedo despachar.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 8 | `GET /api/formulas/{id}/vigencia` | RN-02 |

**Criterio principal:** Es vigente si no ha vencido, no está anulada y tiene cantidades pendientes.

```gherkin
# language: es
Característica: HU-046 consultar si una fórmula está vigente

  Escenario: Fórmula vigente
    Dado que la fórmula se emitió hace 5 días y no se ha despachado
    Cuando consulto su vigencia
    Entonces el sistema responde Vigente con las cantidades pendientes

  Escenario: Fórmula vencida
    Dado que la fórmula se emitió hace 40 días
    Cuando consulto su vigencia
    Entonces el sistema responde No vigente: Vencida
```

#### HU-047 — Ordenar la hospitalización de una mascota con motivo y cubículo

> **Como** veterinario, **quiero** ordenar la hospitalización de una mascota con motivo y cubículo, **para que** quede internada bajo control.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `POST /api/hospitalizaciones` | — |

**Criterio principal:** Solo se hospitaliza si hay un cubículo disponible.

```gherkin
# language: es
Característica: HU-047 ordenar la hospitalización de una mascota con motivo y cubículo

  Escenario: Hospitalizar
    Dado que el cubículo C-02 está libre
    Cuando hospitalizo a "Max" por deshidratación
    Entonces el cubículo queda ocupado y la hospitalización Activa

  Escenario: Sin cubículo
    Dado que todos los cubículos están ocupados
    Cuando intento hospitalizar
    Entonces el sistema responde 409 "Sin cubículos disponibles"
```

#### HU-048 — Registrar evoluciones y medicamentos administrados durante la hospitalización

> **Como** auxiliar veterinario, **quiero** registrar evoluciones y medicamentos administrados durante la hospitalización, **para que** haya seguimiento continuo del paciente.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `POST /api/hospitalizaciones/{id}/evoluciones` | — |

**Criterio principal:** Cada registro guarda fecha, hora y responsable.

```gherkin
# language: es
Característica: HU-048 registrar evoluciones y medicamentos administrados durante la hospitalización

  Escenario: Registrar evolución
    Dado que "Max" está hospitalizado
    Cuando registro temperatura y suero administrado
    Entonces el registro queda con fecha, hora y mi usuario
```

#### HU-049 — Dar de alta hospitalaria

> **Como** veterinario, **quiero** dar de alta hospitalaria, **para que** se libere el cubículo y se facture la estancia.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `PATCH /api/hospitalizaciones/{id}/alta` | — |

**Criterio principal:** Calcula los días de estancia, libera el cubículo y deja la estancia Pendiente de facturar.

```gherkin
# language: es
Característica: HU-049 dar de alta hospitalaria

  Escenario: Dar de alta
    Dado que "Max" ingresó el 18/11/2026
    Cuando le doy de alta el 21/11/2026
    Entonces se registran 3 días de estancia y el cubículo queda libre
```

#### HU-050 — Consultar los resultados de laboratorio y fórmulas de mi mascota

> **Como** propietario, **quiero** consultar los resultados de laboratorio y fórmulas de mi mascota, **para que** siga su tratamiento.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Baja | 8 | `GET /api/portal/mascotas/{id}/documentos` | — |

**Criterio principal:** Solo ve documentos de sus mascotas que el veterinario haya publicado.

```gherkin
# language: es
Característica: HU-050 consultar los resultados de laboratorio y fórmulas de mi mascota

  Escenario: Ver documentos
    Dado que soy propietario de "Max" y su fórmula fue publicada
    Cuando consulto sus documentos
    Entonces veo la fórmula y los resultados publicados
```

---

### Épica 6 — Farmacia, inventario y proveedores

**Sprint:** 3 (17 – 23 nov 2026) · **Microservicio:** ms-farmacia · **Historias:** HU-051 a HU-060

#### HU-051 — Registrar medicamentos e insumos con código, presentación, precio y stock mínimo

> **Como** personal de farmacia, **quiero** registrar medicamentos e insumos con código, presentación, precio y stock mínimo, **para que** se mantenga el catálogo de farmacia.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 16 | `POST /api/medicamentos` | RN-04 |

**Criterio principal:** El código es único y el precio y el stock mínimo no pueden ser negativos.

```gherkin
# language: es
Característica: HU-051 registrar medicamentos e insumos con código, presentación, precio y stock mínimo

  Escenario: Registrar medicamento
    Dado que el código MED-001 no existe
    Cuando registro amoxicilina 250 mg con stock mínimo 20
    Entonces el medicamento queda en el catálogo

  Escenario: Código duplicado
    Dado que el código MED-001 ya existe
    Cuando intento registrarlo de nuevo
    Entonces el sistema responde 409
```

#### HU-052 — Registrar lotes con fecha de vencimiento

> **Como** personal de farmacia, **quiero** registrar lotes con fecha de vencimiento, **para que** controle la caducidad de los medicamentos.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 16 | `POST /api/medicamentos/{id}/lotes` | RN-04 |

**Criterio principal:** No se registra un lote ya vencido.

```gherkin
# language: es
Característica: HU-052 registrar lotes con fecha de vencimiento

  Escenario: Registrar lote
    Dado que existe MED-001
    Cuando registro el lote L-100 con 200 unidades que vence en 2027
    Entonces el stock aumenta en 200

  Escenario: Lote vencido
    Dado que existe MED-001
    Cuando registro un lote con fecha de vencimiento pasada
    Entonces el sistema responde 400 "Lote vencido"
```

#### HU-053 — Despachar los medicamentos de una fórmula

> **Como** personal de farmacia, **quiero** despachar los medicamentos de una fórmula, **para que** la mascota reciba su tratamiento.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 24 | `POST /api/despachos` | RN-02, RN-04 |

**Criterio principal:** Rechaza el despacho sin fórmula vigente o por más de lo formulado y descuenta stock del lote que vence primero.

```gherkin
# language: es
Característica: HU-053 despachar los medicamentos de una fórmula

  Escenario: Despacho válido
    Dado que la fórmula F-010 está vigente con 14 tabletas y hay stock
    Cuando despacho 14 tabletas
    Entonces se descuentan del lote que vence primero y la fórmula queda Despachada

  Escenario: Fórmula no vigente
    Dado que la fórmula F-010 está vencida
    Cuando intento despachar
    Entonces el sistema responde 422 "No se puede despachar sin fórmula vigente"

  Escenario: Cantidad mayor a la formulada
    Dado que la fórmula tiene 14 tabletas pendientes
    Cuando intento despachar 20
    Entonces el sistema responde 422

  Escenario: Stock insuficiente
    Dado que solo hay 10 tabletas en inventario
    Cuando intento despachar 14
    Entonces el sistema responde 409 "Stock insuficiente" y no modifica el inventario
```

#### HU-054 — Recibir alertas de stock mínimo

> **Como** personal de farmacia, **quiero** recibir alertas de stock mínimo, **para que** reponga a tiempo.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Alta | 8 | `GET /api/medicamentos/alertas-stock` | RN-04 |

**Criterio principal:** Genera una alerta cuando el stock es menor o igual al mínimo.

```gherkin
# language: es
Característica: HU-054 recibir alertas de stock mínimo

  Escenario: Alerta de stock
    Dado que MED-001 tiene mínimo 20 y stock 25
    Cuando despacho 6 unidades
    Entonces el medicamento aparece en las alertas de stock mínimo
```

#### HU-055 — Consultar el kardex de un medicamento

> **Como** personal de farmacia, **quiero** consultar el kardex de un medicamento, **para que** tenga trazabilidad de sus movimientos.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `GET /api/medicamentos/{id}/kardex` | RN-04 |

**Criterio principal:** Muestra fecha, tipo, cantidad, lote, responsable y saldo de cada movimiento.

```gherkin
# language: es
Característica: HU-055 consultar el kardex de un medicamento

  Escenario: Ver kardex
    Dado que MED-001 tiene una entrada y dos despachos
    Cuando consulto su kardex
    Entonces veo los 3 movimientos con el saldo después de cada uno
```

#### HU-056 — Consultar los lotes próximos a vencer

> **Como** personal de farmacia, **quiero** consultar los lotes próximos a vencer, **para que** evite pérdidas.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 8 | `GET /api/lotes/por-vencer?dias=30` | RN-04 |

**Criterio principal:** Lista los lotes que vencen en los próximos 30 días.

```gherkin
# language: es
Característica: HU-056 consultar los lotes próximos a vencer

  Escenario: Lotes por vencer
    Dado que el lote L-100 vence en 20 días
    Cuando consulto los próximos a vencer
    Entonces L-100 aparece en la lista
```

#### HU-057 — Registrar proveedores de medicamentos e insumos

> **Como** administrador, **quiero** registrar proveedores de medicamentos e insumos, **para que** gestione el abastecimiento.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 8 | `POST /api/proveedores` | — |

**Criterio principal:** El NIT es único y se registran los datos de contacto.

```gherkin
# language: es
Característica: HU-057 registrar proveedores de medicamentos e insumos

  Escenario: Registrar proveedor
    Dado que el NIT 900123456 no existe
    Cuando registro al proveedor
    Entonces queda activo y disponible para órdenes de compra
```

#### HU-058 — Generar órdenes de compra a un proveedor

> **Como** personal de farmacia, **quiero** generar órdenes de compra a un proveedor, **para que** reponga el inventario.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `POST /api/ordenes-compra` | RN-04 |

**Criterio principal:** Sugiere cantidades para los medicamentos que están en o bajo el mínimo.

```gherkin
# language: es
Característica: HU-058 generar órdenes de compra a un proveedor

  Escenario: Orden sugerida
    Dado que MED-001 está bajo el mínimo
    Cuando genero una orden de compra
    Entonces el sistema sugiere la cantidad para volver al nivel deseado
```

#### HU-059 — Consultar y confirmar las órdenes de compra que me asignan

> **Como** proveedor, **quiero** consultar y confirmar las órdenes de compra que me asignan, **para que** despache los pedidos a tiempo.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Baja | 16 | `PATCH /api/proveedores/me/ordenes/{id}/confirmar` | — |

**Criterio principal:** Solo ve sus órdenes y confirma la fecha estimada de entrega.

```gherkin
# language: es
Característica: HU-059 consultar y confirmar las órdenes de compra que me asignan

  Escenario: Confirmar orden
    Dado que tengo una orden Enviada
    Cuando la confirmo con fecha de entrega
    Entonces la orden pasa a Confirmada

  Escenario: Orden ajena
    Dado que una orden pertenece a otro proveedor
    Cuando intento consultarla
    Entonces el sistema responde 403
```

#### HU-060 — Registrar la recepción de la mercancía de una orden

> **Como** personal de farmacia, **quiero** registrar la recepción de la mercancía de una orden, **para que** se actualice el inventario.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 3 | Media | 16 | `POST /api/ordenes-compra/{id}/recepcion` | RN-04 |

**Criterio principal:** Ingresa el stock por lote y cierra la orden cuando se recibe completa.

```gherkin
# language: es
Característica: HU-060 registrar la recepción de la mercancía de una orden

  Escenario: Recepción completa
    Dado que la orden pidió 100 unidades
    Cuando registro la recepción de 100 unidades con lote y vencimiento
    Entonces el stock aumenta y la orden queda Recibida
```

---

### Épica 7 — Facturación y caja

**Sprint:** 4 (24 – 30 nov 2026) · **Microservicio:** ms-facturacion · **Historias:** HU-061 a HU-070

#### HU-061 — Generar la factura de una atención con consulta, laboratorio, medicamentos, hospitalización y peluquería

> **Como** cajero, **quiero** generar la factura de una atención con consulta, laboratorio, medicamentos, hospitalización y peluquería, **para que** cobre todos los servicios en un solo documento.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 32 | `POST /api/facturas` | — |

**Criterio principal:** Toma los ítems Pendientes de facturar de los demás microservicios y no factura dos veces el mismo ítem.

```gherkin
# language: es
Característica: HU-061 generar la factura de una atención con consulta, laboratorio, medicamentos, hospitalización y peluquería

  Escenario: Factura consolidada
    Dado que "Max" tiene consulta, hemograma, despacho y 3 días de hospitalización pendientes
    Cuando genero la factura
    Entonces la factura incluye los 4 conceptos y estos quedan como Facturados

  Escenario: Ítem ya facturado
    Dado que la consulta ya fue facturada
    Cuando intento incluirla en otra factura
    Entonces el sistema la excluye y lo informa
```

#### HU-062 — Configurar las tarifas de los servicios

> **Como** administrador, **quiero** configurar las tarifas de los servicios, **para que** las facturas usen precios actualizados.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 8 | `PUT /api/tarifas/{id}` | — |

**Criterio principal:** El precio debe ser mayor a cero y se conserva el historial de cambios.

```gherkin
# language: es
Característica: HU-062 configurar las tarifas de los servicios

  Escenario: Actualizar tarifa
    Dado que la consulta general cuesta $50.000
    Cuando la cambio a $55.000
    Entonces las nuevas facturas usan $55.000 y queda el historial
```

#### HU-063 — Aplicar impuestos y descuentos a la factura

> **Como** cajero, **quiero** aplicar impuestos y descuentos a la factura, **para que** el total sea correcto.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 16 | `PATCH /api/facturas/{id}/descuento` | — |

**Criterio principal:** Calcula el IVA según el tipo de ítem; descuentos mayores al 20 % requieren autorización del administrador.

```gherkin
# language: es
Característica: HU-063 aplicar impuestos y descuentos a la factura

  Escenario: Descuento permitido
    Dado que la factura suma $200.000
    Cuando aplico 10 % de descuento
    Entonces el total se recalcula con el descuento y el IVA

  Escenario: Descuento excesivo
    Dado que soy cajero
    Cuando aplico 30 % de descuento
    Entonces el sistema exige la autorización del administrador
```

#### HU-064 — Registrar pagos en efectivo, tarjeta o transferencia, incluso combinados

> **Como** cajero, **quiero** registrar pagos en efectivo, tarjeta o transferencia, incluso combinados, **para que** se cierre la factura.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 16 | `POST /api/facturas/{id}/pagos` | — |

**Criterio principal:** La factura pasa a Pagada cuando la suma de pagos iguala el total.

```gherkin
# language: es
Característica: HU-064 registrar pagos en efectivo, tarjeta o transferencia, incluso combinados

  Escenario: Pago mixto
    Dado que la factura es de $150.000
    Cuando registro $100.000 en efectivo y $50.000 con tarjeta
    Entonces la factura queda Pagada
```

#### HU-065 — Anular una factura indicando el motivo

> **Como** cajero, **quiero** anular una factura indicando el motivo, **para que** se corrijan errores sin perder trazabilidad.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `PATCH /api/facturas/{id}/anular` | — |

**Criterio principal:** Exige un motivo, no elimina la factura y los ítems vuelven a Pendientes de facturar.

```gherkin
# language: es
Característica: HU-065 anular una factura indicando el motivo

  Escenario: Anular factura
    Dado que la factura FV-0010 está Pagada
    Cuando la anulo con motivo
    Entonces queda Anulada y sus ítems vuelven a Pendientes de facturar
```

#### HU-066 — Abrir y cerrar la caja de mi turno

> **Como** cajero, **quiero** abrir y cerrar la caja de mi turno, **para que** cuadre el dinero recibido.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `POST /api/cajas/apertura · /cierre` | — |

**Criterio principal:** El cierre compara el valor esperado con el contado y registra la diferencia.

```gherkin
# language: es
Característica: HU-066 abrir y cerrar la caja de mi turno

  Escenario: Cierre de caja
    Dado que abrí caja con $100.000 y recibí $400.000 en efectivo
    Cuando cierro con $495.000 contados
    Entonces el sistema registra una diferencia de -$5.000
```

#### HU-067 — Consultar y descargar mis facturas

> **Como** propietario, **quiero** consultar y descargar mis facturas, **para que** lleve el control de mis gastos.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 8 | `GET /api/portal/facturas` | — |

**Criterio principal:** Solo ve sus facturas y puede descargarlas en PDF.

```gherkin
# language: es
Característica: HU-067 consultar y descargar mis facturas

  Escenario: Descargar factura
    Dado que tengo 2 facturas
    Cuando descargo una
    Entonces obtengo el PDF de la factura
```

#### HU-068 — Registrar abonos a facturas a crédito

> **Como** cajero, **quiero** registrar abonos a facturas a crédito, **para que** se controle la cartera.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Baja | 16 | `POST /api/facturas/{id}/abonos` | — |

**Criterio principal:** El saldo de la factura nunca queda negativo.

```gherkin
# language: es
Característica: HU-068 registrar abonos a facturas a crédito

  Escenario: Abono mayor al saldo
    Dado que la factura tiene saldo de $50.000
    Cuando intento abonar $60.000
    Entonces el sistema responde 400
```

#### HU-069 — Consultar los ingresos por período, servicio y medio de pago

> **Como** administrador, **quiero** consultar los ingresos por período, servicio y medio de pago, **para que** tome decisiones financieras.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `GET /api/facturas/reportes/ingresos` | — |

**Criterio principal:** Filtra por rango de fechas y totaliza por servicio y medio de pago.

```gherkin
# language: es
Característica: HU-069 consultar los ingresos por período, servicio y medio de pago

  Escenario: Reporte de ingresos
    Dado que hay facturas pagadas en noviembre
    Cuando consulto los ingresos del 1 al 30 de noviembre
    Entonces veo los totales por servicio y medio de pago
```

#### HU-070 — Enviar la factura por correo al propietario

> **Como** cajero, **quiero** enviar la factura por correo al propietario, **para que** tenga el soporte del pago.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Baja | 8 | `POST /api/facturas/{id}/enviar` | — |

**Criterio principal:** Genera un PDF con datos de la clínica, propietario, ítems, impuestos y total.

```gherkin
# language: es
Característica: HU-070 enviar la factura por correo al propietario

  Escenario: Enviar factura
    Dado que la factura está Pagada
    Cuando la envío por correo
    Entonces el propietario recibe el PDF en su correo registrado
```

---

### Épica 8 — Portal del propietario, reportes y despliegue

**Sprint:** 4 (24 – 30 nov 2026) · **Microservicio:** Todos los microservicios · **Historias:** HU-071 a HU-080

#### HU-071 — Ver un panel con mis mascotas, próximas citas y vacunas pendientes

> **Como** propietario, **quiero** ver un panel con mis mascotas, próximas citas y vacunas pendientes, **para que** tenga toda la información en un solo lugar.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `GET /api/portal/panel` | RN-01 |

**Criterio principal:** Muestra únicamente los datos del propietario del token.

```gherkin
# language: es
Característica: HU-071 ver un panel con mis mascotas, próximas citas y vacunas pendientes

  Escenario: Panel del propietario
    Dado que tengo 2 mascotas y 1 cita próxima
    Cuando ingreso al portal
    Entonces veo mis 2 mascotas, la cita y las vacunas pendientes
```

#### HU-072 — Ver un tablero con citas atendidas, ocupación por veterinario, ventas de farmacia e ingresos

> **Como** administrador, **quiero** ver un tablero con citas atendidas, ocupación por veterinario, ventas de farmacia e ingresos, **para que** tome decisiones sobre la clínica.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `GET /api/reportes/tablero` | — |

**Criterio principal:** Los indicadores se calculan para el período seleccionado.

```gherkin
# language: es
Característica: HU-072 ver un tablero con citas atendidas, ocupación por veterinario, ventas de farmacia e ingresos

  Escenario: Ver tablero
    Dado que hay actividad en la semana
    Cuando consulto el tablero de la semana
    Entonces veo los 4 indicadores actualizados
```

#### HU-073 — Consultar la ocupación de cupos por veterinario

> **Como** administrador, **quiero** consultar la ocupación de cupos por veterinario, **para que** redistribuya la agenda.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Baja | 8 | `GET /api/agenda/reportes/ocupacion` | RN-03 |

**Criterio principal:** Muestra el porcentaje de cupos usados por veterinario y por día.

```gherkin
# language: es
Característica: HU-073 consultar la ocupación de cupos por veterinario

  Escenario: Ocupación
    Dado que V-01 usó 6 de 8 cupos
    Cuando consulto la ocupación del día
    Entonces veo 75 % para V-01
```

#### HU-074 — Desplegar los 5 microservicios en Render desde GitHub

> **Como** equipo de desarrollo, **quiero** desplegar los 5 microservicios en Render desde GitHub, **para que** el sistema esté disponible en la nube.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 24 | `Render (Web Services)` | — |

**Criterio principal:** Cada push a main despliega automáticamente y /actuator/health responde UP.

```gherkin
# language: es
Característica: HU-074 desplegar los 5 microservicios en Render desde GitHub

  Escenario: Despliegue automático
    Dado que hago push a la rama main
    Cuando Render termina el despliegue
    Entonces el endpoint /actuator/health de cada microservicio responde UP
```

#### HU-075 — Configurar MongoDB en la nube con variables de entorno en Render

> **Como** equipo de desarrollo, **quiero** configurar MongoDB en la nube con variables de entorno en Render, **para que** no haya credenciales en el código.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 8 | `Render · Environment` | — |

**Criterio principal:** Las cadenas de conexión y secretos JWT solo existen como variables de entorno.

```gherkin
# language: es
Característica: HU-075 configurar MongoDB en la nube con variables de entorno en Render

  Escenario: Sin credenciales
    Dado que reviso el repositorio
    Cuando busco cadenas de conexión o secretos
    Entonces no existe ninguno escrito en el código
```

#### HU-076 — Publicar el Swagger UI de cada microservicio desplegado

> **Como** equipo de desarrollo, **quiero** publicar el Swagger UI de cada microservicio desplegado, **para que** se puedan probar las APIs en línea.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 8 | `GET {url-render}/swagger-ui.html` | — |

**Criterio principal:** Cada URL pública de Render expone su /swagger-ui.html.

```gherkin
# language: es
Característica: HU-076 publicar el Swagger UI de cada microservicio desplegado

  Escenario: Swagger en línea
    Dado que los microservicios están desplegados
    Cuando abro la URL de Swagger de cada uno
    Entonces veo y puedo probar sus endpoints
```

#### HU-077 — Crear pruebas unitarias y de integración con JUnit y Mockito para las reglas de negocio

> **Como** equipo de desarrollo, **quiero** crear pruebas unitarias y de integración con JUnit y Mockito para las reglas de negocio, **para que** se garantice la calidad.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 24 | `mvn test` | RN-01, RN-02, RN-03, RN-04 |

**Criterio principal:** Cubren las 4 reglas de negocio y la cobertura de la capa de servicio es de al menos 70 %.

```gherkin
# language: es
Característica: HU-077 crear pruebas unitarias y de integración con JUnit y Mockito para las reglas de negocio

  Escenario: Pruebas de reglas
    Dado que existen pruebas para RN-01 a RN-04
    Cuando ejecuto mvn test
    Entonces todas pasan y el reporte muestra 70 % o más de cobertura en servicios
```

#### HU-078 — Configurar GitHub Actions para compilar y probar con Maven en cada pull request

> **Como** equipo de desarrollo, **quiero** configurar GitHub Actions para compilar y probar con Maven en cada pull request, **para que** no se integren cambios con errores.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 16 | `.github/workflows/ci.yml` | — |

**Criterio principal:** Un pull request con pruebas fallidas no se puede fusionar.

```gherkin
# language: es
Característica: HU-078 configurar GitHub Actions para compilar y probar con Maven en cada pull request

  Escenario: PR con error
    Dado que un pull request tiene una prueba fallida
    Cuando se ejecuta el pipeline
    Entonces el check falla y GitHub bloquea la fusión
```

#### HU-079 — Manejar los errores de forma global con respuestas JSON estándar

> **Como** equipo de desarrollo, **quiero** manejar los errores de forma global con respuestas JSON estándar, **para que** las APIs se consuman de forma consistente.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Media | 8 | `@RestControllerAdvice` | — |

**Criterio principal:** Todo error devuelve timestamp, status, error, mensaje y ruta.

```gherkin
# language: es
Característica: HU-079 manejar los errores de forma global con respuestas JSON estándar

  Escenario: Formato de error
    Dado que envío una petición inválida
    Cuando el servicio responde con error
    Entonces la respuesta tiene timestamp, status, error, mensaje y ruta
```

#### HU-080 — Validar de extremo a extremo el flujo completo de atención en la nube

> **Como** administrador, **quiero** validar de extremo a extremo el flujo completo de atención en la nube, **para que** se confirme que el sistema está listo para la entrega.

| Sprint | Prioridad | Puntos | Endpoint / artefacto | Reglas |
|---|---|---|---|---|
| 4 | Alta | 16 | `Prueba E2E en Render` | RN-01, RN-02, RN-03, RN-04 |

**Criterio principal:** El flujo cita → consulta → laboratorio → fórmula → despacho → hospitalización → factura se completa en Render sin errores.

```gherkin
# language: es
Característica: HU-080 validar de extremo a extremo el flujo completo de atención en la nube

  Escenario: Flujo completo
    Dado que los 5 microservicios están desplegados
    Cuando ejecuto el flujo cita → consulta → laboratorio → fórmula → despacho → hospitalización → factura
    Entonces cada paso se completa y la factura final queda Pagada
```

---

## 8. Definición de Hecho (DoD)

- [ ] El código está en GitHub en la rama `main` mediante pull request revisado.
- [ ] Compila con `mvn clean package` y el pipeline de GitHub Actions está en verde.
- [ ] Todos los escenarios Gherkin de la historia tienen prueba automatizada y pasan.
- [ ] El endpoint está documentado en Swagger con ejemplos y códigos de respuesta.
- [ ] Las reglas de negocio aplicables (RN-01 a RN-04) están validadas en la capa de servicio.
- [ ] El microservicio está desplegado en Render y `/actuator/health` responde `UP`.
- [ ] El Product Owner aceptó la historia en la revisión del sprint.

## 9. Fuera de alcance

- Facturación electrónica ante la DIAN (la factura se genera como PDF interno).
- Aplicación móvil nativa (el portal del propietario es web).
- Pasarela de pagos en línea.
- Integración con equipos de laboratorio externos.
