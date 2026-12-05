package com.marynails.agenda.dominio;

import java.time.LocalDate;
import java.util.List;

/** Puerto: devuelve las citas de una fecha (todas, en cualquier estado); lista vacia si no hay. */
public interface AgendaDelDia {
    List<Ocupacion> del(LocalDate fecha);

    /** Reserva la fecha hasta que termine la transaccion actual; una agenda en memoria no lo necesita. */
    default void bloquear(LocalDate fecha) {}
}
