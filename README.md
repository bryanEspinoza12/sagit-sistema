# SA-GIT · Sistema Autónomo para la Gestión Inteligente de Incidentes TI

Sistema completo en **Java 17 + Maven** para **Apache NetBeans**, construido con **arquitectura hexagonal
(puertos y adaptadores)** y orientado a eventos. Implementa los requisitos RF01–RF08 y RNF01–RNF08 del
informe de la Unidad II y del Laboratorio S13.

![Arquitectura](docs/arquitectura.png)

## 1. Cómo ejecutarlo en Apache NetBeans

1. **Requisitos:** JDK 17 o superior y Apache NetBeans 17 o superior.
2. **Abrir:** `File > Open Project…` y elegir la carpeta `sagit-sistema`. La primera vez NetBeans descarga
   las dependencias; espere a que termine.
3. **Ejecutar:** **F6** (Run Project). Se abre la pantalla de inicio de sesión y se inicia la API HTTPS.
4. **Iniciar sesión** con una de estas cuentas:

| Usuario | Contraseña | Rol | Qué puede hacer |
|---|---|---|---|
| `admin` | `Admin123*` | Administrador de TI | Todo: aprobar/rechazar, reportes, usuarios |
| `soporte` | `Soporte123*` | Soporte TI | Ver todos los incidentes, resolver escalados, reportes |
| `usuario` | `Usuario123*` | Usuario final | Reportar problemas, ver sus tickets, chatbot |
| `monitoreo` | `Monitoreo123*` | Sistema de monitoreo | Solo API: enviar alertas |

Al iniciar se crean **5 incidentes de demostración** que recorren todo el flujo: 2 se resuelven solos y
3 quedan esperando la aprobación del administrador.

5. **Pruebas:** clic derecho en el proyecto > **Test** (40 pruebas JUnit 5).
6. **Medición de requisitos no funcionales:** con la aplicación corriendo, clic derecho en
   `herramienta/MedicionRendimiento.java` > **Run File**.

> Si aparece `Address already in use`, ya hay otra ejecución abierta: deténgala con el cuadrado rojo de
> la ventana *Output* o cambie `servidor.puerto` en `application.properties`.

## 2. Guardar los datos en SQL Server

Por defecto los datos están **en memoria** (se pierden al cerrar). Para guardarlos en SQL Server:

1. En SSMS abra y ejecute `sql/schema.sql` (crea `sagit_db` con las tablas `usuarios`, `incidentes`,
   `auditoria` y la secuencia de códigos). Si ya existía la tabla `incidentes` de los laboratorios
   anteriores, se renombra a `incidentes_lab_anterior`.
   Luego ejecute **`sql/procedimientos_almacenados.sql`**: crea los 13 procedimientos almacenados
   (`sp_incidente_*`, `sp_usuario_*`, `sp_auditoria_*`) y la vista `vw_incidentes`. El código Java **no
   contiene sentencias SQL**: solo los invoca con `CallableStatement` (`{call dbo.sp_...}`).
2. En `src/main/resources/application.properties` cambie:
   ```properties
   repositorio.tipo=sqlserver
   bd.usuario=sa
   bd.clave=SU_CLAVE
   ```
   Con instancia con nombre agregue `;instanceName=SQLEXPRESS` a `bd.url`.
3. Ejecute con F6. Las cuentas iniciales se crean solas. Consulte los datos en SSMS:
   ```sql
   SELECT codigo, tipo, servicio_afectado, estado, severidad, registrado_por FROM dbo.incidentes;
   SELECT * FROM dbo.auditoria ORDER BY id DESC;
   ```

## 3. Arquitectura hexagonal organizada por módulos

Cada módulo tiene sus propias capas hexagonales (dominio → puertos → aplicación → adaptadores).
Lo compartido (conexión Singleton, fábricas, eventos, configuración) está en `comun`.

