package com.marynails.agenda.dominio;

/** Lo que el dominio necesita saber de una cita ya guardada. */
public record Ocupacion(Long citaId, String clienta, String estado, Horario horario, int turnos) {

    public boolean activa() {
        return "PROGRAMADA".equals(estado) || "ATENDIDA".equals(estado);
    }
}
