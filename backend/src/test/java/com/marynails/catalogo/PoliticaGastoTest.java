package com.marynails.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PoliticaGastoTest {

    @Test
    void seEligeLaPoliticaPorModo() {
        assertThat(PoliticaGasto.para("CONSUMO").gasto(2, new BigDecimal("8"))).isEqualByComparingTo("0.25");
        assertThat(PoliticaGasto.para("MANUAL").gasto(2, null)).isEqualByComparingTo("0");
    }

    /** Variante nueva: un margen de desperdicio se agrega sin tocar a InventarioService. */
    @Test
    void unaVarianteNuevaCumpleElMismoContrato() {
        PoliticaGasto conDesperdicio = (t, r) -> PoliticaGasto.POR_ARREGLO.gasto(t, r).multiply(new BigDecimal("1.10"));
        assertThat(conDesperdicio.gasto(2, new BigDecimal("8"))).isEqualByComparingTo("0.275");
    }
}
