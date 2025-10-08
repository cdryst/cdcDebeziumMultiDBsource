-- Create PostgreSQL CDC offset storage table with LVQ pattern
CREATE TABLE IF NOT EXISTS debezium_postgres_offsets (
    id VARCHAR(36) NOT NULL,
    offset_key VARCHAR(1255),
    offset_val VARCHAR(1255),
    record_insert_ts TIMESTAMP NOT NULL DEFAULT NOW(),
    record_insert_seq INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

-- Create SQL Server CDC offset storage table with LVQ pattern
CREATE TABLE IF NOT EXISTS debezium_mssql_offsets (
    id VARCHAR(36) NOT NULL,
    offset_key VARCHAR(1255),
    offset_val VARCHAR(1255),
    record_insert_ts TIMESTAMP NOT NULL DEFAULT NOW(),
    record_insert_seq INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);


-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_postgres_offsets_connector ON debezium_postgres_offsets(connector_name);
CREATE INDEX IF NOT EXISTS idx_postgres_offsets_updated ON debezium_postgres_offsets(updated_at);

CREATE INDEX IF NOT EXISTS idx_mssql_offsets_connector ON debezium_mssql_offsets(connector_name);
CREATE INDEX IF NOT EXISTS idx_mssql_offsets_updated ON debezium_mssql_offsets(updated_at);


-- Create function to update the updated_at timestamp automatically
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Create triggers to automatically update updated_at column
CREATE TRIGGER update_debezium_postgres_offsets_updated_at 
    BEFORE UPDATE ON debezium_postgres_offsets 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_debezium_mssql_offsets_updated_at 
    BEFORE UPDATE ON debezium_mssql_offsets 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
