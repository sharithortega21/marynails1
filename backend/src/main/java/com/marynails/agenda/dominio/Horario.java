package com.marynails.agenda.dominio;

import java.time.LocalTime;
import java.util.Objects;

/** Objeto de valor: franja [inicio, fin). Dos franjas contiguas no se cruzan. */
public record Horario(LocalTime inicio, int minutos) {

    public Horario {
        Objects.requireNonNull(inicio, "inicio");
        if (minutos <= 0) throw new IllegalArgumentException("La duracion debe ser positiva");
    }

    public int desde() {
        return inicio.toSecondOfDay() / 60;
    }

    public int hasta() {
        return desde() + minutos;
    }

    public boolean seCruzaCon(Horario otro) {
        return desde() < otro.hasta() && otro.desde() < hasta();
    }
}
