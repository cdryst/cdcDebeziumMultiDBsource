-- SQL Server 2022 Initialization Script
-- Create apparel database and tables

-- Enable remote connections
PRINT 'Enabling remote connections...'
EXEC sp_configure 'remote access', 1
RECONFIGURE
PRINT 'Remote connections enabled'

-- Enable CLR (Common Language Runtime) for SQL Server
PRINT 'Enabling CLR on SQL Server...'
EXEC sp_configure 'clr enabled', 1
RECONFIGURE
PRINT 'CLR enabled successfully'
GO

-- Create the apparel database
BEGIN
    CREATE DATABASE [apparel]
END
GO

-- Use the apparel database
USE [apparel]
GO

-- Create CLIENTES table (referenced by foreign keys)
BEGIN
    CREATE TABLE [dbo].[CLIENTES](
        [CLIENTE] [varchar](20) NOT NULL,
        [NOMBRE] [varchar](100) NULL,
        [ACTIVO] [char](1) NULL DEFAULT 'S',
        CONSTRAINT [PK_CLIENTES] PRIMARY KEY CLUSTERED ([CLIENTE] ASC)
    )
END
GO

-- Create COLORES table (referenced by foreign keys)
BEGIN
    CREATE TABLE [dbo].[COLORES](
        [CLIENTE] [varchar](20) NOT NULL,
        [COLOR] [varchar](25) NOT NULL,
        [NOMBRE] [varchar](100) NULL,
        [ACTIVO] [char](1) NULL DEFAULT 'S',
        CONSTRAINT [PK_COLORES] PRIMARY KEY CLUSTERED ([CLIENTE] ASC, [COLOR] ASC)
    )
END
GO

-- Create ESTILOS table (referenced by foreign keys)
BEGIN
    CREATE TABLE [dbo].[ESTILOS](
        [CLIENTE] [varchar](20) NOT NULL,
        [ESTILO] [varchar](20) NOT NULL,
        [NOMBRE] [varchar](100) NULL,
        [ACTIVO] [char](1) NULL DEFAULT 'S',
        CONSTRAINT [PK_ESTILOS] PRIMARY KEY CLUSTERED ([CLIENTE] ASC, [ESTILO] ASC)
    )
END
GO

-- Create CORTES table
BEGIN
    CREATE TABLE [dbo].[CORTES](
        [CORTE] [varchar](10) NOT NULL,
        [CLIENTE] [varchar](20) NOT NULL,
        [CPO] [varchar](20) NOT NULL,
        [FPO] [varchar](200) NOT NULL,
        [ESTILO] [varchar](20) NOT NULL,
        [COLOR] [varchar](25) NOT NULL,
        [XS] [int] NOT NULL,
        [S] [int] NOT NULL,
        [M] [int] NOT NULL,
        [L] [int] NOT NULL,
        [XL] [int] NOT NULL,
        [XL2] [int] NOT NULL,
        [XL3] [int] NOT NULL,
        [XL4] [int] NOT NULL,
        [XL5] [int] NOT NULL,
        [XL6] [int] NOT NULL,
        [TOTAL] [int] NOT NULL,
        [FCORTE] [date] NOT NULL,
        [FPROD] [date] NOT NULL,
        [EXPORTADO] [varchar](1) NOT NULL,
        [SECCION] [varchar](15) NOT NULL,
        [BATCH] [varchar](200) NULL,
        CONSTRAINT [PK_CORTES] PRIMARY KEY CLUSTERED ([CORTE] ASC)
    )
END
GO

-- Create CORTES_P table
BEGIN
    CREATE TABLE [dbo].[CORTES_P](
        [CORTE] [varchar](10) NOT NULL,
        [P0] [int] NOT NULL,
        [P1] [int] NOT NULL,
        [P2] [int] NOT NULL,
        [P3] [int] NOT NULL,
        [P4] [int] NOT NULL,
        [P5] [int] NOT NULL,
        [P6] [int] NOT NULL,
        [P7] [int] NOT NULL,
        [P8] [int] NOT NULL,
        [P9] [int] NOT NULL,
        [S0] [int] NOT NULL,
        [S1] [int] NOT NULL,
        [S2] [int] NOT NULL,
        [S3] [int] NOT NULL,
        [S4] [int] NOT NULL,
        [S5] [int] NOT NULL,
        [S6] [int] NOT NULL,
        [S7] [int] NOT NULL,
        [S8] [int] NOT NULL,
        [S9] [int] NOT NULL,
        CONSTRAINT [PK_CORTES_P] PRIMARY KEY CLUSTERED ([CORTE] ASC)
    )
