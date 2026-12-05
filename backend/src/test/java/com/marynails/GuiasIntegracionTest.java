package com.marynails;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import com.marynails.agenda.dominio.AgendaDelDia;
import com.marynails.agenda.dominio.Horario;
import com.marynails.agenda.dominio.Ocupacion;
import com.marynails.agenda.dominio.ReglaAgenda;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    AgendaDelDia agendaReal;

    @Test
    @DisplayName("Contrato del puerto: el adaptador JPA se comporta igual que la agenda en memoria")
    void adaptadorCumpleElContrato() throws Exception {
        LocalDate dia = diaLibre();
        assertThat(agendaReal.del(dia.plusYears(20))).isEmpty();
        cita(dia, "09:00");
        ReglaAgenda reglas = ReglaAgenda.sinCruce().y(ReglaAgenda.cupoDiario(6));
        assertThat(reglas.incumplimiento(nueva("10:15", 5), agendaReal.del(dia))).isEmpty();
        assertThat(reglas.incumplimiento(nueva("10:14", 1), agendaReal.del(dia))).isPresent();
        assertThat(reglas.incumplimiento(nueva("12:00", 6), agendaReal.del(dia))).isPresent();
    }

    private static Ocupacion nueva(String hora, int turnos) {
        return new Ocupacion(null, null, "PROGRAMADA", new Horario(LocalTime.parse(hora), 75), turnos);
    }

    @Test
    @DisplayName("Atomicidad: si falla la segunda linea de una compra, tampoco queda la primera")
    void compraAtomica() throws Exception {
        long a = jdbc.queryForObject("select min(id) from producto", Long.class);
        long b = jdbc.queryForObject("select max(id) from producto", Long.class);
        BigDecimal antes = stock(a);
        long compras = jdbc.queryForObject("select count(*) from compra", Long.class);
        var r = pedir("POST", "/api/compras", mary, "{\"detalles\":[{\"productoId\":" + a + ",\"cantidad\":1,\"costoUnitario\":1000},"
                + "{\"productoId\":" + b + ",\"cantidad\":1,\"costoUnitario\":1000000000000000}]}");
        assertThat(r.estado()).isGreaterThanOrEqualTo(400);
        assertThat(stock(a)).isEqualByComparingTo(antes);
        assertThat(jdbc.queryForObject("select count(*) from compra", Long.class)).isEqualTo(compras);
    }

    @Test
    @DisplayName("Concurrencia: dos solicitudes a la misma hora confirman exactamente una")
    void dosSolicitudesSimultaneas() throws Exception {
        long c = nuevaClienta("Concurrencia " + System.nanoTime());
        long s = servicio("Uñas tradicional dama (manos y pies)");
        for (int i = 0; i < 10; i++) {
            LocalDate dia = LocalDate.of(2050, 1, 1).plusDays(System.nanoTime() % 5000);
            var a = java.util.concurrent.CompletableFuture.supplyAsync(() -> estado(c, s, dia));
            var b = java.util.concurrent.CompletableFuture.supplyAsync(() -> estado(c, s, dia));
            assertThat(java.util.List.of(a.get(), b.get())).containsExactlyInAnyOrder(200, 400);
        }
    }

    private int estado(long clienta, long servicio, LocalDate dia) {
        try {
            return nuevaCita(clienta, servicio, dia, "09:00").estado();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void compraRepetidaConLaMismaClaveNoSeDuplica() throws Exception {
        long producto = jdbc.queryForObject("select min(id) from producto", Long.class);
        String cuerpo = "{\"proveedor\":\"Idem\",\"detalles\":[{\"productoId\":" + producto + ",\"cantidad\":1,\"costoUnitario\":100}]}";
        int antes = jdbc.queryForObject("select count(*) from compra", Integer.class);
        String clave = java.util.UUID.randomUUID().toString();
        var primera = conClave(cuerpo, clave);
        var segunda = conClave(cuerpo, clave);
        org.assertj.core.api.Assertions.assertThat(primera.statusCode()).isEqualTo(200);
        org.assertj.core.api.Assertions.assertThat(segunda.body()).isEqualTo(primera.body());
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("select count(*) from compra", Integer.class)).isEqualTo(antes + 1);
    }

    @Test
    void montoEnormeDaErrorClaroSinDetalles() throws Exception {
        long producto = jdbc.queryForObject("select min(id) from producto", Long.class);
        var r = pedir("POST", "/api/compras", sharith,
                "{\"detalles\":[{\"productoId\":" + producto + ",\"cantidad\":1,\"costoUnitario\":1000000000000000}]}");
        org.assertj.core.api.Assertions.assertThat(r.estado()).isEqualTo(400);
        org.assertj.core.api.Assertions.assertThat(r.cuerpo()).doesNotContainIgnoringCase("insert").doesNotContainIgnoringCase("sql");
    }

    private java.net.http.HttpResponse<String> conClave(String cuerpo, String clave) throws Exception {
        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + puerto + "/api/compras"))
                .header("Content-Type", "application/json").header("Authorization", "Bearer " + sharith)
                .header("Idempotency-Key", clave)
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(cuerpo)).build();
        return http.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
    }
}
