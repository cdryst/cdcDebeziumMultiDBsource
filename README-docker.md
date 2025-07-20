# PostgreSQL CDC Docker Setup

This Docker Compose setup provides a PostgreSQL 16 database configured for Change Data Capture (CDC) testing.

## Quick Start

1. **Copy environment variables** (optional):
   ```bash
   cp env.example .env
   ```

2. **Start the database**:
   ```bash
   docker-compose up -d
   ```

3. **Check the status**:
   ```bash
   docker-compose ps
   ```

4. **View logs**:
   ```bash
   docker-compose logs postgres
   ```

## Configuration

### Environment Variables

The following environment variables can be customized in your `.env` file:

- `POSTGRES_DB`: Database name (default: `cdc_db`)
- `POSTGRES_USER`: Database user (default: `cdc_user`)
- `POSTGRES_PASSWORD`: Database password (default: `cdc_password`)
- `POSTGRES_PORT`: Host port mapping (default: `5432`)

### Database Connection

- **Host**: `localhost`
- **Port**: `5432` (or your custom `POSTGRES_PORT`)
- **Database**: `cdc_db`
- **Username**: `cdc_user`
- **Password**: `cdc_password`

## Database Schema

The init script creates the following tables for CDC testing:

1. **clients_client** - Client information
2. **bom** - Bill of Materials
3. **materials_materialp** - Material properties

## CDC Configuration

The database is configured with:
- Logical replication enabled (`wal_level = logical`)
- Replication slots and WAL senders configured
- Publication `cdc_publication` created for all tables

## Useful Commands

```bash
# Connect to database
docker-compose exec postgres psql -U cdc_user -d cdc_db

# Stop the database
docker-compose down

# Stop and remove volumes (WARNING: This will delete all data)
docker-compose down -v

# Restart the database
docker-compose restart postgres
```

## Troubleshooting

If you encounter issues:

1. Check if the container is running: `docker-compose ps`
2. View logs: `docker-compose logs postgres`
3. Ensure port 5432 is not already in use
4. Try recreating the container: `docker-compose up -d --force-recreate` 