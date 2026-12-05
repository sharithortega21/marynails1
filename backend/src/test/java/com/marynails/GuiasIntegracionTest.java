package com.marynails;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Contrato de PATCH /api/citas/{id}: exito, rechazo de negocio y estado persistido. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/mn_ci}",
        "app.demo-datos=false", "spring.jpa.show-sql=false",
        "app.inicial.mary-correo=mary@prueba.com", "app.inicial.mary-clave=Prueba12345",
        "app.inicial.admin-correo=sharith@prueba.com", "app.inicial.admin-clave=Prueba12345"})
class GuiasIntegracionTest extends ApiBase {

    private long cita(LocalDate dia, String hora) throws Exception {
        long c = nuevaClienta("Clienta Guia " + dia + " " + hora);
        var r = nuevaCita(c, servicio("Uñas tradicional dama (manos y pies)"), dia, hora);
        assertThat(r.estado()).as(r.cuerpo()).isBetween(200, 201);
        return r.json().get("id").asLong();
    }

    private String columna(long id, String col) {
        return jdbc.queryForObject("select " + col + "::text from cita where id = ?", String.class, id);
    }

    @Test
    @DisplayName("Exito: atender y cobrar queda persistido, y repetirlo no cambia el resultado")
    void atenderYCobrar() throws Exception {
        long id = cita(diaLibre(), "09:00");
        String cuerpo = "{\"estado\":\"ATENDIDA\",\"valorPagado\":1000,\"medioPago\":\"EFECTIVO\"}";
        assertThat(pedir("PATCH", "/api/citas/" + id, mary, cuerpo).estado()).isEqualTo(200);
        long antes = jdbc.queryForObject("select count(*) from movimiento where cita_id = ?", Long.class, id);
        assertThat(pedir("PATCH", "/api/citas/" + id, mary, cuerpo).estado()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from movimiento where cita_id = ?", Long.class, id)).isEqualTo(antes);
        assertThat(columna(id, "valor_pagado")).isEqualTo("1000");
    }

    @Test
    @DisplayName("Rechazo: un pago mayor que el total devuelve 400 y no cambia nada (atomicidad)")
    void pagoExcesivoNoSeGuarda() throws Exception {
        long id = cita(diaLibre(), "09:00");
        var r = pedir("PATCH", "/api/citas/" + id, mary, "{\"estado\":\"ATENDIDA\",\"valorPagado\":999999999}");
        assertThat(r.estado()).as(r.cuerpo()).isEqualTo(400);
        assertThat(columna(id, "estado")).isEqualTo("PROGRAMADA");
        assertThat(columna(id, "valor_pagado")).isEqualTo("0");
        assertThat(jdbc.queryForObject("select count(*) from movimiento where cita_id = ?", Long.class, id)).isZero();
    }

    @Test
    @DisplayName("Regresion: una cancelada no pasa a ATENDIDA si otra ocupa su hora")
    void canceladaNoSeAtiendeEncimaDeOtra() throws Exception {
        LocalDate dia = diaLibre();
        long primera = cita(dia, "09:00");
        pedir("PATCH", "/api/citas/" + primera, mary, "{\"estado\":\"CANCELADA\"}");
        cita(dia, "09:00");
        var r = pedir("PATCH", "/api/citas/" + primera, mary, "{\"estado\":\"ATENDIDA\"}");
        assertThat(r.estado()).as(r.cuerpo()).isEqualTo(400);
        assertThat(columna(primera, "estado")).isEqualTo("CANCELADA");
    }
}
