package com.marynails.compras;

import com.marynails.catalogo.ProductoDto;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lista-compras")
public class ListaComprasController {

    private final ListaComprasService servicio;

    public ListaComprasController(ListaComprasService servicio) {
        this.servicio = servicio;
    }

    /** Productos habituales o criticos cuyo stock llego al minimo. */
    @GetMapping
    public List<ProductoDto> faltantes() {
        return servicio.faltantes();
    }
}