```
com.sagit
├── modulo/
│   ├── incidentes/
│   │   ├── dominio/                 Incidente, IncidenteFactory, Severidad, Diagnostico, AccionCorrectiva,
│   │   │                            MotorClasificacion, PoliticaAprobacion…
│   │   ├── puerto/entrada/          RegistrarIncidenteUseCase, AprobacionUseCase, AtencionIncidenteUseCase,
│   │   │                            ConsultaIncidentesUseCase, ChatbotUseCase
│   │   ├── puerto/salida/           IncidenteRepository
│   │   ├── aplicacion/              RegistroIncidentesService, AprobacionService, AtencionIncidenteService…
│   │   ├── adaptador/entrada/gui/   PanelReportar, PanelIncidentes, PanelAprobaciones, PanelChatbot…
│   │   └── adaptador/salida/        jdbc/IncidenteRepositoryJdbc (SP), memoria/IncidenteRepositoryMemoria
│   ├── usuarios/                    dominio (Usuario, Rol, Actor), puertos, AutenticacionService,
│   │                                GestionUsuariosService, LoginFrame, PanelUsuarios, UsuarioRepositoryJdbc,
│   │                                CifradorPbkdf2
│   ├── auditoria/                   EventoAuditoria, AuditoriaRepository, Auditor, AuditoriaRepositoryJdbc
│   ├── ia/                          ArticuloConocimiento, BaseConocimiento, PlataformaEjecucion,
│   │                                AgenteClasificacion, AgenteDiagnostico, AgenteEjecucionVerificacion,
│   │                                BaseConocimientoLocal (RAG), infraestructura simulada
│   ├── reportes/                    CalculadoraMetricas, PanelReportes, PanelInicio
│   └── notificaciones/              Notificacion, ServicioNotificaciones, NotificacionesEnMemoria
└── comun/
    ├── conexion/                    ConexionBD (Singleton) y Procedimientos (catálogo de SP)
    ├── fabrica/                     FabricaRepositorios (Abstract Factory), FabricaBusEventos, FabricaAgentes
    ├── dominio/ puerto/ aplicacion/ EventoDominio, excepciones base, PublicadorEventos, ManejadorEventos
    ├── adaptador/                   bus de eventos, ventana principal Swing, API REST HTTPS + JWT
    ├── configuracion/               Contenedor (inyección de dependencias), AplicacionSagit (main)
    └── herramienta/                 MedicionRendimiento
```

**Regla de dependencias:** todas las flechas apuntan hacia el dominio. La prueba
`ArquitecturaHexagonalTest` revisa las capas de cada módulo y falla si, por ejemplo, el dominio importa
`java.sql` o `javax.swing`, o si la interfaz gráfica accede a un repositorio.

**Cambiar un adaptador no toca el núcleo:** la base de datos se cambia con `repositorio.tipo`; la base
de conocimiento local se puede reemplazar por Qdrant/Ollama implementando `BaseConocimiento`; y el bus
en memoria se puede reemplazar por Kafka implementando `PublicadorEventos`.

### Patrones de diseño aplicados

| Patrón | Clase | Para qué |
|---|---|---|
| **Singleton** | `comun/conexion/ConexionBD` | Única instancia que gestiona la conexión Java ↔ SQL Server (thread-safe) |
| **Abstract Factory** | `comun/fabrica/FabricaRepositorios` | Crea la familia de repositorios (memoria o SQL Server) según `repositorio.tipo` |
| **Factory Method** | `FabricaBusEventos`, `FabricaAgentes`, `modulo/incidentes/dominio/IncidenteFactory` | Crea el bus de eventos, los agentes de IA y los incidentes con su estado inicial |
| **Stored Procedures + JDBC** | `modulo/*/adaptador/salida/jdbc/*RepositoryJdbc`, `comun/conexion/Procedimientos` | Acceso a datos solo por procedimientos almacenados |
| **Puertos y adaptadores** | `modulo/*/puerto`, `modulo/*/adaptador` | Arquitectura hexagonal |
| **Observer / Publish-Subscribe** | `PublicadorEventos`, `ManejadorEventos` | Agentes orientados a eventos |
| **State** | `Incidente` + `EstadoIncidente` | Máquina de estados del incidente |

## 4. Flujo de atención de un incidente

```
REGISTRADO → CLASIFICADO → DIAGNOSTICADO ─┬─ (sin aprobación) → EN_EJECUCION → EN_VERIFICACION ─┬→ RESUELTO
                                          │                                                       └→ ESCALADO
                                          └─ PENDIENTE_APROBACION ─┬─ Aprobar → EN_EJECUCION …
                                                                   └─ Rechazar → RECHAZADO → ESCALADO (nivel 2)
ESCALADO → RESUELTO (resolución manual del personal de TI)
```

## 5. Trazabilidad de requisitos

