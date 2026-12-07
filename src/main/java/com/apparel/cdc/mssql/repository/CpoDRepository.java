package com.apparel.cdc.mssql.repository;

import com.apparel.cdc.mssql.model.CpoD;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for CpoD entity.
 * Provides access to CPO_D table data.
 */
@Repository
public interface CpoDRepository extends JpaRepository<CpoD, String> {

    /**
     * Find CpoD records by CPO, ESTILO, and COLOR
     */
    @Query("SELECT c FROM CpoD c WHERE c.cpo = :cpo AND c.estilo = :estilo AND c.color = :color")
    List<CpoD> findByCpoEstiloColor(@Param("cpo") String cpo,
                                    @Param("estilo") String estilo,
                                    @Param("color") String color);

}
