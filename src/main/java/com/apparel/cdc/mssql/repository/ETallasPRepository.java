package com.apparel.cdc.mssql.repository;

import com.apparel.cdc.mssql.model.ETallasP;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for ETallasP entity.
 * Provides access to E_TALLAS_P table data.
 */
@Repository
public interface ETallasPRepository extends JpaRepository<ETallasP, String> {

    /**
     * Find all ETallasP records by escala
     */
    List<ETallasP> findByEscalaAndLugar(String escala, Integer lugar);
}
