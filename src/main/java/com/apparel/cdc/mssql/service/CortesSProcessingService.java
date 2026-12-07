package com.apparel.cdc.mssql.service;

import com.apparel.cdc.mssql.model.CortesS;
import com.apparel.cdc.mssql.model.CpoD;
import com.apparel.cdc.mssql.model.ETallasP;
import com.apparel.cdc.mssql.repository.CpoDRepository;
import com.apparel.cdc.mssql.repository.ETallasPRepository;
import com.apparel.cdc.odoo.service.JsonRpcException;
import com.apparel.cdc.odoo.service.OdooFenixService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.util.Map;

import static com.apparel.cdc.utils.LoggingUtils.error;
import static com.apparel.cdc.utils.LoggingUtils.info;
import static com.apparel.cdc.utils.LoggingUtils.warn;

@RequiredArgsConstructor
@Slf4j
public class CortesSProcessingService {
    private final CpoDRepository cpoDRepository;
    private final ETallasPRepository eTallasPRepository;
    private final OdooFenixService odooFenixService;

    public void processSpecificCortesSRecord(final Map<?, ?> cdcRecord) {
        info(log, "Processing specific CORTES_S record from CDC");

        // Extract the record data from CDC event
        val corte = (String) cdcRecord.get("CORTE");
        val cliente = (String) cdcRecord.get("CLIENTE");
        val cpo = (String) cdcRecord.get("CPO");
        val fpo = (String) cdcRecord.get("FPO");
        val estilo = (String) cdcRecord.get("ESTILO");
        val color = (String) cdcRecord.get("COLOR");
        val estado = (String) cdcRecord.get("ESTADO");
        val batch = (String) cdcRecord.get("BATCH");
        val sala = (String) cdcRecord.get("SALA");

        // Extract size quantities
        val xs = (Integer) cdcRecord.get("XS");
        val s = (Integer) cdcRecord.get("S");
        val m = (Integer) cdcRecord.get("M");
        val l = (Integer) cdcRecord.get("L");
        val xl = (Integer) cdcRecord.get("XL");
        val xl2 = (Integer) cdcRecord.get("XL2");
        val xl3 = (Integer) cdcRecord.get("XL3");
        val xl4 = (Integer) cdcRecord.get("XL4");
        val xl5 = (Integer) cdcRecord.get("XL5");
        val xl6 = (Integer) cdcRecord.get("XL6");
        val total = (Integer) cdcRecord.get("TOTAL");

        info(log, "Processing CORTES_S record: CORTE={}, CPO={}, ESTILO={}, COLOR={}, ESTADO={}",
                corte, cpo, estilo, color, estado);

        // Create a CortesS object from the CDC data
        val cortesS = CortesS.builder()
                .corte(corte)
                .cliente(cliente)
                .cpo(cpo)
                .fpo(fpo)
                .estilo(estilo)
                .color(color)
                .xs(xs)
                .s(s)
                .m(m)
                .l(l)
                .xl(xl)
                .xl2(xl2)
                .xl3(xl3)
                .xl4(xl4)
                .xl5(xl5)
                .xl6(xl6)
                .total(total)
                .estado(estado)
                .batch(batch)
                .sala(sala)
                .build();

        // Process this specific record
        processCortesSRecord(cortesS);
    }

    /**
     * Process a single CORTES_S record.
     */
    private void processCortesSRecord(final CortesS cortesS) {
        info(log, "Processing CORTES_S record: {}", cortesS.getCorte());

        // Get CPO_D records for this CPO, ESTILO, COLOR combination
        val cpoDList = cpoDRepository.findByCpoEstiloColor(
                cortesS.getCpo(), cortesS.getEstilo(), cortesS.getColor());

        if (cpoDList.isEmpty()) {
            warn(log, "No CPO_D records found for CPO: {}, ESTILO: {}, COLOR: {}",
                    cortesS.getCpo(), cortesS.getEstilo(), cortesS.getColor());
            return;
        }

        // Process each CPO_D record
        cpoDList.forEach(cpoD -> processCpoDRecord(cortesS, cpoD));
    }

