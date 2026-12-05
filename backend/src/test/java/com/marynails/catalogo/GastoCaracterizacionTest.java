package com.marynails.catalogo;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Fija el comportamiento del descuento de insumos antes y despues de introducir Strategy. */
class GastoCaracterizacionTest {

    private Producto correr(String modo, String rendimiento, int turnos) {
        ProductoRepository productos = mock(ProductoRepository.class);
        MovimientoRepository movimientos = mock(MovimientoRepository.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        Producto p = mock(Producto.class);
        when(p.getId()).thenReturn(1L);
        when(p.getModoControl()).thenReturn(modo);
        when(p.getRendimiento()).thenReturn(new BigDecimal(rendimiento));
        when(p.getStockActual()).thenReturn(new BigDecimal("3.00"));
        when(productos.findById(1L)).thenReturn(Optional.of(p));
        when(jdbc.queryForList(any(String.class), eq(Long.class), any(Object.class))).thenReturn(List.of(1L));
        new InventarioService(productos, movimientos, jdbc).sincronizarCita(9L, 2L, turnos, true);
        return p;
    }

    @Test
    @DisplayName("CONSUMO: dos turnos con rendimiento 8 descuentan 0.25")
    void consumoPorArreglo() {
        verify(correr("CONSUMO", "8", 2)).setStockActual(new BigDecimal("2.75"));
    }

    @Test
    @DisplayName("TIEMPO: atender una cita no descuenta stock")
    void tiempoNoDescuenta() {
        verify(correr("TIEMPO", "30", 2), never()).setStockActual(any());
    }
}
