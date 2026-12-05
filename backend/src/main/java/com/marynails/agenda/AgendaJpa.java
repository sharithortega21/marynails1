package com.marynails.agenda;

import com.marynails.agenda.dominio.AgendaDelDia;
import com.marynails.agenda.dominio.Horario;
import com.marynails.agenda.dominio.Ocupacion;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Adaptador del puerto AgendaDelDia sobre el repositorio JPA. */
@Component
class AgendaJpa implements AgendaDelDia {

    private final CitaRepository citas;

    AgendaJpa(CitaRepository citas) {
        this.citas = citas;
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
