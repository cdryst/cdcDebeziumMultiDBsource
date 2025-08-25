package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser para el payload "raíz" estilo key=value,... con un bloque JSON válido en cdc_json={...}.
 * - Usa jackson-databind únicamente.
 */
public class CdcParser {

    // ===== API de uso público =================================================

    /**
     * Recibe el String crudo que compartiste y devuelve el objeto tipado RootPayload.
     */
    public static RootPayload parsePayload(String raw) {
        if (raw == null) throw new IllegalArgumentException("raw cannot be null");

        // 1) Extraer y quitar el bloque JSON de cdc_json={...}
        ExtractedJson ex = extractCdcJson(raw);

        // 2) Parsear el “envoltorio” key=value ignorando el cdc_json
        Map<String, String> kv = splitTopLevelKeyValues(ex.withoutJson);

        // 3) Construir RootPayload con coerción de tipos
        RootPayload root = coerceRoot(kv);

        // 4) Deserializar cdc_json a CdcJson con Jackson
        CdcJson cdc = parseCdcJson(ex.cdcJson);
        // 4.1 Recuperar el PRIMER "name" de style como "code" (porque hay 2 "name" y se pisa el primero)
        String styleBlock = extractStyleBlock(ex.cdcJson);
        if (styleBlock != null) {
            String firstName = firstStyleNameBeforeExternalId(styleBlock);
            if (firstName != null) {
                if (cdc.style == null) cdc.style = new Style();
                cdc.style.name = firstName; // guardamos el código técnico aquí
            }
        }
        root.cdcJson = cdc;

        return root;
    }

    // ===== Implementación =====================================================

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /**
     * Extrae el bloque cdc_json={...} respetando llaves anidadas.
     */
    private static ExtractedJson extractCdcJson(String raw) {
        String key = "cdc_json=";
        int idx = raw.indexOf(key);
        if (idx < 0) throw new IllegalArgumentException("No se encontró 'cdc_json=' en el payload");

        int jsonStart = raw.indexOf('{', idx);
        if (jsonStart < 0) throw new IllegalArgumentException("Se esperaba '{' después de 'cdc_json='");

        int braceCount = 0;
        int end = -1;
        for (int i = jsonStart; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '{') braceCount++;
            else if (c == '}') {
                braceCount--;
                if (braceCount == 0) {
                    end = i;
                    break;
                }
            }
        }
        if (end < 0) throw new IllegalArgumentException("No se pudo cerrar el bloque JSON de cdc_json");

        String json = raw.substring(jsonStart, end + 1).trim();