    /**
     * Process a CPO_D record and confirm the corresponding MO in Odoo.
     */
    private void processCpoDRecord(final CortesS cortesS, final CpoD cpoD) {
        info(log, "Processing CPO_D record: CPO={}, ESTILO={}, COLOR={}",
                cpoD.getCpo(), cpoD.getEstilo(), cpoD.getColor());

        // Get the scale information
        val escala = cpoD.getEscala();
        if (escala == null || escala.isEmpty()) {
            warn(log, "No ESCALA found for CPO_D record: {}", cpoD.getCpo());
            return;
        }

        // Process each size quantity
        processSizeQuantities(cortesS, escala);
    }

    /**
     * Process size quantities and confirm MOs in Odoo.
     */
    private void processSizeQuantities(final CortesS cortesS, final String escala) {

        // Check each size column in CORTES_S and process if quantity > 0
        processSizeColumn(cortesS, cortesS.getXs(), escala, 1);
        processSizeColumn(cortesS, cortesS.getS(), escala, 2);
        processSizeColumn(cortesS, cortesS.getM(), escala, 3);
        processSizeColumn(cortesS, cortesS.getL(), escala, 4);
        processSizeColumn(cortesS, cortesS.getXl(), escala, 5);
        processSizeColumn(cortesS, cortesS.getXl2(), escala, 6);
        processSizeColumn(cortesS, cortesS.getXl3(), escala, 7);
        processSizeColumn(cortesS, cortesS.getXl4(), escala, 8);
        processSizeColumn(cortesS, cortesS.getXl5(), escala, 9);
        processSizeColumn(cortesS, cortesS.getXl6(), escala, 10);
    }

    /**
     * Process a single size column if it has quantity > 0.
     */
    private void processSizeColumn(final CortesS cortesS, final Integer quantity, final String escala, final int position) {
        if (quantity == null || quantity <= 0) {
            return; // Skip empty quantities
        }

        // Find the actual size from E_TALLAS_P based on escala and position
        val actualSize = eTallasPRepository.
                findByEscalaAndLugar(escala, position).
                stream().map(ETallasP::getTalla).
                findFirst().orElse(null);

        if (actualSize == null || actualSize.isEmpty()) {
            return;
        }

        info(log, "Mapped position {} to actual size: {}", position, actualSize);

        // Confirm the MO in Odoo
        confirmMoInOdoo(cortesS.getCpo(), cortesS.getCorte(), quantity);
    }

    /**
     * Confirm the MO in Odoo with the given reference, corte, and quantity.
     * This method switches from empty BOM to full BOM before confirming.
     */
    private void confirmMoInOdoo(String moReference, String corte, Integer quantity) {
        info(log, "Confirming MO in Odoo: reference={}, corte={}, quantity={}",
                moReference, corte, quantity);

        // Search for MOs with the given xCpo reference
        val mos = odooFenixService.searchManufacturingOrdersByXcpo(moReference);

        if (mos.isEmpty()) {
            warn(log, "No Manufacturing Orders found with xCpo: {}", moReference);
            return;
        }

        // Process each MO found
        mos.forEach(mo -> {
            info(log, "Processing MO ID: {}, Name: {}, Current State: {}",
                    mo.id(), mo.name(), mo.state());
            if ("done".equals(mo.state()) || "cancel".equals(mo.state())) {
                info(log, "MO {} is already in state: {}, skipping", mo.id(), mo.state());
                return;
            }
            try {
                // Update and confirm the MO
                odooFenixService.updateAndConfirmManufacturingOrder(mo.id(), corte, quantity.doubleValue());

                info(log, "MO {} confirmed successfully with xCorte: {} and quantity: {}",
                        mo.id(), corte, quantity);

            } catch (JsonRpcException e) {
                error(log, "Error confirming MO {} in Odoo: {}", moReference, e.getMessage(), e);
                throw new RuntimeException("Failed to confirm MO in Odoo", e);
            }
        });
    }
}