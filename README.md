# VetCare — Sistema Integral de Gestión para Clínica Veterinaria (v1 SDD)

Sistema distribuido basado en microservicios con **Java 17**, **Spring Boot 4.1.2**, **MongoDB Atlas**, **Spring Security OAuth2 Resource Server (JWT HS256)**, **OpenAPI 3 / Swagger UI**, **JUnit 5 + Mockito** y un frontend monolítico en **Thymeleaf + Bootstrap 5 + Chart.js**.

Implementa las **80 Historias de Usuario (HU-001 a HU-080)** y las **4 Reglas de Negocio transversales (RN-01 a RN-04)** especificadas en `docs/specs/HU-VetCare-SDD.md`.

---

## 1. Arquitectura de Módulos y Puertos

| Módulo Maven | Puerto | Base de Datos MongoDB | Responsabilidad Principal | Swagger UI |
|---|---|---|---|---|
| `vetcare-common` | *(Librería)* | *(N/A)* | Seguridad JWT (`NimbusJwtEncoder`/`Decoder`), `Rol` (10 roles), `ErrorRespuesta`, `@RestControllerAdvice`, propagación de token en `RestClient`, `AuditoriaService`. | N/A |
| `ms-pacientes` | `8081` | `vetcare_pacientes` | Autenticación (`/api/auth/login`, `/api/auth/me`), gestión de usuarios (10 roles), propietarios, mascotas (con alergias RN-02 y edad calculada) y portal del propietario. | [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) |
| `ms-agenda` | `8082` | `vetcare_agenda` | Horarios y cupos diarios por veterinario (RN-03), disponibilidad de franjas, agendamiento/reprogramación/cancelación/check-in de citas, peluquería y recordatorios `@Scheduled`. | [http://localhost:8082/swagger-ui.html](http://localhost:8082/swagger-ui.html) |
| `ms-historia-clinica` | `8083` | `vetcare_historia` | Documento único `HistoriaClinica` por mascota, consultas médicas inmutables al cerrar, signos vitales, órdenes de laboratorio, fórmulas con validación de alergias y vigencia (RN-02), vacunación con cálculo automático de próxima dosis (RN-01), hospitalización (cubículos `C-01`..`C-06`) y adjuntos. | [http://localhost:8083/swagger-ui.html](http://localhost:8083/swagger-ui.html) |
| `ms-farmacia` | `8084` | `vetcare_farmacia` | Catálogo de medicamentos, lotes con fecha de vencimiento, kardex de movimientos, despacho atómico con validación de fórmula vigente (RN-02) y descuento FEFO (RN-04), alertas de stock mínimo, proveedores y órdenes de compra. | [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html) |
| `ms-facturacion` | `8085` | `vetcare_facturacion` | Catálogo de tarifas con historial, facturación consolidada (consulta + laboratorio + farmacia + hospitalización + peluquería sin doble cobro), descuentos (>20% exige `ADMINISTRADOR`), pagos mixtos/abonos, anulación con reversión de ítems, caja diaria y tablero administrativo. | [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html) |
| `vetcare-web` | `8080` | *(Sin BD)* | Aplicación web monolítica Thymeleaf + Bootstrap 5 + Chart.js que consume los 5 microservicios vía `RestClient` propagando el JWT de sesión y adaptando el menú lateral según los 10 roles. | [http://localhost:8080/login](http://localhost:8080/login) |

---

## 2. Configuración de MongoDB Atlas (Clúster Gratuito M0) y `.env`

1. Ingresa a [https://cloud.mongodb.com](https://cloud.mongodb.com) y crea un proyecto nuevo.
2. Crea un clúster gratuito **M0** (AWS / Google Cloud / Azure).
3. En **Database Access**, crea un usuario de base de datos con permisos de lectura y escritura (`readWriteAnyDatabase`).
4. En **Network Access**, agrega tu IP actual (o `0.0.0.0/0` para pruebas locales).
5. En **Database -> Connect -> Drivers**, copia tu cadena de conexión `mongodb+srv://...` (sin incluir nombre de base de datos al final, ya que cada microservicio agrega automáticamente `/vetcare_pacientes`, `/vetcare_agenda`, `/vetcare_historia`, `/vetcare_farmacia` y `/vetcare_facturacion`).
6. En la raíz del proyecto, crea el archivo `.env` a partir de `.env.example`:

```properties
MONGODB_URI=mongodb+srv://<usuario>:<password>@<cluster>.mongodb.net
JWT_SECRET=VetCareClaveSecretaSuperSeguraMinimo32Caracteres2026*
DATOS_SEMILLA=true
```

> **Nota:** El archivo `.env` está excluido en `.gitignore` para nunca subir credenciales al repositorio.

---

## 3. Compilación y Ejecución de Pruebas Unitarias

Usa siempre el **Maven Wrapper** incluido en la raíz del proyecto:

```powershell
.\mvnw.cmd clean install
```

Este comando compila los 7 módulos en orden (`vetcare-common`, `ms-pacientes`, `ms-agenda`, `ms-historia-clinica`, `ms-farmacia`, `ms-facturacion`, `vetcare-web`) y ejecuta las pruebas unitarias JUnit 5 + Mockito (HU-077) que verifican:
- **RN-01**: Cálculo automático de próxima dosis según esquema de vacunación por especie y rechazo de vacunas fuera de esquema.
- **RN-02**: Detección de alergias de la mascota al formular medicamentos y validación de vigencia de fórmula médica en el despacho.
- **RN-03**: Control de cupos diarios por veterinario, validación de horario, no solapamiento de franjas y liberación de cupo al cancelar.
- **RN-04**: Descuento FEFO (primero el lote más próximo a vencer), despacho atómico cuando el stock es insuficiente y alerta de stock mínimo.
- **Facturación**: Consolidación sin doble cobro, restricción de descuentos > 20 % a `ADMINISTRADOR` y reversión de ítems al anular.

---

## 4. Ejecución desde Spring Tools for Eclipse 5.4.0

1. Abre **Spring Tools for Eclipse** y selecciona `File -> Import -> Maven -> Existing Maven Projects`, apuntando a la carpeta raíz `vetcare`.
2. Abre la vista **Boot Dashboard** (`Window -> Show View -> Other -> Spring -> Boot Dashboard`).
3. Inicia las 6 aplicaciones en este orden recomendado:
   1. `ms-pacientes` (puerto `8081`)
   2. `ms-agenda` (puerto `8082`)
   3. `ms-historia-clinica` (puerto `8083`)
   4. `ms-farmacia` (puerto `8084`)
   5. `ms-facturacion` (puerto `8085`)
   6. `vetcare-web` (puerto `8080`)
4. Verifica el estado de salud (`{"status":"UP"}`) en:
   - `http://localhost:8081/actuator/health`
   - `http://localhost:8082/actuator/health`
   - `http://localhost:8083/actuator/health`
   - `http://localhost:8084/actuator/health`
   - `http://localhost:8085/actuator/health`
   - `http://localhost:8080/actuator/health`

---

## 5. Usuarios de Prueba (Datos Semilla Automáticos — 10 Roles)

Con `DATOS_SEMILLA=true`, al iniciar los microservicios en bases vacías se cargan automáticamente los 10 usuarios de prueba (y en `http://localhost:8080/login` aparece el panel de **Acceso Rápido Demo** de 1 clic):

| Rol (`Rol` enum) | Correo Electrónico | Contraseña | ID Usuario | Vínculo Semilla | Ruta Inicial en `vetcare-web` |
|---|---|---|---|---|---|
| `ADMINISTRADOR` | `admin@vetcare.com` | `Vetcare123*` | `U-ADMIN` | Acceso total | `/admin/tablero` |
| `RECEPCIONISTA` | `recepcion@vetcare.com` | `Vetcare123*` | `U-RECEP` | Recepción y sala | `/recepcion/agenda` |
| `VETERINARIO` | `vet@vetcare.com` | `Vetcare123*` | `V-01` | Dr. Alejandro Vargas | `/veterinario/mi-agenda` |
| `AUXILIAR` | `auxiliar@vetcare.com` | `Vetcare123*` | `U-AUX` | Enfermería y triage | `/auxiliar/hospitalizados` |
| `LABORATORIO` | `lab@vetcare.com` | `Vetcare123*` | `U-LAB` | Laboratorio clínico | `/laboratorio/ordenes` |
| `FARMACIA` | `farmacia@vetcare.com` | `Vetcare123*` | `U-FARM` | Regente de farmacia | `/farmacia/inventario` |
| `PELUQUERIA` | `peluqueria@vetcare.com` | `Vetcare123*` | `U-PELU` | Estilista canino/felino | `/peluqueria/agenda` |
| `CAJERO` | `caja@vetcare.com` | `Vetcare123*` | `U-CAJA` | Caja y facturación | `/caja/facturar` |
| `PROPIETARIO` | `propietario@vetcare.com` | `Vetcare123*` | `U-PROP` | `P-001` (María Gómez: Max y Luna) | `/portal/mi-panel` |
| `PROVEEDOR` | `proveedor@vetcare.com` | `Vetcare123*` | `U-PROV` | `PROV-001` (Distribuidora VetAndina) | `/proveedor/mis-ordenes` |

---

## 6. Guía Paso a Paso de Prueba End-to-End (Flujo Completo de 12 Pasos)

1. **Login como Recepcionista (`recepcion@vetcare.com`)**:
   - Ingresa en `http://localhost:8080/login` usando el botón rápido **Recepcionista**.
   - Revisa en `/recepcion/mascotas` que **Max (`MASC-001`)** tiene registrada la alergia a **Penicilina** (RN-02) y en `/recepcion/agenda` verifica que la cita `CITA-001` está en estado `EN_ESPERA` y `CITA-002` en `CONFIRMADA` (haz clic en **Check-in Sala** si deseas pasar otra mascota a espera).
2. **Triage de Signos Vitales como Auxiliar (`auxiliar@vetcare.com`)**:
   - Entra a `/auxiliar/signos-vitales`, registra peso (`28.5 kg`), temperatura (`38.5 °C`), frecuencia cardíaca (`92 lpm`) y respiratoria (`24 rpm`) para la cita en espera.
3. **Atención Clínica, Vacunación (RN-01) y Fórmula (RN-02) como Veterinario (`vet@vetcare.com`)**:
   - En `/veterinario/mi-agenda`, haz clic en **Atender Paciente** sobre la cita de **Max**.
   - Verifica el **banner rojo de alergia a Penicilina**.
   - En la pestaña **3. Fórmula Médica (RN-02)**: intenta formular `MED-001 (Amoxicilina / Penicilina)` sin marcar la casilla de confirmación médica y observa el bloqueo `422 ALERGIA_DETECTADA`; luego marca la confirmación o selecciona `MED-002 (Cefalexina)` y emite la fórmula con vigencia de 30 días.
   - En la pestaña **4. Vacunación (RN-01)**: aplica una dosis de `Séxtuple Canina` y comprueba cómo se calcula automáticamente la fecha de la próxima dosis a `+21 días`.
   - En la pestaña **2. Laboratorio**: solicita un examen urgente o normal.
   - En la pestaña **1. Consulta y Cierre**: registra el diagnóstico y haz clic en **Cerrar Consulta (Inmutable)**.
4. **Resultados de Laboratorio (`lab@vetcare.com`)**:
   - En `/laboratorio/ordenes`, observa que las órdenes `URGENTE` aparecen primero. Registra el resultado de `LAB-001` y completa la orden.
5. **Despacho FEFO en Farmacia (`farmacia@vetcare.com`)**:
   - En `/farmacia/despachar`, selecciona la fórmula vigente (`FORM-001`) y haz clic en **Despachar Pendientes**.
   - Entra a `/farmacia/kardex/MED-002` y verifica que el sistema descontó primero del lote más próximo a vencer (`LOTE-201`, regla **RN-04 FEFO**) y registró el movimiento de salida en el kardex.
6. **Portal del Proveedor (`proveedor@vetcare.com`) y Recepción de Orden (`farmacia@vetcare.com`)**:
   - Como **Proveedor** en `/proveedor/mis-ordenes`, confirma la fecha de entrega estimada de la orden `OC-0001`.
   - De vuelta como **Regente de Farmacia** en `/farmacia/proveedores`, recibe la mercancía ingresando el nuevo lote y verifica el incremento de stock.
7. **Peluquería y Spa (`peluqueria@vetcare.com`)**:
   - En `/peluqueria/agenda`, finaliza la cita `CITA-PELU-001` registrando las observaciones del baño medicado; el servicio queda listo para facturar.
8. **Apertura de Caja y Facturación Consolidada (`caja@vetcare.com`)**:
   - En `/caja/apertura-cierre`, abre el turno de caja con monto inicial.
   - En `/caja/facturar`, selecciona a **Max (`MASC-001`)**: verás consolidados automáticamente la consulta cerrada, el examen de laboratorio, el despacho de farmacia y el servicio de peluquería.
   - Genera la factura consolidada, intenta aplicar un descuento de `25%` (verás que exige rol `ADMINISTRADOR`), aplica un descuento de `10%`, registra el pago y usa el botón **Imprimir / PDF**.
9. **Portal del Propietario (`propietario@vetcare.com`)**:
   - En `/portal/mi-panel`, consulta tus mascotas (**Max** y **Luna**), abre el **Carné de Vacunas** imprimible (`/portal/mascota/MASC-001/carne`), revisa **Fórmulas y Exámenes** (`/portal/mascota/MASC-001/documentos`), solicita una nueva cita en `/portal/solicitar-cita` y consulta tus facturas en `/portal/mis-facturas`.
10. **Tablero Administrativo con Chart.js (`admin@vetcare.com`)**:
    - En `/admin/tablero`, visualiza los KPIs consolidados, las 2 gráficas interactivas de **Chart.js** y la tabla de porcentaje de ocupación de cupos por veterinario (`HU-073`).

