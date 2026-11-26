-- =====================================================================
--  SA-GIT - Procedimientos almacenados (Stored Procedures)
--  Ejecutar en SSMS DESPUÉS de schema.sql (F5).
--  Java solo invoca estos procedimientos con CallableStatement {call ...};
--  ninguna clase Java contiene sentencias SELECT, INSERT o UPDATE.
-- =====================================================================
USE sagit_db;
GO

-- ===================================================== INCIDENTES

-- Inserta o actualiza el incidente completo (MERGE por id)
CREATE OR ALTER PROCEDURE dbo.sp_incidente_guardar
    @id VARCHAR(36), @codigo VARCHAR(12), @tipo VARCHAR(15), @fuente NVARCHAR(50),
    @servicio_afectado NVARCHAR(100), @descripcion NVARCHAR(4000), @problemas VARCHAR(400),
    @det_impacto VARCHAR(20), @det_desde NVARCHAR(100), @det_pasos NVARCHAR(2000),
    @det_justificacion NVARCHAR(2000), @det_servicio_critico BIT, @det_usuarios INT,
    @registrado_por VARCHAR(100), @fecha_registro DATETIME2(3), @estado VARCHAR(25),
    @severidad VARCHAR(10), @categoria NVARCHAR(50),
    @diag_causa NVARCHAR(500), @diag_confianza FLOAT, @diag_articulos NVARCHAR(1000), @diag_fecha DATETIME2(3),
    @acc_descripcion NVARCHAR(500), @acc_comando NVARCHAR(500), @acc_riesgo VARCHAR(10), @acc_requiere BIT,
    @dec_aprobada BIT, @dec_por VARCHAR(100), @dec_motivo NVARCHAR(500), @dec_fecha DATETIME2(3),
    @resultado_ejecucion NVARCHAR(500), @nivel_escalamiento INT, @motivo_escalamiento NVARCHAR(500),
    @solucion_aplicada NVARCHAR(1000), @fecha_resolucion DATETIME2(3), @fecha_actualizacion DATETIME2(3)
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    BEGIN TRANSACTION;
    MERGE dbo.incidentes WITH (HOLDLOCK) AS t
    USING (SELECT @id AS id) AS s ON t.id = s.id
    WHEN MATCHED THEN UPDATE SET
        estado = @estado, severidad = @severidad, categoria = @categoria,
        diag_causa = @diag_causa, diag_confianza = @diag_confianza, diag_articulos = @diag_articulos,
        diag_fecha = @diag_fecha, acc_descripcion = @acc_descripcion, acc_comando = @acc_comando,
        acc_riesgo = @acc_riesgo, acc_requiere = @acc_requiere, dec_aprobada = @dec_aprobada,
        dec_por = @dec_por, dec_motivo = @dec_motivo, dec_fecha = @dec_fecha,
        resultado_ejecucion = @resultado_ejecucion, nivel_escalamiento = @nivel_escalamiento,
        motivo_escalamiento = @motivo_escalamiento, solucion_aplicada = @solucion_aplicada,
        fecha_resolucion = @fecha_resolucion, fecha_actualizacion = @fecha_actualizacion,
        servicio_afectado = @servicio_afectado
    WHEN NOT MATCHED THEN INSERT (
        id, codigo, tipo, fuente, servicio_afectado, descripcion, problemas,
        det_impacto, det_desde, det_pasos, det_justificacion, det_servicio_critico, det_usuarios,
        registrado_por, fecha_registro, estado, severidad, categoria, diag_causa, diag_confianza,
        diag_articulos, diag_fecha, acc_descripcion, acc_comando, acc_riesgo, acc_requiere, dec_aprobada,
        dec_por, dec_motivo, dec_fecha, resultado_ejecucion, nivel_escalamiento, motivo_escalamiento,
        solucion_aplicada, fecha_resolucion, fecha_actualizacion)
    VALUES (
        @id, @codigo, @tipo, @fuente, @servicio_afectado, @descripcion, @problemas,
        @det_impacto, @det_desde, @det_pasos, @det_justificacion, @det_servicio_critico, @det_usuarios,
        @registrado_por, @fecha_registro, @estado, @severidad, @categoria, @diag_causa, @diag_confianza,
        @diag_articulos, @diag_fecha, @acc_descripcion, @acc_comando, @acc_riesgo, @acc_requiere, @dec_aprobada,
        @dec_por, @dec_motivo, @dec_fecha, @resultado_ejecucion, @nivel_escalamiento, @motivo_escalamiento,
        @solucion_aplicada, @fecha_resolucion, @fecha_actualizacion);
    COMMIT TRANSACTION;
END;
GO

-- Vista con las columnas que lee el adaptador (evita repetir la lista en cada procedimiento)
CREATE OR ALTER VIEW dbo.vw_incidentes AS
SELECT id, codigo, tipo, fuente, servicio_afectado, descripcion, problemas,
       det_impacto, det_desde, det_pasos, det_justificacion, det_servicio_critico, det_usuarios,
       registrado_por, fecha_registro, estado, severidad, categoria, diag_causa, diag_confianza,
       diag_articulos, diag_fecha, acc_descripcion, acc_comando, acc_riesgo, acc_requiere, dec_aprobada,
       dec_por, dec_motivo, dec_fecha, resultado_ejecucion, nivel_escalamiento, motivo_escalamiento,
       solucion_aplicada, fecha_resolucion, fecha_actualizacion
