package com.marynails.agenda.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Guia 12: la misma regla como Transaction Script y como Domain Model, con los mismos casos. */
class CobroComparacionTest {

    interface Flujo {
        BigDecimal saldoTrasAbonos(int precio, int extra, int... abonos);
    }

    /** Transaction Script: un procedimiento hace todas las validaciones. */
    static final Flujo SCRIPT = (precio, extra, abonos) -> {
        if (precio < 0 || extra < 0) throw new IllegalArgumentException("negativo");
        int pagado = 0;
        for (int a : abonos) {
            if (a <= 0) throw new IllegalArgumentException("abono");
            if (pagado + a > precio + extra) throw new IllegalArgumentException("excede");
            pagado += a;
        }
        return BigDecimal.valueOf(precio + extra - pagado);
    };

    /** Domain Model: el objeto Cobro protege la invariante. */
    static final Flujo DOMINIO = (precio, extra, abonos) -> {
        Cobro c = new Cobro(BigDecimal.valueOf(precio), BigDecimal.valueOf(extra), BigDecimal.ZERO);
        for (int a : abonos) c = c.abonar(BigDecimal.valueOf(a));
        return c.saldo();
    };

    static Stream<Flujo> alternativas() {
        return List.of(SCRIPT, DOMINIO).stream();
    }

    @ParameterizedTest
    @MethodSource("alternativas")
    void pagoParcial(Flujo f) {
        assertThat(f.saldoTrasAbonos(35000, 0, 20000)).isEqualByComparingTo("15000");
    }

    @ParameterizedTest
    @MethodSource("alternativas")
    void dosAbonosCompletanConExtra(Flujo f) {
        assertThat(f.saldoTrasAbonos(35000, 5000, 20000, 20000)).isEqualByComparingTo("0");
    }

    @ParameterizedTest
    @MethodSource("alternativas")
    void unPesoDeMasSeRechaza(Flujo f) {
        assertThatThrownBy(() -> f.saldoTrasAbonos(35000, 0, 20000, 15001)).isInstanceOf(IllegalArgumentException.class);
    }
}
