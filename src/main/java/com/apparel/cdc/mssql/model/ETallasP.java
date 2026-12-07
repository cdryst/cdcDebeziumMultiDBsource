package com.apparel.cdc.mssql.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity for E_TALLAS_P table from MSSQL database.
 * Represents size positions within scales.
 * This is a read-only entity for CDC purposes.
 */
@Entity
@Table(name = "E_TALLAS_P", schema = "dbo")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ETallasP {

    @Id
    @Column(name = "ESCALA", length = 2, nullable = false)
    private String escala;

    @Column(name = "TALLA", length = 5, nullable = false)
    private String talla;

    @Column(name = "LUGAR", nullable = false)
    private Integer lugar;

    @Column(name = "COLUMNA", length = 5, nullable = false)
    private String columna;
}
