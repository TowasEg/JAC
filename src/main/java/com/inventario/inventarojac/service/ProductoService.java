package com.inventario.inventarojac.service;
import com.inventario.inventarojac.entities.Producto;
import com.inventario.inventarojac.repositories.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository productoRepo;

    public ProductoService(ProductoRepository productoRepo) {
        this.productoRepo = productoRepo;
    }

    @Transactional
    public Producto crearProducto(Producto p) {
        if (productoRepo.existsByCodigo(p.getCodigo())) {
            throw new IllegalArgumentException("El código ya existe");
        }
        return productoRepo.save(p);
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {
        return productoRepo.findAll();
    }
}
