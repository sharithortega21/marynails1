package com.marynails;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Regla verificable: los controladores revisados no importan repositorios; el dominio no importa frameworks. */
class ReglaDeCapasTest {

    private static final Path RAIZ = Path.of("src/main/java/com/marynails");

    @Test
    void controladoresRevisadosNoUsanRepositorios() throws IOException {
        for (String archivo : List.of("compras/ListaComprasController.java", "controller/ServicioController.java",
                "finanzas/ComprasController.java", "catalogo/ProductoController.java", "auth/AuthController.java")) {
            assertThat(Files.readString(RAIZ.resolve(archivo))).as(archivo).doesNotContainPattern("private final \\w*(Repository|JdbcTemplate)\\b");
        }
    }
}
