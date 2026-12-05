package com.marynails.catalogo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Strategy: cuanto inventario gasta una cita segun la forma de control del producto. */
public interface PoliticaGasto {

    BigDecimal gasto(int turnos, BigDecimal rendimiento);

    PoliticaGasto POR_ARREGLO = (turnos, rendimiento) -> rendimiento == null || rendimiento.signum() <= 0
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(Math.max(1, turnos)).divide(rendimiento, 2, RoundingMode.HALF_UP);

    /** TIEMPO y MANUAL no se descuentan al atender una cita. */
    PoliticaGasto SIN_GASTO_POR_CITA = (turnos, rendimiento) -> BigDecimal.ZERO;

    static PoliticaGasto para(String modoControl) {
        return "CONSUMO".equals(modoControl) ? POR_ARREGLO : SIN_GASTO_POR_CITA;
    }
}
