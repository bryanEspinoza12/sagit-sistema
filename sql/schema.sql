-- =====================================================================
--  SA-GIT - Sistema Autónomo para la Gestión Inteligente de Incidentes TI
--  Base de datos SQL Server. Ejecutar completo en SSMS (F5).
--  Los usuarios iniciales los crea la aplicación al primer arranque.
-- =====================================================================
IF DB_ID('sagit_db') IS NULL
    CREATE DATABASE sagit_db;
GO
USE sagit_db;
GO

-- La tabla del Lab S09/S13 tenía otra estructura: se renombra para conservar sus datos
IF OBJECT_ID('dbo.incidentes', 'U') IS NOT NULL AND COL_LENGTH('dbo.incidentes', 'codigo') IS NULL
    EXEC sp_rename 'dbo.incidentes', 'incidentes_lab_anterior';
GO
IF OBJECT_ID('dbo.usuarios', 'U') IS NOT NULL AND COL_LENGTH('dbo.usuarios', 'hash_clave') IS NULL
    EXEC sp_rename 'dbo.usuarios', 'usuarios_lab_anterior';
GO
IF OBJECT_ID('dbo.auditoria', 'U') IS NOT NULL AND COL_LENGTH('dbo.auditoria', 'codigo_incidente') IS NULL
    EXEC sp_rename 'dbo.auditoria', 'auditoria_lab_anterior';
GO

IF OBJECT_ID('dbo.seq_incidentes', 'SO') IS NULL
    CREATE SEQUENCE dbo.seq_incidentes AS BIGINT START WITH 1 INCREMENT BY 1;
GO

IF OBJECT_ID('dbo.usuarios', 'U') IS NULL
CREATE TABLE dbo.usuarios (
    usuario            VARCHAR(30)   NOT NULL PRIMARY KEY,
    nombre             NVARCHAR(100) NOT NULL,
    rol                VARCHAR(20)   NOT NULL
        CONSTRAINT CK_usuarios_rol CHECK (rol IN ('ADMINISTRADOR_TI','SOPORTE_TI','USUARIO_FINAL','MONITOREO')),
    hash_clave         VARCHAR(200)  NOT NULL,   -- PBKDF2, nunca la clave en texto plano (RNF01)
    activo             BIT           NOT NULL DEFAULT 1,
    intentos_fallidos  INT           NOT NULL DEFAULT 0
);
GO

IF OBJECT_ID('dbo.incidentes', 'U') IS NULL
CREATE TABLE dbo.incidentes (
    id                    VARCHAR(36)    NOT NULL PRIMARY KEY,
    codigo                VARCHAR(12)    NOT NULL UNIQUE,
    tipo                  VARCHAR(15)    NOT NULL,
    fuente                NVARCHAR(50)   NOT NULL,
    servicio_afectado     NVARCHAR(100)  NOT NULL,
    descripcion           NVARCHAR(4000) NOT NULL,
    problemas             VARCHAR(400)   NULL,
    det_impacto           VARCHAR(20)    NULL,
    det_desde             NVARCHAR(100)  NULL,
    det_pasos             NVARCHAR(2000) NULL,
    det_justificacion     NVARCHAR(2000) NULL,
    det_servicio_critico  BIT            NULL,
    det_usuarios          INT            NULL,
    registrado_por        VARCHAR(100)   NOT NULL,
    fecha_registro        DATETIME2(3)   NOT NULL,
    estado                VARCHAR(25)    NOT NULL,
    severidad             VARCHAR(10)    NULL,
    categoria             NVARCHAR(50)   NULL,
    diag_causa            NVARCHAR(500)  NULL,
    diag_confianza        FLOAT          NULL,
    diag_articulos        NVARCHAR(1000) NULL,
    diag_fecha            DATETIME2(3)   NULL,
    acc_descripcion       NVARCHAR(500)  NULL,
    acc_comando           NVARCHAR(500)  NULL,
    acc_riesgo            VARCHAR(10)    NULL,
    acc_requiere          BIT            NULL,
    dec_aprobada          BIT            NULL,
    dec_por               VARCHAR(100)   NULL,
    dec_motivo            NVARCHAR(500)  NULL,
    dec_fecha             DATETIME2(3)   NULL,
    resultado_ejecucion   NVARCHAR(500)  NULL,
    nivel_escalamiento    INT            NOT NULL DEFAULT 0,
    motivo_escalamiento   NVARCHAR(500)  NULL,
    solucion_aplicada     NVARCHAR(1000) NULL,
    fecha_resolucion      DATETIME2(3)   NULL,
    fecha_actualizacion   DATETIME2(3)   NOT NULL
);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_incidentes_duplicados')
    CREATE INDEX IX_incidentes_duplicados ON dbo.incidentes (servicio_afectado, fuente, fecha_registro);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_incidentes_registrador')
    CREATE INDEX IX_incidentes_registrador ON dbo.incidentes (registrado_por, fecha_registro);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_incidentes_estado')
    CREATE INDEX IX_incidentes_estado ON dbo.incidentes (estado);
GO

IF OBJECT_ID('dbo.auditoria', 'U') IS NULL
CREATE TABLE dbo.auditoria (
    id                BIGINT IDENTITY(1,1) PRIMARY KEY,
    fecha             DATETIME2(3)   NOT NULL,
    usuario           VARCHAR(100)   NOT NULL,
    accion            VARCHAR(40)    NOT NULL,
    codigo_incidente  VARCHAR(12)    NULL,
    detalle           NVARCHAR(1000) NULL
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_auditoria_incidente')
    CREATE INDEX IX_auditoria_incidente ON dbo.auditoria (codigo_incidente);
GO

-- ------------------------------------------------- consultas útiles
-- SELECT codigo, tipo, servicio_afectado, estado, severidad, registrado_por, fecha_registro FROM dbo.incidentes ORDER BY fecha_registro DESC;
-- SELECT * FROM dbo.auditoria ORDER BY id DESC;
-- SELECT usuario, nombre, rol, activo, intentos_fallidos FROM dbo.usuarios;
