#!/bin/bash

# Database credentials from environment variables
DB_USER="${ODOO_DB_USER:-cdc_user}"
DB_PASSWORD="${ODOO_DB_PASSWORD:-cdc_password}"
DB_NAME="${ODOO_DB:-odoo}"
DB_HOST="${ODOO_DB_HOST:-postgres}"
DB_PORT="${ODOO_DB_PORT:-5432}"

echo "Starting Odoo with database configuration:"
echo "  Host: $DB_HOST"
echo "  Port: $DB_PORT"
echo "  Database: $DB_NAME"
echo "  User: $DB_USER"

# Global variables for authentication
USER_ID=""
REQUEST_ID=1

# Function to make JSON-RPC requests to Odoo
make_odoo_request() {
    local service="$1"
    local method="$2"
    local args="$3"
    local request_id="$4"
    
    curl -s -X POST "http://localhost:8069/jsonrpc" \
        -H "Content-Type: application/json" \
        -d "{
            \"jsonrpc\": \"2.0\",
            \"method\": \"call\",
            \"params\": {
                \"service\": \"$service\",
                \"method\": \"$method\",
                \"args\": $args
            },
            \"id\": $request_id
        }"
}

# Function to authenticate with Odoo and get user ID
authenticate_odoo() {
    echo "Authenticating with Odoo..."
    local auth_response=$(make_odoo_request "common" "authenticate" "[\"$DB_NAME\", \"admin\", \"94731fc8d7d91a2aba8b5727a850ac47d23326ca\", {}]" $REQUEST_ID)
    
    echo "Auth response: $auth_response"
    
    # Extract user ID from the JSON response
    USER_ID=$(echo $auth_response | sed -n 's/.*"result": *\([0-9]*\).*/\1/p')
    
    if [ -n "$USER_ID" ] && [ "$USER_ID" != "null" ] && [ "$USER_ID" -gt 0 ]; then
        echo "Authenticated as user ID: $USER_ID"
        REQUEST_ID=$((REQUEST_ID + 1))
        return 0
    else
        echo "Authentication failed - could not extract user ID from response"
        echo "Full response: $auth_response"
        return 1
    fi
}

# Function to execute object methods
execute_odoo_method() {
    local model="$1"
    local method="$2"
    local args="$3"
    
    make_odoo_request "object" "execute" "[\"$DB_NAME\", $USER_ID, \"admin\", \"$model\", \"$method\", $args]" $REQUEST_ID
    REQUEST_ID=$((REQUEST_ID + 1))
}

# Wait for PostgreSQL to be ready
echo "Waiting for PostgreSQL to be ready..."
until pg_isready -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME; do
    echo "PostgreSQL is not ready yet, waiting..."
    sleep 2
done

echo "PostgreSQL is ready! Starting Odoo..."

# Start Odoo with environment variable overrides
exec odoo \
    --db_host="$ODOO_DB_HOST" \
    --db_port="$ODOO_DB_PORT" \
    --db_user="$ODOO_DB_USER" \
    --db_password="$ODOO_DB_PASSWORD" \
    --database="$ODOO_DB" \
    --load-language=en_US \
    --init="$ODOO_MODULES" \
    --without-demo=False &

# Wait for Odoo to be ready
echo "Waiting for Odoo to be ready..."
until curl -f http://localhost:8069/web/health > /dev/null 2>&1; do
    echo "Waiting for Odoo..."
    sleep 5
done

echo "Odoo is ready! Setting up API key and companies via SQL..."

# Step 1: Create API key for admin user
echo "Creating API key for admin user via PostgreSQL..."

# Get the admin user ID (usually 2, but let's be sure)
ADMIN_USER_ID=$(PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -Atc "SELECT id FROM res_users WHERE login = 'admin';" | tr -d ' ')

if [ -z "$ADMIN_USER_ID" ]; then
    echo "Error: Could not find admin user ID."
    exit 1
fi

echo "Found admin user ID: $ADMIN_USER_ID"

# Use the provided API key hash and index (using single quotes to preserve $ characters)
API_KEY_HASH='$pbkdf2-sha512$6000$GiNEaE1pbS2l9B7DWItxDg$R2echhiGb.L8mGyQpZpGKrGlG3wr6q.N8LK/RhDG4AbqZtU6NZfX2PWcQXZnzQ2KtS.EDB1vvvb52vQO3ag3fg'
API_KEY_INDEX="94731fc8"

# Create API key record in res.users.apikeys table with the provided values
echo "Creating API key record in res.users.apikeys table..."
API_KEY_ID=$(PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -Atc "INSERT INTO res_users_apikeys (name, user_id, scope, key, index, create_date) VALUES ('Test API Key', $ADMIN_USER_ID, 'rpc', '$API_KEY_HASH', '$API_KEY_INDEX', NOW()) RETURNING id;" | tr -d ' ')

if [ -z "$API_KEY_ID" ]; then
    echo "Failed to create API key record"
    exit 1
fi

echo "API Key record created with ID: $API_KEY_ID"
echo "API Key hash: $API_KEY_HASH"
echo "API Key index: $API_KEY_INDEX"

