package com.marynails.agenda.dominio;

import java.math.BigDecimal;

/** Objeto de valor (Domain Model): lo cobrado nunca es negativo ni mayor que precio + extra. */
public record Cobro(BigDecimal precio, BigDecimal extra, BigDecimal pagado) {

    public Cobro {
        if (precio.signum() < 0 || extra.signum() < 0 || pagado.signum() < 0) {
            throw new IllegalArgumentException("El valor no puede ser negativo");
        }
        if (pagado.compareTo(precio.add(extra)) > 0) {
            throw new IllegalArgumentException("El pago no puede ser mayor que el total");
        }
    }

    public BigDecimal saldo() {
        return precio.add(extra).subtract(pagado);
    }

    public Cobro abonar(BigDecimal valor) {
        if (valor.signum() <= 0) throw new IllegalArgumentException("El abono debe ser mayor que cero");
        return new Cobro(precio, extra, pagado.add(valor));
    }
}