FROM dbo.incidentes;
GO

CREATE OR ALTER PROCEDURE dbo.sp_incidente_buscar_id @id VARCHAR(36)
AS BEGIN SET NOCOUNT ON; SELECT * FROM dbo.vw_incidentes WHERE id = @id; END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_incidente_buscar_codigo @codigo VARCHAR(12)
AS BEGIN SET NOCOUNT ON; SELECT * FROM dbo.vw_incidentes WHERE codigo = @codigo; END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_incidente_listar
AS BEGIN SET NOCOUNT ON; SELECT * FROM dbo.vw_incidentes ORDER BY fecha_registro DESC; END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_incidente_listar_por_registrador @registrado_por VARCHAR(100)
AS BEGIN SET NOCOUNT ON;
    SELECT * FROM dbo.vw_incidentes WHERE registrado_por = @registrado_por ORDER BY fecha_registro DESC;
END;
GO

-- Devuelve el siguiente número de la secuencia en un parámetro OUTPUT
CREATE OR ALTER PROCEDURE dbo.sp_incidente_siguiente_codigo @siguiente BIGINT OUTPUT
AS BEGIN SET NOCOUNT ON; SET @siguiente = NEXT VALUE FOR dbo.seq_incidentes; END;
GO

-- Regla de duplicados (RF01): ¿hay una alerta igual dentro de la ventana de tiempo?
CREATE OR ALTER PROCEDURE dbo.sp_incidente_existe_reciente
    @servicio_afectado NVARCHAR(100), @fuente NVARCHAR(50), @desde DATETIME2(3), @existe BIT OUTPUT
AS BEGIN
    SET NOCOUNT ON;
    SET @existe = CASE WHEN EXISTS (SELECT 1 FROM dbo.incidentes
        WHERE servicio_afectado = @servicio_afectado AND fuente = @fuente AND fecha_registro >= @desde)
        THEN 1 ELSE 0 END;
END;
GO

-- ===================================================== USUARIOS

CREATE OR ALTER PROCEDURE dbo.sp_usuario_buscar @usuario VARCHAR(30)
AS BEGIN SET NOCOUNT ON;
    SELECT usuario, nombre, rol, hash_clave, activo, intentos_fallidos FROM dbo.usuarios WHERE usuario = @usuario;
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_usuario_guardar
    @usuario VARCHAR(30), @nombre NVARCHAR(100), @rol VARCHAR(20), @hash_clave VARCHAR(200),
    @activo BIT, @intentos_fallidos INT
AS BEGIN
    SET NOCOUNT ON;
    MERGE dbo.usuarios WITH (HOLDLOCK) AS t
    USING (SELECT @usuario AS usuario) AS s ON t.usuario = s.usuario
    WHEN MATCHED THEN UPDATE SET nombre = @nombre, rol = @rol, hash_clave = @hash_clave,
        activo = @activo, intentos_fallidos = @intentos_fallidos
    WHEN NOT MATCHED THEN INSERT (usuario, nombre, rol, hash_clave, activo, intentos_fallidos)
        VALUES (@usuario, @nombre, @rol, @hash_clave, @activo, @intentos_fallidos);
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_usuario_listar
AS BEGIN SET NOCOUNT ON;
    SELECT usuario, nombre, rol, hash_clave, activo, intentos_fallidos FROM dbo.usuarios ORDER BY usuario;
END;
GO

-- ===================================================== AUDITORÍA (solo inserción y consulta)

CREATE OR ALTER PROCEDURE dbo.sp_auditoria_registrar
    @fecha DATETIME2(3), @usuario VARCHAR(100), @accion VARCHAR(40), @codigo_incidente VARCHAR(12),
    @detalle NVARCHAR(1000)
AS BEGIN SET NOCOUNT ON;
    INSERT INTO dbo.auditoria (fecha, usuario, accion, codigo_incidente, detalle)
    VALUES (@fecha, @usuario, @accion, @codigo_incidente, @detalle);
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_auditoria_por_incidente @codigo_incidente VARCHAR(12)
AS BEGIN SET NOCOUNT ON;
    SELECT fecha, usuario, accion, codigo_incidente, detalle FROM dbo.auditoria
    WHERE codigo_incidente = @codigo_incidente ORDER BY id;
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_auditoria_recientes @limite INT
AS BEGIN SET NOCOUNT ON;
    SELECT TOP (@limite) fecha, usuario, accion, codigo_incidente, detalle FROM dbo.auditoria ORDER BY id DESC;
END;
GO

-- Comprobación: lista los procedimientos creados
-- SELECT name, create_date FROM sys.procedures WHERE name LIKE 'sp_%' ORDER BY name;
