package com.inventario.inventarojac.controller;

import com.inventario.inventarojac.entities.Movimiento;
import com.inventario.inventarojac.entities.Producto;
import com.inventario.inventarojac.repositories.MovimientoRepository;
import com.inventario.inventarojac.service.KardexService;
import com.inventario.inventarojac.service.ProductoService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.util.Callback;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Component
@Scope("prototype")
public class MainController {
    private final MovimientoRepository movimientoRepository;
    private static final String[] TIPOS_ENTRADA = {"ENTRADA", "DEVOLUCION", "DONACION", "AJUSTE_POS"};
    private static final String[] TIPOS_SALIDA = {"SALIDA", "PRESTAMO", "BAJA", "AJUSTE_NEG"};

    // Tabla de productos y sus columnas
    @FXML
    private TableView<Producto> tablaProductos;
    @FXML
    private TableColumn<Producto, String> colCodigo;
    @FXML
    private TableColumn<Producto, String> colNombre;
    @FXML
    private TableColumn<Producto, Integer> colStock;
    @FXML
    private TableColumn<Producto, String> colEstado;
    @FXML
    private TableColumn<Producto, String> colUbicacion;

    // Tabla de movimientos y sus columnas
    @FXML
    private TableView<Movimiento> tablaMovimientos;
    @FXML
    private TableColumn<Movimiento, String> colMovFecha;
    @FXML
    private TableColumn<Movimiento, String> colMovProducto;
    @FXML
    private TableColumn<Movimiento, String> colMovTipo;
    @FXML
    private TableColumn<Movimiento, Integer> colMovCantidad;
    @FXML
    private TableColumn<Movimiento, String> colMovResponsable;
    @FXML
    private TableColumn<Movimiento, String> colMovObservacion;

    // Servicios
    private final ProductoService productoService;
    private final KardexService kardexService;

    // Constructor con inyección de dependencias
    public MainController(ProductoService productoService, KardexService kardexService, MovimientoRepository movimientoRepository) {
        this.productoService = productoService;
        this.kardexService = kardexService;
        this.movimientoRepository = movimientoRepository;
    }

