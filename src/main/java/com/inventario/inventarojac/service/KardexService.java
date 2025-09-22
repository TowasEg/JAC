package com.inventario.inventarojac.service;

import com.inventario.inventarojac.entities.Movimiento;
import com.inventario.inventarojac.entities.Producto;
import com.inventario.inventarojac.repositories.MovimientoRepository;
import com.inventario.inventarojac.repositories.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class KardexService {
    private final ProductoRepository productoRepo;
    private final MovimientoRepository movRepo;

    public KardexService(ProductoRepository productoRepo, MovimientoRepository movRepo) {
        this.productoRepo = productoRepo;
        this.movRepo = movRepo;
    }

    @Transactional
    public Movimiento registrarMovimiento(int productoId, String tipo, int cantidad,
                                          String responsable, String observacion) {
        Producto p = productoRepo.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no existe"));

        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad > 0");

        int saldoAntes = calcularSaldoActual(productoId);
        int delta = switch (tipo) {
            case "ENTRADA", "DEVOLUCION", "AJUSTE_POS" -> +cantidad;
            case "SALIDA", "AJUSTE_NEG" -> -cantidad;
            default -> throw new IllegalArgumentException("Tipo inválido");
        };
        int saldoDespues = saldoAntes + delta;

        if (tipo.equals("SALIDA") && saldoDespues < 0) {
            throw new IllegalStateException("No hay stock suficiente");
        }

        Movimiento m = new Movimiento();
        m.setProducto(p);
        m.setTipo(tipo);
        m.setCantidad(cantidad);
        m.setResponsable(responsable);
        m.setObservacion(observacion);

        return movRepo.save(m);
    }

    @Transactional(readOnly = true)
    public int calcularSaldoActual(int productoId) {
        Producto p = productoRepo.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no existe"));

        int entradas = movRepo.sumCantidadByTipos(
                productoId, List.of("ENTRADA","DEVOLUCION","AJUSTE_POS")
        );
        int salidas  = movRepo.sumCantidadByTipos(
                productoId, List.of("SALIDA","AJUSTE_NEG")
        );

        return p.getStockInicial() + entradas - salidas;
    }
}
