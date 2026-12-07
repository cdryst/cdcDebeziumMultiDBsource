package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/**
 * Custom deserializer for Odoo productId fields that can be either:
 * - Integer: 123
 * - Array: [123, "Product Name"]
 * <p>
 * This deserializer extracts the ID from both formats.
 */
public class OdooIdDeserializer extends JsonDeserializer<Integer> {

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        JsonNode node = parser.getCodec().readTree(parser);
        Integer result = null;

        if (node.isInt()) {
            result = node.asInt();
        } else if (node.isArray() && !node.isEmpty()) {
            // Extract the first element (ID) from the array [id, name]
            JsonNode firstElement = node.get(0);
            if (firstElement.isInt()) {
                result = firstElement.asInt();
            }
        } else if (node.isNumber()) {
            // If it's a number but not an int, try to parse it
            result = node.asInt();
        }

        return result;
    }
}
