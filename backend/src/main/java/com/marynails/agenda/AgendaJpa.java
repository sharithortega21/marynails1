package com.marynails.agenda;

import com.marynails.agenda.dominio.AgendaDelDia;
import com.marynails.agenda.dominio.Horario;
import com.marynails.agenda.dominio.Ocupacion;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Adaptador del puerto AgendaDelDia sobre el repositorio JPA. */
@Component
class AgendaJpa implements AgendaDelDia {

    private final CitaRepository citas;

    private final JdbcTemplate jdbc;

    AgendaJpa(CitaRepository citas, JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.citas = citas;
    }

    /** Candado de PostgreSQL por fecha: dos solicitudes del mismo dia se validan una despues de la otra. */
    @Override
    public void bloquear(LocalDate fecha) {
        jdbc.query("select pg_advisory_xact_lock(?)", (org.springframework.jdbc.core.ResultSetExtractor<Void>) rs -> null, fecha.toEpochDay());
    }

    @Override
    public List<Ocupacion> del(LocalDate fecha) {
        return citas.entre(fecha, fecha).stream().map(c -> {
            int turnos = c.turnos() == null ? 1 : Math.max(1, c.turnos());
            int min = c.duracionMin() == null ? 60 : c.duracionMin();
            return new Ocupacion(c.id(), c.cliente(), c.estado(), new Horario(c.hora(), min * turnos), turnos);
        }).toList();
    }
}