END
GO

-- Create CORTES_S table
BEGIN
    CREATE TABLE [dbo].[CORTES_S](
        [CORTE] [varchar](10) NOT NULL,
        [CLIENTE] [varchar](20) NOT NULL,
        [CPO] [varchar](20) NOT NULL,
        [FPO] [varchar](200) NOT NULL,
        [ESTILO] [varchar](20) NOT NULL,
        [COLOR] [varchar](25) NOT NULL,
        [XS] [int] NOT NULL,
        [S] [int] NOT NULL,
        [M] [int] NOT NULL,
        [L] [int] NOT NULL,
        [XL] [int] NOT NULL,
        [XL2] [int] NOT NULL,
        [XL3] [int] NOT NULL,
        [XL4] [int] NOT NULL,
        [XL5] [int] NOT NULL,
        [XL6] [int] NOT NULL,
        [TOTAL] [int] NOT NULL,
        [F_ICORTE] [date] NOT NULL,
        [ESTADO] [varchar](1) NOT NULL,
        [BATCH] [varchar](200) NOT NULL,
        [SALA] [varchar](20) NOT NULL,
        CONSTRAINT [PK_CORTES_S] PRIMARY KEY CLUSTERED ([CORTE] ASC)
    )
END
GO


SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[E_TALLAS](
	[ESCALA] [varchar](2) NOT NULL,
	[NOMBRE] [varchar](15) NOT NULL,
	[T1] [varchar](5) NOT NULL,
	[T2] [varchar](5) NOT NULL,
	[T3] [varchar](5) NOT NULL,
	[T4] [varchar](5) NOT NULL,
	[T5] [varchar](5) NOT NULL,
	[T6] [varchar](5) NOT NULL,
	[T7] [varchar](5) NOT NULL,
	[T8] [varchar](5) NOT NULL,
	[T9] [varchar](5) NOT NULL,
	[T0] [varchar](5) NOT NULL,
 CONSTRAINT [PK_E_TALLAS] PRIMARY KEY CLUSTERED 
(
	[ESCALA] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[E_TALLAS_P]    Script Date: 29/09/2025 13:31:17 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[E_TALLAS_P](
	[ESCALA] [varchar](2) NOT NULL,
	[TALLA] [varchar](5) NOT NULL,
	[LUGAR] [decimal](2, 0) NOT NULL,
	[COLUMNA] [varchar](5) NOT NULL,
 CONSTRAINT [PK_E_TALLAS_P] PRIMARY KEY CLUSTERED 
(
	[ESCALA] ASC,
	[TALLA] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO


-- Insert ESCALA '001' with T-shirt sizes XS to XXL into E_TALLAS (only if not exists)
BEGIN
    INSERT INTO [dbo].[E_TALLAS] (
        [ESCALA], [NOMBRE], [T1], [T2], [T3], [T4], [T5], [T6], [T7], [T8], [T9], [T0]
    ) VALUES (
        '00', 'Tshirt', 'XS', 'S', 'M', 'L', 'XL', 'XXL', '', '', '', ''
    );
END

BEGIN
    INSERT INTO [dbo].[E_TALLAS] (
        [ESCALA], [NOMBRE], [T1], [T2], [T3], [T4], [T5], [T6], [T7], [T8], [T9], [T0]
    ) VALUES (
        '01', 'Tshirt2', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0'
    );
END

-- Insert corresponding TALLA rows into E_TALLAS_P for ESCALA '00' (only if not exists)
BEGIN
    INSERT INTO [dbo].[E_TALLAS_P] ([ESCALA], [TALLA], [LUGAR], [COLUMNA]) VALUES
        ('00', 'XS', 1, 'XS'),
        ('00', 'S', 2, 'S'),
        ('00', 'M', 3, 'M'),
        ('00', 'L', 4, 'L'),
        ('00', 'XL', 5, 'XL'),
        ('00', 'XXL', 6, 'XL2');
END

BEGIN
    INSERT INTO [dbo].[E_TALLAS_P] ([ESCALA], [TALLA], [LUGAR], [COLUMNA]) VALUES
        ('01', '1', 1, 'XS'),
        ('01', '2', 2, 'S'),
        ('01', '3', 3, 'M'),
        ('01', '4', 4, 'L'),
        ('01', '5', 5, 'XL'),
        ('01', '6', 6, 'XL2');
END

-- Create CPO table
BEGIN
    CREATE TABLE [dbo].[CPO](
        [CPO] [varchar](20) NOT NULL,
        [CLIENTE] [varchar](20) NOT NULL,
        [F_PEDIDO] [date] NOT NULL,
        [F_ENTREGA] [date] NOT NULL,
        [PEDIDO] [int] NULL,
        [BOM] [int] NULL,
        CONSTRAINT [PK_CPO] PRIMARY KEY CLUSTERED ([CPO] ASC)
    )
END
GO

-- Create CPO_D table
BEGIN
    CREATE TABLE [dbo].[CPO_D](
        [CPO] [varchar](20) NOT NULL,
        [ESTILO] [varchar](20) NOT NULL,
        [COLOR] [varchar](25) NOT NULL,
        [XS] [int] NOT NULL,
        [S] [int] NOT NULL,
        [M] [int] NOT NULL,
        [L] [int] NOT NULL,
        [XL] [int] NOT NULL,
        [XL2] [int] NOT NULL,
        [XL3] [int] NOT NULL,
        [XL4] [int] NOT NULL,
        [XL5] [int] NOT NULL,
        [XL6] [int] NOT NULL,
        [TOTAL] [int] NOT NULL,
        [ESTADO] [char](1) NOT NULL,
        [F_ENTREGA] [date] NULL,
        [F_PROMETIDA] [date] NULL,
        [DESTINO] [varchar](30) NULL,
        [F_INGRESO] [datetime] NULL,
        [VENDEDOR] [varchar](20) NULL,
        [COMISION] [decimal](10, 2) NULL,
        [ESCALA] [varchar](2) NULL,
        [MINIMO_P] [int] NULL,
        [MAXIMO_P] [int] NULL,
        CONSTRAINT [PK_CPO_D] PRIMARY KEY CLUSTERED ([CPO] ASC, [ESTILO] ASC, [COLOR] ASC)
    )
END
GO

-- Add default constraint for F_INGRESO
BEGIN
    ALTER TABLE [dbo].[CPO_D] ADD CONSTRAINT [DF_CPO_D_F_INGRESO] DEFAULT (getdate()) FOR [F_INGRESO]
END
GO

-- Create foreign key constraints
-- FK_CORTES_COLORES
BEGIN
    ALTER TABLE [dbo].[CORTES] WITH CHECK ADD CONSTRAINT [FK_CORTES_COLORES] 
    FOREIGN KEY([CLIENTE], [COLOR]) REFERENCES [dbo].[COLORES] ([CLIENTE], [COLOR])
    ALTER TABLE [dbo].[CORTES] CHECK CONSTRAINT [FK_CORTES_COLORES]
END
GO

-- FK_CORTES_P_CORTES
BEGIN
    ALTER TABLE [dbo].[CORTES_P] WITH CHECK ADD CONSTRAINT [FK_CORTES_P_CORTES] 
    FOREIGN KEY([CORTE]) REFERENCES [dbo].[CORTES] ([CORTE])
    ALTER TABLE [dbo].[CORTES_P] CHECK CONSTRAINT [FK_CORTES_P_CORTES]
END
GO

-- FK_CORTES_S_CLIENTES
BEGIN
    ALTER TABLE [dbo].[CORTES_S] WITH CHECK ADD CONSTRAINT [FK_CORTES_S_CLIENTES] 
    FOREIGN KEY([CLIENTE]) REFERENCES [dbo].[CLIENTES] ([CLIENTE])
    ALTER TABLE [dbo].[CORTES_S] CHECK CONSTRAINT [FK_CORTES_S_CLIENTES]
END
GO

-- FK_CORTES_S_COLORES
BEGIN
    ALTER TABLE [dbo].[CORTES_S] WITH CHECK ADD CONSTRAINT [FK_CORTES_S_COLORES] 
    FOREIGN KEY([CLIENTE], [COLOR]) REFERENCES [dbo].[COLORES] ([CLIENTE], [COLOR])
    ALTER TABLE [dbo].[CORTES_S] CHECK CONSTRAINT [FK_CORTES_S_COLORES]
END
GO

-- FK_CORTES_S_CORTES
BEGIN
    ALTER TABLE [dbo].[CORTES_S] WITH CHECK ADD CONSTRAINT [FK_CORTES_S_CORTES] 
    FOREIGN KEY([CORTE]) REFERENCES [dbo].[CORTES] ([CORTE])
    ALTER TABLE [dbo].[CORTES_S] CHECK CONSTRAINT [FK_CORTES_S_CORTES]
END
GO

-- FK_CORTES_S_ESTILOS
BEGIN
    ALTER TABLE [dbo].[CORTES_S] WITH CHECK ADD CONSTRAINT [FK_CORTES_S_ESTILOS] 
    FOREIGN KEY([CLIENTE], [ESTILO]) REFERENCES [dbo].[ESTILOS] ([CLIENTE], [ESTILO])
    ALTER TABLE [dbo].[CORTES_S] CHECK CONSTRAINT [FK_CORTES_S_ESTILOS]
END
GO

-- FK_CPO_D_CPO
BEGIN
    ALTER TABLE [dbo].[CPO_D] WITH NOCHECK ADD CONSTRAINT [FK_CPO_D_CPO] 
    FOREIGN KEY([CPO]) REFERENCES [dbo].[CPO] ([CPO])
    ALTER TABLE [dbo].[CPO_D] NOCHECK CONSTRAINT [FK_CPO_D_CPO]
END
GO

-- Create cdc_user with db_datareader role (must be done in master database)
USE [master]
GO

BEGIN
    CREATE LOGIN [cdc_user] WITH PASSWORD = 'cdc_password', DEFAULT_DATABASE = [apparel], CHECK_EXPIRATION = OFF, CHECK_POLICY = OFF
END
GO

-- Switch back to apparel database for user creation
USE [apparel]
GO

BEGIN
    CREATE USER [cdc_user] FOR LOGIN [cdc_user]
    ALTER ROLE [db_datareader] ADD MEMBER [cdc_user]
    ALTER ROLE [db_datawriter] ADD MEMBER [cdc_user]
    GRANT SELECT ON SCHEMA::[dbo] TO [cdc_user]
END
GO

-- Grant server-level permissions (must be done in master database)
USE [master]
GO

-- Grant additional permissions for Debezium CDC
BEGIN
    GRANT VIEW SERVER PERFORMANCE STATE TO [cdc_user]
    GRANT VIEW ANY DEFINITION TO [cdc_user]
END
GO

-- Switch back to apparel database for CDC enablement
USE [apparel]
GO

-- Enable CDC on the database
BEGIN
    EXEC sys.sp_cdc_enable_db
    PRINT 'CDC enabled on database: ' + DB_NAME()
END
GO

-- Enable CDC on CORTES table
BEGIN
    EXEC sys.sp_cdc_enable_table
        @source_schema = 'dbo',
        @source_name = 'CORTES',
        @role_name = 'cdc_user'
    PRINT 'CDC enabled on table: CORTES'
END
GO

-- Enable CDC on CORTES_P table
BEGIN
    EXEC sys.sp_cdc_enable_table
        @source_schema = 'dbo',
        @source_name = 'CORTES_P',
        @role_name = 'cdc_user'
    PRINT 'CDC enabled on table: CORTES_P'
END
GO

-- Enable CDC on CORTES_S table
BEGIN
    EXEC sys.sp_cdc_enable_table
        @source_schema = 'dbo',
        @source_name = 'CORTES_S',
        @role_name = 'cdc_user'
    PRINT 'CDC enabled on table: CORTES_S'
END
GO

-- Enable CDC on CPO table
BEGIN
    EXEC sys.sp_cdc_enable_table
        @source_schema = 'dbo',
        @source_name = 'CPO',
        @role_name = 'cdc_user'
    PRINT 'CDC enabled on table: CPO'
END
GO

-- Enable CDC on CPO_D table
BEGIN
    EXEC sys.sp_cdc_enable_table
        @source_schema = 'dbo',
        @source_name = 'CPO_D',
        @role_name = 'cdc_user'
    PRINT 'CDC enabled on table: CPO_D'
END
GO

-- Summary
PRINT '========================================'
PRINT 'SQL Server initialization completed successfully!'
PRINT 'Database: ' + DB_NAME()
PRINT 'CDC enabled: ' + CASE WHEN (SELECT is_cdc_enabled FROM sys.databases WHERE name = DB_NAME()) = 1 THEN 'Yes' ELSE 'No' END
PRINT 'cdc_user created with db_datareader role'
PRINT '========================================'

-- Show CDC enabled tables
SELECT 
    ct.source_schema_name,
    ct.source_table_name,
    ct.capture_instance,
    ct.start_lsn,
    ct.create_date
FROM cdc.change_tables ct
ORDER BY ct.source_schema_name, ct.source_table_name
GO

use apparel

INSERT INTO dbo.CLIENTES (
    CLIENTE, NOMBRE, ACTIVO
) VALUES (
    'THE NORTH FACE',       -- CLIENTE (20 chars) - matches the CORTES_S CLIENTE field
    'Fashion Retail Corp', -- NOMBRE (100 chars) - full client name
    'S'                   -- ACTIVO (1 char) - 'S' for active, 'N' for inactive
    );

INSERT INTO dbo.COLORES (
    CLIENTE, COLOR, NOMBRE, ACTIVO
) VALUES (
             'THE NORTH FACE',       -- CLIENTE (20 chars) - matches the CORTES_S CLIENTE field
             'NN4 GLACIER',               -- COLOR (25 chars) - matches the CORTES_S COLOR field
             'NN4 GLACIER',        -- NOMBRE (100 chars) - descriptive color name
             'S'                   -- ACTIVO (1 char) - 'S' for active, 'N' for inactive
         );
         
INSERT INTO dbo.COLORES (
    CLIENTE, COLOR, NOMBRE, ACTIVO
) VALUES (
             'THE NORTH FACE',       -- CLIENTE (20 chars) - matches the CORTES_S CLIENTE field
             'MVO BURGUNDY CRUSH',               -- COLOR (25 chars) - matches the CORTES_S COLOR field
             'MVO BURGUNDY CRUSH',        -- NOMBRE (100 chars) - descriptive color name
             'S'                   -- ACTIVO (1 char) - 'S' for active, 'N' for inactive
         );

INSERT INTO dbo.ESTILOS (
    CLIENTE, ESTILO, NOMBRE, ACTIVO
) VALUES (
             'THE NORTH FACE',       -- CLIENTE (20 chars) - matches the CORTES_S CLIENTE field
             'A8D2Q_CEDAR_F26_US',          -- ESTILO (20 chars) - matches the CORTES_S ESTILO field
             'A8D2Q_CEDAR_F26_US',    -- NOMBRE (100 chars) - descriptive style name
             'S'                   -- ACTIVO (1 char) - 'S' for active, 'N' for inactive
         );

INSERT INTO dbo.CPO_D (
    CPO, ESTILO, COLOR,
    XS, S, M, L, XL, XL2, XL3, XL4, XL5, XL6,
    TOTAL, ESTADO, F_ENTREGA, F_PROMETIDA, DESTINO, F_INGRESO, VENDEDOR, COMISION, ESCALA, MINIMO_P, MAXIMO_P
) VALUES (
             'BUY2025123ABC',      -- CPO (20 chars) - matches the CORTES_S CPO field
             'A8D2Q_CEDAR_F26_US',          -- ESTILO (20 chars) - matches CORTES_S
             'NN4 GLACIER',               -- COLOR (25 chars) - matches CORTES_S
             10,                   -- XS - matches CORTES_S
             20,                   -- S - matches CORTES_S
             30,                   -- M - matches CORTES_S
             25,                   -- L - matches CORTES_S
             20,                   -- XL - matches CORTES_S
             2,                    -- XL2 - matches CORTES_S
             1,                    -- XL3 - matches CORTES_S
             0,                    -- XL4 - matches CORTES_S
             0,                    -- XL5 - matches CORTES_S
             0,                    -- XL6 - matches CORTES_S
             88,                  -- TOTAL - matches CORTES_S
             'A',                  -- ESTADO (1 char) - matches CORTES_S
             '2024-02-15',         -- F_ENTREGA (delivery date)
             '2024-02-10',         -- F_PROMETIDA (promised date)
             'FABRICA_PRINCIPAL',  -- DESTINO (30 chars)
             '2024-01-10 08:30:00', -- F_INGRESO (entry datetime)
             'VENDEDOR001',        -- VENDEDOR (20 chars)
             2.50,                 -- COMISION (decimal 10,2)
             '00',                  -- ESCALA (2 chars)
             50,                   -- MINIMO_P (minimum pieces)
             200                   -- MAXIMO_P (maximum pieces)
         );

INSERT INTO dbo.CORTES (
    CORTE, CLIENTE, CPO, FPO, ESTILO, COLOR,
    XS, S, M, L, XL, XL2, XL3, XL4, XL5, XL6,
    TOTAL, FCORTE, FPROD, EXPORTADO, SECCION, BATCH
) VALUES (
             '1002530',           -- CORTE (10 chars) - matches the CORTES_S CORTE field
             'TNF',       -- CLIENTE (20 chars) - matches CORTES_S
             'BUY2025123ABC',      -- CPO (20 chars) - matches CORTES_S
             'FPO Description for cutting order', -- FPO (200 chars) - matches CORTES_S
             'A8D2Q_CEDAR_F26_US',          -- ESTILO (20 chars) - matches CORTES_S
             'NN4 GLACIER',               -- COLOR (25 chars) - matches CORTES_S
             10,                   -- XS - matches CORTES_S
             20,                   -- S - matches CORTES_S
             30,                   -- M - matches CORTES_S
             25,                   -- L - matches CORTES_S
             20,                   -- XL - matches CORTES_S
             2,                    -- XL2 - matches CORTES_S
             1,                    -- XL3 - matches CORTES_S
             0,                    -- XL4 - matches CORTES_S
             0,                    -- XL5 - matches CORTES_S
             0,                    -- XL6 - matches CORTES_S
             88,                  -- TOTAL - matches CORTES_S
             '2024-01-15',         -- FCORTE (cutting date) - matches CORTES_S F_ICORTE
             '2024-01-20',         -- FPROD (production date)
             'N',                  -- EXPORTADO (1 char) - 'N' for not exported, 'S' for exported
             'SECCION_A',          -- SECCION (15 chars) - production section
             'BATCH_2024_001'      -- BATCH (200 chars) - matches CORTES_S
         );
--delete from dbo.CORTES_S
INSERT INTO dbo.CORTES_S (
    CORTE, CLIENTE, CPO, FPO, ESTILO, COLOR,
    XS, S, M, L, XL, XL2, XL3, XL4, XL5, XL6,
    TOTAL, F_ICORTE, ESTADO, BATCH, SALA
) VALUES (
             '1002530',           -- CORTE (10 chars)
             'THE NORTH FACE',       -- CLIENTE (20 chars)
             'BUY2025123ABC',           -- CPO (20 chars)
             'FPO Description for cutting order', -- FPO (200 chars)
             'A8D2Q_CEDAR_F26_US',          -- ESTILO (20 chars)
             'NN4 GLACIER',               -- COLOR (25 chars)
             10,                   -- XS
             20,                   -- S
             30,                   -- M
             25,                   -- L
             20,                   -- XL
             2,                    -- XL2
             1,                    -- XL3
             0,                    -- XL4
             0,                    -- XL5
             0,                    -- XL6
             88,                  -- TOTAL (sum of all sizes)
             '2024-01-15',         -- F_ICORTE (date)
             'A',                  -- ESTADO (1 char)
             'BATCH_2024_001',     -- BATCH (200 chars)
             'SALA_01'             -- SALA (20 chars)
         );