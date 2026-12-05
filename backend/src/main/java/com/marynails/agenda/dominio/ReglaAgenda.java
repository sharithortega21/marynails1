package com.marynails.agenda.dominio;

import java.util.List;
import java.util.Optional;

/** Specification: una condicion de la agenda que explica por que no se cumple. */
@FunctionalInterface
public interface ReglaAgenda {

    Optional<String> incumplimiento(Ocupacion nueva, List<Ocupacion> delDia);

    /** Conjuncion: deben cumplirse ambas; se informa el primer incumplimiento. */
    default ReglaAgenda y(ReglaAgenda otra) {
        return (n, d) -> incumplimiento(n, d).or(() -> otra.incumplimiento(n, d));
    }

    static ReglaAgenda sinCruce() {
        return (n, d) -> d.stream()
                .filter(o -> o.activa() && !java.util.Objects.equals(o.citaId(), n.citaId()))
                .filter(o -> n.horario().seCruzaCon(o.horario()))
                .findFirst()
                .map(o -> "Se cruza con la cita de " + o.clienta() + " (" + reloj(o.horario().desde()) + " a "
                        + reloj(o.horario().hasta()) + "). Elige otra hora.");
    }

    static ReglaAgenda cupoDiario(int maximo) {
        return (n, d) -> {
            int ocupados = d.stream()
                    .filter(o -> o.activa() && !java.util.Objects.equals(o.citaId(), n.citaId()))
                    .mapToInt(Ocupacion::turnos).sum();
            if (ocupados + n.turnos() <= maximo) return Optional.empty();
            int libres = Math.max(0, maximo - ocupados);
            return Optional.of("Ese día ya tiene " + ocupados + (ocupados == 1 ? " persona" : " personas")
                    + " y el máximo es " + maximo + (libres == 0 ? ". Elige otro día." : ": solo queda cupo para " + libres + "."));
        };
    }

    private static String reloj(int minutos) {
        int h = (minutos / 60) % 24;
        int m = minutos % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + (m < 10 ? "0" : "") + m + " " + (h < 12 ? "a. m." : "p. m.");
    }
}
