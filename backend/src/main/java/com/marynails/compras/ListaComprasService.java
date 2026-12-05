package com.marynails.compras;

import com.marynails.catalogo.ProductoDto;
import com.marynails.catalogo.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Caso de uso: consultar los productos que hay que comprar. */
@Service
public class ListaComprasService {

    private final ProductoRepository productos;

    public ListaComprasService(ProductoRepository productos) {
        this.productos = productos;
    }

    public List<ProductoDto> faltantes() {
        return productos.faltantes();
    }
}
