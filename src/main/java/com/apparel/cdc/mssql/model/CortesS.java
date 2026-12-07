package com.apparel.cdc.mssql.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Entity for CORTES_S table from MSSQL database.
 * Represents cutting orders with size quantities.
 */
@Entity
@Table(name = "CORTES_S", schema = "dbo")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CortesS {

    @Id
    @Column(name = "CORTE", length = 10)
    private String corte;

    @Column(name = "CLIENTE", length = 20, nullable = false)
    private String cliente;

    @Column(name = "CPO", length = 20, nullable = false)
    private String cpo;

    @Column(name = "FPO", length = 200, nullable = false)
    private String fpo;

    @Column(name = "ESTILO", length = 20, nullable = false)
    private String estilo;

    @Column(name = "COLOR", length = 25, nullable = false)
    private String color;

    @Column(name = "XS", nullable = false)
    private Integer xs;

    @Column(name = "S", nullable = false)
    private Integer s;

    @Column(name = "M", nullable = false)
    private Integer m;

    @Column(name = "L", nullable = false)
    private Integer l;

    @Column(name = "XL", nullable = false)
    private Integer xl;

    @Column(name = "XL2", nullable = false)
    private Integer xl2;

    @Column(name = "XL3", nullable = false)
    private Integer xl3;

    @Column(name = "XL4", nullable = false)
    private Integer xl4;

    @Column(name = "XL5", nullable = false)
    private Integer xl5;

    @Column(name = "XL6", nullable = false)
    private Integer xl6;

    @Column(name = "TOTAL", nullable = false)
    private Integer total;

    @Column(name = "F_ICORTE", nullable = false)
    private LocalDate fIcorte;

    @Column(name = "ESTADO", length = 1, nullable = false)
    private String estado;

    @Column(name = "BATCH", length = 200, nullable = false)
    private String batch;

    @Column(name = "SALA", length = 20, nullable = false)
    private String sala;
}