    @FXML
    public void initialize() {
        // Configuración de columnas de la tabla de productos
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colUbicacion.setCellValueFactory(new PropertyValueFactory<>("ubicacion"));

        // Columna calculada para el stock actual
        colStock.setCellValueFactory(cellData -> {
            int saldo = kardexService.calcularSaldoActual(cellData.getValue().getId());
            return new SimpleIntegerProperty(saldo).asObject();
        });

        // Configuración de columnas de la tabla de movimientos
        colMovFecha.setCellValueFactory(cellData -> {
            LocalDateTime fecha = cellData.getValue().getFecha();
            return new SimpleStringProperty(
                    fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            );
        });

        colMovProducto.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getProducto().getNombre()));

        colMovTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colMovCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colMovResponsable.setCellValueFactory(new PropertyValueFactory<>("responsable"));
        colMovObservacion.setCellValueFactory(new PropertyValueFactory<>("observacion"));

        // Cargar datos iniciales
        cargarProductos();
        cargarMovimientos();

    }

    private void cargarProductos() {
        tablaProductos.setItems(FXCollections.observableArrayList(
                productoService.listarProductos()
        ));
    }

    @FXML
    private void nuevoProducto() {
        // Crear diálogo para nuevo producto
        Dialog<Producto> dialog = new Dialog<>();
        dialog.setTitle("Nuevo Producto");
        dialog.setHeaderText("Ingrese los datos del nuevo producto");

        // Botones del diálogo
        ButtonType btnGuardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnGuardar, ButtonType.CANCEL);

        // Crear formulario
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField txtCodigo = new TextField();
        TextField txtNombre = new TextField();
        TextField txtUbicacion = new TextField();
        TextField txtStockInicial = new TextField();

        grid.add(new Label("Código:"), 0, 0);
        grid.add(txtCodigo, 1, 0);
        grid.add(new Label("Nombre:"), 0, 1);
        grid.add(txtNombre, 1, 1);
        grid.add(new Label("Ubicación:"), 0, 2);
        grid.add(txtUbicacion, 1, 2);
        grid.add(new Label("Stock Inicial:"), 0, 3);
        grid.add(txtStockInicial, 1, 3);

        dialog.getDialogPane().setContent(grid);

        // Convertir resultado al cerrar el diálogo
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnGuardar) {
                try {
                    Producto p = new Producto();
                    p.setCodigo(txtCodigo.getText());
                    p.setNombre(txtNombre.getText());
                    p.setUbicacion(txtUbicacion.getText());
                    p.setStockInicial(Integer.parseInt(txtStockInicial.getText()));
                    return p;
                } catch (NumberFormatException e) {
                    // Error al convertir número
                    mostrarAlerta("Error", "El stock inicial debe ser un número");
                }
            }
            return null;
        });

        // Mostrar diálogo y procesar resultado
        Optional<Producto> resultado = dialog.showAndWait();
        resultado.ifPresent(producto -> {
            try {
                productoService.crearProducto(producto);
                cargarProductos();
            } catch (Exception e) {
                mostrarAlerta("Error", e.getMessage());
            }
        });
    }

    @FXML
    private void registrarEntrada() {
        Producto producto = tablaProductos.getSelectionModel().getSelectedItem();
        if (producto == null) {
            mostrarAlerta("Advertencia", "Debe seleccionar un producto");
            return;
        }

        // Crear menú contextual
        ContextMenu menu = new ContextMenu();
        for (String tipo : TIPOS_ENTRADA) {
            MenuItem item = new MenuItem(formatearTipoMovimiento(tipo));
            item.setOnAction(e -> registrarMovimiento(tipo));
            menu.getItems().add(item);
        }

        // Mostrar menú junto al botón
        Button btnEntrada = (Button) tablaProductos.getScene().lookup("#btnEntrada");
        menu.show(btnEntrada, Side.TOP, 0, 0);
    }

    @FXML
    private void registrarSalida() {
        Producto producto = tablaProductos.getSelectionModel().getSelectedItem();
        if (producto == null) {
            mostrarAlerta("Advertencia", "Debe seleccionar un producto");
            return;
        }

        // Crear menú contextual
        ContextMenu menu = new ContextMenu();
        for (String tipo : TIPOS_SALIDA) {
            MenuItem item = new MenuItem(formatearTipoMovimiento(tipo));
            item.setOnAction(e -> registrarMovimiento(tipo));
            menu.getItems().add(item);
        }


        Button btnSalida = (Button) tablaProductos.getScene().lookup("#btnSalida");
        menu.show(btnSalida, Side.TOP, 0, 0);
    }


    private String formatearTipoMovimiento(String tipo) {
        return switch (tipo) {
            case "ENTRADA" -> "Entrada de mercancía";
            case "DEVOLUCION" -> "Devolución";
            case "DONACION" -> "Donación recibida";
            case "AJUSTE_POS" -> "Ajuste positivo";
            case "SALIDA" -> "Salida de mercancía";
            case "PRESTAMO" -> "Préstamo";
            case "BAJA" -> "Baja de inventario";
            case "AJUSTE_NEG" -> "Ajuste negativo";
            default -> tipo;
        };
    }

    private void registrarMovimiento(String tipo) {
        Producto producto = tablaProductos.getSelectionModel().getSelectedItem();

        if (producto == null) {
            mostrarAlerta("Advertencia", "Debe seleccionar un producto");
            return;
        }

        // Crear diálogo para el movimiento
        Dialog<Movimiento> dialog = new Dialog<>();
        dialog.setTitle("Registrar " + tipo);
        dialog.setHeaderText("Producto: " + producto.getNombre());

        // Botones del diálogo
        ButtonType btnGuardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnGuardar, ButtonType.CANCEL);

        // Crear formulario
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField txtCantidad = new TextField();
        TextField txtResponsable = new TextField();
        TextArea txtObservacion = new TextArea();
        txtObservacion.setPrefRowCount(3);

        grid.add(new Label("Cantidad:"), 0, 0);
        grid.add(txtCantidad, 1, 0);
        grid.add(new Label("Responsable:"), 0, 1);
        grid.add(txtResponsable, 1, 1);
        grid.add(new Label("Observación:"), 0, 2);
        grid.add(txtObservacion, 1, 2);


        dialog.getDialogPane().setContent(grid);

        // Convertir resultado al cerrar el diálogo
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnGuardar) {
                try {
                    Movimiento m = new Movimiento();
                    m.setProducto(producto);
                    m.setTipo(tipo);
                    m.setCantidad(Integer.parseInt(txtCantidad.getText()));
                    m.setResponsable(txtResponsable.getText());
                    m.setObservacion(txtObservacion.getText());
                    return m;
                } catch (NumberFormatException e) {
                    mostrarAlerta("Error", "La cantidad debe ser un número");
                }
            }
            return null;
        });

        // Mostrar diálogo y procesar resultado
        Optional<Movimiento> resultado = dialog.showAndWait();
        resultado.ifPresent(movimiento -> {
            try {
                kardexService.registrarMovimiento(
                        movimiento.getProducto().getId(),
                        movimiento.getTipo(),
                        movimiento.getCantidad(),
                        movimiento.getResponsable(),
                        movimiento.getObservacion()
                );
                // Actualizar las tablas
                cargarProductos();
                cargarMovimientos();
            } catch (Exception e) {
                mostrarAlerta("Error", e.getMessage());
            }
        });
    }

    private void cargarMovimientosProducto(Producto producto) {
        tablaMovimientos.setItems(FXCollections.observableArrayList(movimientoRepository.findProductoById(producto.getId())));

    }

    private void cargarMovimientos() {
        tablaMovimientos.setItems(FXCollections.observableArrayList(
                movimientoRepository.findAll()
        ));
    }

    private void mostrarMovimientosSeleccion() {
        Producto producto = tablaProductos.getSelectionModel().getSelectedItem();
        if (producto != null) {
            cargarMovimientosProducto(producto);
        } else {
            tablaMovimientos.setItems(FXCollections.observableArrayList());
        }
    }



    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}