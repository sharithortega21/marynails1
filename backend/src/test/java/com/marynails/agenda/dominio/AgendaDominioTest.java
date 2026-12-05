package com.marynails.agenda.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Dominio probado sin Spring ni base de datos, con una agenda en memoria. */
class AgendaDominioTest {

    private static Ocupacion cita(Long id, String estado, String hora, int turnos) {
        return new Ocupacion(id, "Clienta " + id, estado, new Horario(LocalTime.parse(hora), 75 * turnos), turnos);
    }

    private final AgendaDelDia memoria = f -> List.of(cita(1L, "PROGRAMADA", "09:00", 1), cita(2L, "CANCELADA", "14:00", 5));
    private final ReglaAgenda reglas = ReglaAgenda.sinCruce().y(ReglaAgenda.cupoDiario(6));

    private boolean admite(Ocupacion n) {
        return reglas.incumplimiento(n, memoria.del(LocalDate.of(2031, 1, 1))).isEmpty();
    }

    @Test
    @DisplayName("Frontera: empezar justo cuando termina la otra es valido; un minuto antes no")
    void fronteraDeCruce() {
        assertThat(admite(cita(null, "PROGRAMADA", "10:15", 1))).isTrue();
        assertThat(admite(cita(null, "PROGRAMADA", "10:14", 1))).isFalse();
    }

    @Test
    @DisplayName("Frontera de cupo: con 1 ocupado caben 5 y no 6; las canceladas no cuentan")
    void fronteraDeCupo() {
        assertThat(admite(cita(null, "PROGRAMADA", "12:00", 5))).isTrue();
        assertThat(admite(cita(null, "PROGRAMADA", "12:00", 6))).isFalse();
    }

    @Test
    void unaCitaNoSeCruzaConsigoMisma() {
        assertThat(admite(cita(1L, "ATENDIDA", "09:00", 1))).isTrue();
    }

    @Test
    void horarioInvalidoNoSeConstruye() {
        assertThatThrownBy(() -> new Horario(LocalTime.NOON, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
