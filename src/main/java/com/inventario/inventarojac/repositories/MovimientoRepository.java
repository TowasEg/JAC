package com.inventario.inventarojac.repositories;

import com.inventario.inventarojac.entities.Movimiento;
import com.inventario.inventarojac.entities.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Integer> {

    @Query("SELECT COALESCE(SUM(m.cantidad),0) " +
            "FROM Movimiento m " +
            "WHERE m.producto.id = :productoId " +
            "AND m.tipo IN :tipos")
    int sumCantidadByTipos(Integer productoId, List<String> tipos);

    List<Movimiento> findProductoById(Integer productoId);

}