| Requisito | Implementación |
|---|---|
| **RF01** Detectar y registrar | Formulario **problema común** (casillas), formulario **problema complejo** (con justificación obligatoria), alertas por API, chatbot · `RegistroIncidentesService` |
| **RF02** Clasificar severidad | `MotorClasificacion` + `AgenteClasificacion` (Baja, Media, Alta, Crítica) |
| **RF03** Diagnosticar (RAG) | `BaseConocimientoLocal` (15 artículos, similitud TF-IDF) + `AgenteDiagnostico` con nivel de confianza |
| **RF04** Recomendar solución | `AccionCorrectiva` con comando y riesgo; indica si requiere aprobación |
| **RF05** Aprobar / rechazar / ejecutar | Pestaña *Aprobaciones* y `POST /api/incidentes/{codigo}/aprobacion` · el rechazo exige motivo y escala al nivel 2 |
| **RF06** Verificar, cerrar o escalar | `AgenteEjecucionVerificacion` consulta métricas; resolución manual de escalados |
| **RF07** Historial, métricas y reportes | Pestaña *Reportes y métricas*: MTTR, gráficos, auditoría, exportación CSV |
| **RF08** Chatbot | Consulta tickets por código, "mis tickets", reportar, sugerencias de la base de conocimiento (< 3 s) |
| **RNF01** Seguridad | Inicio de sesión con roles, contraseñas PBKDF2, bloqueo tras 5 intentos, API solo por HTTPS con JWT |
| **RNF02** Rendimiento | Pool de 20 hilos, agentes asíncronos, índices en SQL Server; medido < 2 s |
| **RNF03** Disponibilidad | `GET /api/salud`, reintentos y respuesta 503 ante caídas |
| **RNF04** Extensibilidad | Puertos y adaptadores intercambiables |
| **RNF05** Trazabilidad | Auditoría de cada acción (usuario, fecha, detalle) |
| **RNF06** Confiabilidad | `PoliticaAprobacion`: severidad Alta/Crítica o riesgo Alto exigen aprobación humana |
| **RNF07** Mantenibilidad | 40 pruebas automáticas: arquitectura, Singleton, Factory y ausencia de SQL en Java |
| **RNF08** Interoperabilidad | API REST JSON para Prometheus y otras plataformas |

## 6. API REST (https://localhost:8443/api)

El certificado es autofirmado: en Postman desactive *SSL certificate verification*; en cURL use `-k`.

| Método y ruta | Rol | Descripción |
|---|---|---|
| `POST /auth/login` `{"usuario","clave"}` | — | Devuelve el token JWT |
| `POST /incidentes` `{"fuente","servicioAfectado","descripcion"}` | Monitoreo / TI | Registra una alerta (201, 400, 401, 403, 409) |
| `GET /incidentes?estado=&severidad=&texto=` | Todos | Lista (el usuario final solo ve los suyos) |
| `GET /incidentes/{codigo}` | Todos | Detalle con historial |
| `POST /incidentes/{codigo}/aprobacion` `{"aprobar":true,"comentario"}` | Administrador | Aprueba o rechaza |
| `POST /chatbot` `{"mensaje"}` | Todos | Respuesta del chatbot |
| `GET /metricas` | Personal TI | MTTR y totales |
| `GET /salud` | — | Estado del servicio |

```bash
TOKEN=$(curl -sk -X POST https://localhost:8443/api/auth/login -d '{"usuario":"monitoreo","clave":"Monitoreo123*"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -k -X POST https://localhost:8443/api/incidentes -H "Authorization: Bearer $TOKEN" \
     -d '{"fuente":"Prometheus","servicioAfectado":"Database-Cluster-01","descripcion":"High Memory Usage Alert (> 95%)"}'
```

## 7. Configuración (`application.properties`)

| Clave | Valor por defecto | Para qué sirve |
|---|---|---|
| `repositorio.tipo` | `memoria` | `memoria` o `sqlserver` |
| `datos.demo` | `true` | Crea incidentes de ejemplo si la base está vacía |
| `diagnostico.umbral` | `0.35` | Confianza mínima para proponer una acción |
| `simulacion.exito` / `simulacion.recuperacion` | `0.9` / `0.85` | Probabilidad de que la ejecución funcione y de que las métricas se normalicen |
| `regla.duplicados.minutos` | `5` | Ventana para rechazar alertas repetidas |
| `jwt.secreto`, `ssl.clave` | valores de ejemplo | Cámbielos en un entorno real |

> La plataforma de ejecución y Prometheus están **simulados** (`adaptador/salida/infraestructura`), así que
> algunos incidentes aprobados pueden terminar escalados: así se demuestra el escalamiento (RF06).

## 8. Capturas

| | |
|---|---|
| ![Login](docs/capturas/01-login.png) | ![Inicio](docs/capturas/02-inicio-admin.png) |
| ![Problema común](docs/capturas/03-problema-comun.png) | ![Problema complejo](docs/capturas/04-problema-complejo.png) |
| ![Aprobaciones](docs/capturas/05-aprobaciones.png) | ![Reportes](docs/capturas/06-reportes.png) |
| ![Chatbot](docs/capturas/07-chatbot.png) | ![Detalle](docs/capturas/08-detalle-incidente.png) |
