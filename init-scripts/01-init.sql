-- Enable logical replication for CDC
ALTER SYSTEM SET wal_level = logical;
ALTER SYSTEM SET max_replication_slots = 10;
ALTER SYSTEM SET max_wal_senders = 10;

-- Create tables for CDC testing
CREATE TABLE IF NOT EXISTS clients_client (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bom (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    version VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS materials_materialp (
    id SERIAL PRIMARY KEY,
    code VARCHAR(100) UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    unit VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bom_header_bom (
    id SERIAL PRIMARY KEY,
    approvalStatus VARCHAR(1) NOT NULL,
    json_data JSONB NOT NULL
);

create table po_po
(
    id                     bigserial primary key,
    po_number              varchar(255)             not null,
    clients_delivery_place varchar(255),
    path_to_po             varchar(255),
    status                 varchar(3)               not null,
    json_data              jsonb
);


-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_clients_client_email ON clients_client(email);
CREATE INDEX IF NOT EXISTS idx_bom_version ON bom(version);
CREATE INDEX IF NOT EXISTS idx_materials_materialp_code ON materials_materialp(code);

-- Insert sample data
-- INSERT INTO clients_client (name, email) VALUES 
--     ('John Doe', 'john.doe@example.com'),
--     ('Jane Smith', 'jane.smith@example.com'),
--     ('Bob Johnson', 'bob.johnson@example.com')
-- ON CONFLICT (email) DO NOTHING;

-- INSERT INTO bom (name, description, version) VALUES 
--     ('Product A BOM', 'Bill of materials for Product A', '1.0'),
--     ('Product B BOM', 'Bill of materials for Product B', '1.0'),
--     ('Product C BOM', 'Bill of materials for Product C', '1.0')
-- ON CONFLICT DO NOTHING;

-- INSERT INTO materials_materialp (code, name, description, unit) VALUES 
--     ('MAT001', 'Steel Plate', 'High quality steel plate', 'kg'),
--     ('MAT002', 'Aluminum Sheet', 'Lightweight aluminum sheet', 'm²'),
--     ('MAT003', 'Copper Wire', 'Electrical copper wire', 'm')
-- ON CONFLICT (code) DO NOTHING;

-- Create publication for CDC
DROP PUBLICATION IF EXISTS cdc_publication;
CREATE PUBLICATION cdc_publication FOR TABLE bom_header_bom; 