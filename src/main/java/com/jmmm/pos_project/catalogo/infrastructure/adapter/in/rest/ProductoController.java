package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.application.port.in.ConsultarProductosQuery;
import com.jmmm.pos_project.catalogo.application.port.in.GestionarProductosUseCase;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.CrearProductoRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.DesactivarProductoPatchRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoPatchRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoPreciosPatchRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoResponse;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ReactivarProductoPatchRequest;
import com.jmmm.pos_project.shared.application.ResultadoPagina;
import com.jmmm.pos_project.shared.application.SolicitudPagina;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("api/${api.version}/productos")
@Tag(name = "Productos", description = "Endpoints para gestionar el catalogo")
public class ProductoController {
    private final GestionarProductosUseCase productoUseCase;
    private final ConsultarProductosQuery consultasUseCase;
    private final UUID temp = UUID.fromString("00000000-0000-0000-0000-000000000000");  // TEMPORAL HASTA QUE SE IMPLEMENTE MODULO DE CUENTAS
    private final String PAGINA_INICIAL = "0";
    private final String TAMANO = "3";
    private final long MAX_TAMANO = 1000;

    public ProductoController(GestionarProductosUseCase productoUseCase, ConsultarProductosQuery consultasUseCase){
        this.productoUseCase = productoUseCase;
        this.consultasUseCase = consultasUseCase;
    }

    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@RequestBody @Valid CrearProductoRequest request) {
       
        ProductoResponse response = ProductoResponse.de(productoUseCase.crearProducto(temp, temp, request.idCategoria(),
            request.importeRetornable(), request.codigoBarras(), 
            request.nombre(), request.descripcion(), request.precioPublico(), request.precioMayoreo()));

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizarDetalles(
        @PathVariable UUID id,
        @RequestBody @Valid ProductoPatchRequest request){

        Producto productoActualizado = productoUseCase.actualizarProducto(temp, temp, id, request.nuevoNombre(), 
        request.nuevoCodigoBarras(), request.nuevaDescripcion(), request.nuevaIdCategoria(), 
        request.nuevoImporteRetornable());

        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("actualizar-precios/{id}")
    public ResponseEntity<ProductoResponse> actualizarPrecios(
        @PathVariable UUID id,
        @RequestBody @Valid ProductoPreciosPatchRequest request){

        Producto productoActualizado = productoUseCase.actualizarPreciosProducto(temp, temp, id, 
            request.precioPublico(), request.precioMayoreo());

        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("desactivar/{id}")
    public ResponseEntity<ProductoResponse> desactivarProducto(
        @PathVariable UUID id,
        @RequestBody DesactivarProductoPatchRequest request){

        Producto productoActualizado = productoUseCase.desactivarProducto(temp, temp, id, request.liberarCodigoBarras());

        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("reactivar/{id}")
    public ResponseEntity<ProductoResponse> reactivarProducto(
        @PathVariable UUID id,
        @RequestBody ReactivarProductoPatchRequest request){

        Producto productoActualizado = productoUseCase.reactivarProducto(temp, temp, id, request.nuevoCodigoBarras());

        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<ProductoResponse> obtener(@PathVariable UUID id) {

        ProductoResponse response = ProductoResponse.de(consultasUseCase.obtenerProducto(id));
        return ResponseEntity.ok().body(response);
    }
    
    @GetMapping("/codigo-de-barras/{codigo}")
    public ResponseEntity<ProductoResponse> buscarPorCodigo(@PathVariable String codigo) {

        ProductoResponse response = ProductoResponse.de(consultasUseCase.buscarProductoPorCodigoBarras(codigo));
        return ResponseEntity.ok().body(response);
    }

    @GetMapping("/todos")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagna(
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductos(true, new SolicitudPagina(page, size));
        return ResponseEntity.ok().body(responsePage);
    }

    @GetMapping("/todos-por-categoria/{id}")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagnaPorCategoria(
        @PathVariable UUID id,
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductosPorCategoria(id, new SolicitudPagina(page, size));
        return ResponseEntity.ok().body(responsePage);
    }

    @GetMapping("/todos-por-nombre/{nombre}")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagnaPorNombre(
        @PathVariable String nombre,
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductosPorNombre(nombre, new SolicitudPagina(page, size));
        return ResponseEntity.ok().body(responsePage);
    }

    @PostMapping("/liberar-codigo-de-barras/{id}")
    public ResponseEntity<ProductoResponse> liberarCodigoBarras(@PathVariable UUID id){

        ProductoResponse response = ProductoResponse
        .de(productoUseCase.liberarCodigoBarrasDeProductoDesactivado(temp, temp, id)); 
        
        return ResponseEntity.ok().body(response);
    }
}
/* 
    @GetMapping
    // es valido regresar ResultadoPagina<ProductoResumen>> ?
    public ResponseEntity<ResultadoPagina<ProductoResumen>> getMethodName(
    @RequestParam(defaultValue = "0") @Min(value = 0) int page,
    @RequestParam(defaultValue = "500") @Min(value = 0) @Max(value = 1000) int size, // VALOR NO DEFINITIVO
    @RequestParam(required = false) String texto,
    @RequestParam(required = false) UUID idCategoria,
    @RequestParam(required = false) Boolean acttivo
    ) 
    {
        SolicitudPagina pagina = new SolicitudPagina(page, size);

        ResultadoPagina<ProductoResumen> resultado = consultasUseCase.buscarProductos(texto, idCategoria, acttivo, pagina);

        return ResponseEntity.ok(resultado);
    }
    */