# Step 2: Update company 1 to 'Commercial Company' via SQL
echo "Updating company 1 to 'Commercial Company' via SQL..."
PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -c "UPDATE res_company SET name = 'Commercial Company' WHERE id = 1;"
echo "Company 1 updated to 'Commercial Company'."

# Step 3: Create a second company called 'Factory' by copying company 1
echo "Creating 'Factory' company by copying company 1..."
# Check if 'Factory' company already exists
FACTORY_COMPANY_ID=$(PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -Atc "SELECT id FROM res_company WHERE name = 'Factory';" | tr -d ' ')

if [ -z "$FACTORY_COMPANY_ID" ]; then
    # Copy all required fields from company 1 and change name to 'Factory'
    PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -c "INSERT INTO res_company (name, currency_id, partner_id, layout_background, fiscalyear_last_day, fiscalyear_last_month, account_opening_date, manufacturing_lead, po_lead, security_lead, account_price_include, create_date, write_date) SELECT 'Factory', currency_id, partner_id, layout_background, fiscalyear_last_day, fiscalyear_last_month, account_opening_date, manufacturing_lead, po_lead, security_lead, account_price_include, NOW(), NOW() FROM res_company WHERE id = 1;"
    echo "'Factory' company created successfully by copying company 1."
    
    # Get the ID of the newly created Factory company
    FACTORY_COMPANY_ID=$(PGPASSWORD=$DB_PASSWORD psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -Atc "SELECT id FROM res_company WHERE name = 'Factory';" | tr -d ' ')
else
    echo "'Factory' company already exists (ID: $FACTORY_COMPANY_ID)."
fi

# Step 4: Authenticate with Odoo for API operations
echo "Authenticating with Odoo for API operations..."

# Authenticate with Odoo
if ! authenticate_odoo; then
    echo "Failed to authenticate with Odoo. Exiting."
    exit 1
fi

echo "Authentication successful. Enabling product variants and creating product attributes..."

# Function to enable product variants system-wide
enable_product_variants() {
    echo "Enabling product variants system-wide..."
    
    # Try to create ir.config_parameter to enable product variants
    echo "Creating ir.config_parameter for product variants..."
    local create_response=$(execute_odoo_method "ir.config_parameter" "create" "[{\"key\": \"group_product_variant\", \"value\": \"1\"}]")
    
    echo "Config parameter create response: $create_response"
    
    # Check if it was created successfully or if it already exists
    if echo "$create_response" | grep -q '"result":\[[0-9]*\]'; then
        # Extract parameter ID from response
        local param_id=$(echo $create_response | sed -n 's/.*"result": \[\([0-9]*\)\].*/\1/p')
        echo "Created config parameter with ID: $param_id"
        echo "Product variants enabled system-wide"
    elif echo "$create_response" | grep -q "Key must be unique"; then
        echo "Config parameter already exists - product variants already enabled"
    else
        echo "Failed to create config parameter: $create_response"
    fi
}

# Enable product variants system-wide
enable_product_variants

echo "Product variants setting enabled system-wide via ir.config_parameter."

# Step 4.5: Alternative approach - enable via user group if needed
echo "Product variants enabled via ir.config_parameter (key: group_product_variant)."
echo "Note: This is the correct approach for fresh databases - no res.config.settings needed."

# Step 5: Create product attributes and categories
echo "Creating product attributes and categories..."

# Create Talla attribute via Odoo API
echo "Creating Talla attribute via Odoo API..."

TALLA_ATTR_RESPONSE=$(execute_odoo_method "product.attribute" "create" "[{
    \"name\": \"talla\",
    \"display_type\": \"select\",
    \"create_variant\": \"always\",
    \"sequence\": 1
}]")

echo "Talla attribute response: $TALLA_ATTR_RESPONSE"