        // Construir la parte “sin cdc_json={...}”
        String without = raw.substring(0, idx).trim();
        // quitar potencial coma extra siguiente a cdc_json
        String tail = raw.substring(end + 1).trim();
        if (tail.startsWith(",")) tail = tail.substring(1).trim();
        if (!tail.isEmpty()) {
            without = without.isEmpty() ? tail : (without + ", " + tail);
        }
        return new ExtractedJson(json, without);
    }

    /**
     * Divide pares clave=valor de primer nivel (ignorando comas internas en strings o llaves).
     */
    private static Map<String, String> splitTopLevelKeyValues(String s) {
        Map<String, String> out = new LinkedHashMap<>();
        if (s == null || s.isBlank()) return out;

        List<String> parts = splitTopLevel(s, ',');
        for (String part : parts) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            int eq = p.indexOf('=');
            if (eq < 0) continue;
            String key = p.substring(0, eq).trim();
            String val = p.substring(eq + 1).trim();
            // quitar posibles comillas envolventes
            val = stripQuotes(val);
            out.put(key, val);
        }
        return out;
    }

    private static List<String> splitTopLevel(String s, char delimiter) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int brace = 0; // { }
        int bracket = 0; // [ ]
        boolean inQuotes = false;
        char quoteChar = 0;

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            if (inQuotes) {
                cur.append(c);
                if (c == quoteChar && s.charAt(i - 1) != '\\') {
                    inQuotes = false;
                }
                continue;
            }

            if (c == '"' || c == '\'') {
                inQuotes = true;
                quoteChar = c;
                cur.append(c);
                continue;
            }

            if (c == '{') brace++;
            else if (c == '}') brace = Math.max(0, brace - 1);
            else if (c == '[') bracket++;
            else if (c == ']') bracket = Math.max(0, bracket - 1);

            if (c == delimiter && brace == 0 && bracket == 0) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static String stripQuotes(String v) {
        if (v == null || v.length() < 2) return v;
        char a = v.charAt(0), b = v.charAt(v.length() - 1);
        if ((a == '"' && b == '"') || (a == '\'' && b == '\'')) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    private static RootPayload coerceRoot(Map<String, String> kv) {
        RootPayload r = new RootPayload();

        r.approvalStatus = kv.get("approvalStatus");
        r.status = kv.get("status");
        r.description = kv.get("description");
        r.productionTechpack = kv.get("production_techpack");

        r.process = coerceProcess(kv.get("process"));
        r.smsFlag = coerceBool(kv.get("sms_flag"));
        r.tempStyleId = coerceInt(kv.get("temp_style_id"));
        r.deletedById = coerceInt(kv.get("deleted_by_id"));
        r.returnedById = coerceInt(kv.get("returned_by_id"));
        r.scaleId = coerceInt(kv.get("scale_id"));

        r.createdAt = coerceDate(kv.get("created_at"));
        r.updatedAt = coerceDate(kv.get("updated_at"));

        r.cuttingCost = coerceDecimal(kv.get("cutting_cost"));
        r.thread = coerceDecimal(kv.get("thread"));
        r.packing = coerceDecimal(kv.get("packing"));
        r.sewingCost = coerceDecimal(kv.get("sewing_cost"));
        r.smsMultiplier = coerceDecimal(kv.get("sms_multiplier"));
        r.serigraphy = coerceDecimal(kv.get("serigraphy"));

        r.id = coerceInt(kv.get("id"));
        r.createdById = coerceInt(kv.get("created_by_id"));
        r.returnedFlag = coerceBool(kv.get("returned_flag"));
        r.validatedByMasterCodeCreator = coerceBool(kv.get("validated_by_master_code_creator"));

        return r;
    }

    private static List<Integer> coerceProcess(String v) {
        if (v == null || v.isBlank()) return Collections.emptyList();
        String[] parts = v.split("\\s*,\\s*");
        List<Integer> out = new ArrayList<>(parts.length);
        for (String p : parts) {
            out.add(coerceInt(p));
        }
        return out;
    }

    private static Integer coerceInt(String v) {
        if (v == null || v.equalsIgnoreCase("null") || v.isBlank()) return null;
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal coerceDecimal(String v) {
        if (v == null || v.equalsIgnoreCase("null") || v.isBlank()) return null;
        try {
            return new BigDecimal(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean coerceBool(String v) {
        if (v == null) return false;
        return v.equalsIgnoreCase("true") || v.equalsIgnoreCase("t") ||
               v.equalsIgnoreCase("1") || v.equalsIgnoreCase("yes");
    }

    private static OffsetDateTime coerceDate(String v) {
        if (v == null || v.equalsIgnoreCase("null") || v.isBlank()) return null;
        try {
            return OffsetDateTime.parse(v);
        } catch (Exception e) {
            return null;
        }
    }

    private static CdcJson parseCdcJson(String json) {
        if (json == null) return null;
        try {
            return MAPPER.readValue(json, CdcJson.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("No se pudo parsear cdc_json: " + e.getMessage(), e);
        }
    }

    /** Extrae el bloque "style": { ... } en bruto para poder leer el primer "name" */
    private static String extractStyleBlock(String cdcJson) {
        int idx = cdcJson.indexOf("\"style\"");
        if (idx < 0) return null;
        int braceStart = cdcJson.indexOf('{', idx);
        if (braceStart < 0) return null;
        int braceCount = 0;
        for (int i = braceStart; i < cdcJson.length(); i++) {
            char c = cdcJson.charAt(i);
            if (c == '{') braceCount++;
            else if (c == '}') {
                braceCount--;
                if (braceCount == 0) {
                    return cdcJson.substring(braceStart, i + 1);
                }
            }
        }
        return null;
    }

    /**
     * Busca el PRIMER "name": "..." que aparezca antes de "externalID".
     * Ese valor lo tomamos como code técnico del estilo.
     */
    private static String firstStyleNameBeforeExternalId(String styleBlock) {
        int extIdx = styleBlock.indexOf("\"externalID\"");
        if (extIdx < 0) return null;

        // Regex simple para key "name": "valor"
        Pattern p = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(styleBlock.substring(0, extIdx));
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    // ===== Modelos (POJOs) ====================================================

    public static class ExtractedJson {
        public final String cdcJson;
        public final String withoutJson;
        public ExtractedJson(String cdcJson, String withoutJson) {
            this.cdcJson = cdcJson;
            this.withoutJson = withoutJson;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RootPayload {
        // raíz (envoltorio)
        public String approvalStatus;
        public List<Integer> process;
        public boolean smsFlag;
        public Integer tempStyleId;
        public Integer deletedById;
        public Integer returnedById;
        public Integer scaleId;
        public String description;
        public OffsetDateTime createdAt;
        public BigDecimal cuttingCost;
        public BigDecimal thread;
        public BigDecimal packing;
        public String productionTechpack;
        public OffsetDateTime updatedAt;
        public BigDecimal sewingCost;
        public BigDecimal smsMultiplier;
        public Integer id;
        public Integer createdById;
        public boolean returnedFlag;
        public boolean validatedByMasterCodeCreator;
        public BigDecimal serigraphy;
        public String status;

        // bloque anidado JSON
        public CdcJson cdcJson;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CdcJson {
        public Customer customer;
        public Style style;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Customer {
        public String name;
        @JsonProperty("externalID")
        public Integer externalId;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Style {
        /** Nombre “comercial” (último name del JSON) */
        public String description;

        /** Código técnico recuperado del PRIMER name antes de externalID */
        public String name;

        @JsonProperty("externalID")
        public Integer externalId;

        public List<ColorVariant> colors;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ColorVariant {
        public String color;
        public String size;
        public Bom bom;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Bom {
        public BomType type;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BomType {
        public String name; // THREAD
        public List<BomLine> lines;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BomLine {
        @JsonProperty("master_id")
        public String masterId;

        public String code;
        public String description;

        public BigDecimal qty;
        public String measure;

        public String proveedor;
    }
}
