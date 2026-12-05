package com.marynails;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Ayudas HTTP compartidas por las pruebas de integracion. */
abstract class ApiBase {

    @LocalServerPort
    int puerto;

    @Autowired
    JdbcTemplate jdbc;

    final HttpClient http = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().build();
    String mary;
    String sharith;

    record Respuesta(int estado, String cuerpo) {
        JsonNode json() {
            return JsonMapper.builder().build().readTree(cuerpo);
        }
    }

    @BeforeEach
    void entrar() throws Exception {
        mary = login("mary@prueba.com").json().get("token").asString();
        sharith = login("sharith@prueba.com").json().get("token").asString();
    }

    // ---------- ayudas ----------

    Respuesta login(String correo) throws Exception {
        return pedir("POST", "/api/auth/login", null, "{\"correo\":\"" + correo + "\",\"clave\":\"Prueba12345\"}");
    }

    Respuesta pedir(String metodo, String ruta, String token, String cuerpo) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(cuerpo));
        if (token != null) b.header("Authorization", "Bearer " + token);
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Respuesta(r.statusCode(), r.body());
    }

    /** Una fecha lejana y distinta para cada prueba, asi las citas nunca se cruzan entre pruebas. */
    static LocalDate diaLibre() {
        return LocalDate.of(2031, 1, 1).plusDays(ThreadLocalRandom.current().nextInt(0, 3000));
    }

    long nuevaClienta(String nombre) throws Exception {
        Respuesta r = pedir("POST", "/api/clientas", mary, "{\"nombre\":\"" + nombre + "\",\"telefono\":\"3001234567\"}");
        assertThat(r.estado()).as(r.cuerpo()).isBetween(200, 201);
        return r.json().get("id").asLong();
    }

    long servicio(String nombre) {
        return jdbc.queryForObject("select id from servicio where nombre = ?", Long.class, nombre);
    }

    long producto(String nombre) {
        return jdbc.queryForObject("select id from producto where nombre = ?", Long.class, nombre);
    }

    BigDecimal stock(long productoId) {
        return jdbc.queryForObject("select stock_actual from producto where id = ?", BigDecimal.class, productoId);
    }

    Respuesta nuevaCita(long clienta, long servicio, LocalDate fecha, String hora) throws Exception {
        return pedir("POST", "/api/citas", mary, "{\"clienteId\":" + clienta + ",\"servicioId\":" + servicio
                + ",\"fecha\":\"" + fecha + "\",\"hora\":\"" + hora + "\"}");
    }
}