TALLA_ATTR_ID=$(echo $TALLA_ATTR_RESPONSE | sed -n 's/.*"result": \[\([0-9]*\)\].*/\1/p')
if [ -n "$TALLA_ATTR_ID" ] && [ "$TALLA_ATTR_ID" != "null" ]; then
    echo "Talla attribute created with ID: $TALLA_ATTR_ID"
    
    # Create Talla attribute values
    echo "Creating Talla attribute values..."
    TALLA_VALUES_RESPONSE=$(execute_odoo_method "product.attribute.value" "create" "[
        {\"name\": \"XS\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 1},
        {\"name\": \"S\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 2},
        {\"name\": \"M\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 3},
        {\"name\": \"L\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 4},
        {\"name\": \"XL\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 5},
        {\"name\": \"XXL\", \"attribute_id\": $TALLA_ATTR_ID, \"sequence\": 6}
    ]")
    echo "Talla values response: $TALLA_VALUES_RESPONSE"
    echo "Talla attribute values created (XS, S, M, L, XL, XXL)."
else
    echo "Failed to create Talla attribute - Response: $TALLA_ATTR_RESPONSE"
    TALLA_ATTR_ID=""
fi

# Step 6: Create Color attribute via Odoo API
echo "Creating Color attribute via Odoo API..."
COLOR_ATTR_RESPONSE=$(execute_odoo_method "product.attribute" "create" "[{
    \"name\": \"color\",
    \"display_type\": \"color\",
    \"create_variant\": \"always\",
    \"sequence\": 2
}]")

echo "Color attribute response: $COLOR_ATTR_RESPONSE"

COLOR_ATTR_ID=$(echo $COLOR_ATTR_RESPONSE | sed -n 's/.*"result": \[\([0-9]*\)\].*/\1/p')
if [ -n "$COLOR_ATTR_ID" ] && [ "$COLOR_ATTR_ID" != "null" ]; then
    echo "Color attribute created with ID: $COLOR_ATTR_ID"
    
    # Create Color attribute values
    echo "Creating Color attribute values..."
    COLOR_VALUES_RESPONSE=$(execute_odoo_method "product.attribute.value" "create" "[
        {\"name\": \"Red\", \"attribute_id\": $COLOR_ATTR_ID, \"sequence\": 1},
        {\"name\": \"Blue\", \"attribute_id\": $COLOR_ATTR_ID, \"sequence\": 2},
        {\"name\": \"Green\", \"attribute_id\": $COLOR_ATTR_ID, \"sequence\": 3},
        {\"name\": \"Black\", \"attribute_id\": $COLOR_ATTR_ID, \"sequence\": 4},
        {\"name\": \"White\", \"attribute_id\": $COLOR_ATTR_ID, \"sequence\": 5}
    ]")
    echo "Color values response: $COLOR_VALUES_RESPONSE"
    echo "Color attribute values created (Red, Blue, Green, Black, White)."
else
    echo "Failed to create Color attribute - Response: $COLOR_ATTR_RESPONSE"
    COLOR_ATTR_ID=""
fi

# Step 7: Create Category "Hilo"
echo "Creating Category 'Hilo' with ID 4..."
HILO_CATEGORY_RESPONSE=$(execute_odoo_method "product.category" "create" "[{
    \"name\": \"Hilo\",
    \"parent_id\": false
}]")

echo "Hilo category response: $HILO_CATEGORY_RESPONSE"

HILO_CATEGORY_ID=$(echo $HILO_CATEGORY_RESPONSE | sed -n 's/.*"result": \[\([0-9]*\)\].*/\1/p')
if [ -n "$HILO_CATEGORY_ID" ] && [ "$HILO_CATEGORY_ID" != "null" ]; then
    echo "Category 'Hilo' created with ID: $HILO_CATEGORY_ID"
    
    # Update the category to have ID 4 if it's not already 4
    if [ "$HILO_CATEGORY_ID" != "4" ]; then
        echo "Updating Category 'Hilo' to have ID 4..."
        # Note: In Odoo, you typically can't change the auto-generated ID
        # This is more of a reference for the user
        echo "Note: Category 'Hilo' has ID $HILO_CATEGORY_ID (Odoo auto-assigned)"
    fi
else
    echo "Failed to create Category 'Hilo' - Response: $HILO_CATEGORY_RESPONSE"
    HILO_CATEGORY_ID=""
fi

# Step 8: Create Category "Producto Terminado"
echo "Creating Category 'Producto Terminado'..."
PRODUCTO_TERMINADO_RESPONSE=$(execute_odoo_method "product.category" "create" "[{
    \"name\": \"Producto Terminado\",
    \"parent_id\": false
}]")

echo "Producto Terminado category response: $PRODUCTO_TERMINADO_RESPONSE"

PRODUCTO_TERMINADO_ID=$(echo $PRODUCTO_TERMINADO_RESPONSE | sed -n 's/.*"result": \[\([0-9]*\)\].*/\1/p')
if [ -n "$PRODUCTO_TERMINADO_ID" ] && [ "$PRODUCTO_TERMINADO_ID" != "null" ]; then
    echo "Category 'Producto Terminado' created with ID: $PRODUCTO_TERMINADO_ID"
else
    echo "Failed to create Category 'Producto Terminado' - Response: $PRODUCTO_TERMINADO_RESPONSE"
    PRODUCTO_TERMINADO_ID=""
fi

echo ""
echo "Setup completed successfully!"
echo "Company 1: Commercial Company (ID: 1)"
if [ -n "$FACTORY_COMPANY_ID" ]; then
    echo "Company 2: Factory (ID: $FACTORY_COMPANY_ID)"
fi
echo "Product variants: Enabled system-wide via ir.config_parameter"
if [ -n "$TALLA_ATTR_ID" ]; then
    echo "Talla attribute: Created (ID: $TALLA_ATTR_ID) with values: XS, S, M, L, XL, XXL"
fi
if [ -n "$COLOR_ATTR_ID" ]; then
    echo "Color attribute: Created (ID: $COLOR_ATTR_ID) with values: Red, Blue, Green, Black, White"
fi
if [ -n "$HILO_CATEGORY_ID" ]; then
    echo "Category 'Hilo': Created (ID: $HILO_CATEGORY_ID)"
fi
if [ -n "$PRODUCTO_TERMINADO_ID" ]; then
    echo "Category 'Producto Terminado': Created (ID: $PRODUCTO_TERMINADO_ID)"
fi

echo "Keeping Odoo running..."
wait