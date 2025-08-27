package com.zuntex.cdc.odoo;

import java.math.BigDecimal;
import java.util.List;

public class BomStructure {

    private List<LMItem> LM;

    // Getters y setters
    public List<LMItem> getLM() {
        return LM;
    }

    public void setLM(List<LMItem> LM) {
        this.LM = LM;
    }

    // Clase estática interna para cada item de "LM"
    public static class LMItem {
        private String idColor;
        private String idSize;
        private List<Line> lines;

        public String getIdColor() {
            return idColor;
        }

        public void setIdColor(String idColor) {
            this.idColor = idColor;
        }

        public String getIdSize() {
            return idSize;
        }

        public void setIdSize(String idSize) {
            this.idSize = idSize;
        }

        public List<Line> getLines() {
            return lines;
        }

        public void setLines(List<Line> lines) {
            this.lines = lines;
        }
    }

    // Clase estática interna para cada "line"
    public static class Line {
        private String idMaterial;
        private BigDecimal qty;

        public String getIdMaterial() {
            return idMaterial;
        }

        public void setIdMaterial(String idMaterial) {
            this.idMaterial = idMaterial;
        }

        public BigDecimal getQty() {
            return qty;
        }

        public void setQty(BigDecimal qty) {
            this.qty = qty;
        }
    }
    
}