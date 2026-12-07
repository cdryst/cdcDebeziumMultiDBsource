package com.apparel.cdc.mssql.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity for CPO_D table from MSSQL database.
 * Represents purchase order details with size quantities and scale information.
 */
@Entity
@Table(name = "CPO_D", schema = "dbo")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpoD {

    @Id
    @Column(name = "CPO", length = 20, nullable = false)
    private String cpo;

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

    @Column(name = "ESTADO", length = 1, nullable = false)
    private String estado;

    @Column(name = "F_ENTREGA")
    private LocalDate fEntrega;

    @Column(name = "F_PROMETIDA")
    private LocalDate fPrometida;

    @Column(name = "DESTINO", length = 30)
    private String destino;

    @Column(name = "F_INGRESO")
    private LocalDateTime fIngreso;

    @Column(name = "VENDEDOR", length = 20)
    private String vendedor;

    @Column(name = "COMISION", precision = 10, scale = 2)
    private BigDecimal comision;

    @Column(name = "ESCALA", length = 2)
    private String escala;

    @Column(name = "MINIMO_P")
    private Integer minimoP;

    @Column(name = "MAXIMO_P")
    private Integer maximoP;
}
