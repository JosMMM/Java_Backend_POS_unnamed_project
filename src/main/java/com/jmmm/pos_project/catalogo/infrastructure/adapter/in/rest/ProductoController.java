package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import static com.jmmm.pos_project.shared.util.LogColor.AZUL;
import static com.jmmm.pos_project.shared.util.LogColor.RESET;
import static com.jmmm.pos_project.shared.util.LogColor.VERDE;

import com.jmmm.pos_project.shared.ApiErrors;;

@RestController
@RequestMapping("api/${api.version}/productos")
@Slf4j
@Tag(name = "Productos", description = "Endpoints para gestionar el catalogo")
@ApiErrors.GlobalErrorResponses // Documentacion de errores de la api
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

    // Ejemplo de documentacion de endpoints, esta informacion se visualiza a traves de open api / swagger UI
    @Operation(summary = "Crear producto", description = "Punto de entrada para crear un producto nuevo al sistema") // Informacion de lo que realiza el endpoint
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Producto creado exitosamente", headers = @Header(name = "Location", description = "URI del producto creado (ej: /api/v1/productos/{id})", schema = @Schema(type = "string", format = "uri")), content = @Content(schema = @Schema(implementation = ProductoResponse.class))) // Informacion de las respuestas que devuelve cuando se realiza con exito
    })
    // Informa los errores que pueden existir en el endpoint
    @ApiErrors.BadRequest 
    @ApiErrors.UnprocessableContent
    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@RequestBody @Valid CrearProductoRequest request) {
       
        log.info(AZUL + " PETICION PARA CREAR PRODUCTO CON EL NOMBRE " + request.nombre() + RESET); 
        ProductoResponse response = ProductoResponse.de(productoUseCase.crearProducto(temp, temp, request.idCategoria(),
            request.importeRetornable(), request.codigoBarras(), 
            request.nombre(), request.descripcion(), request.precioPublico(), request.precioMayoreo()));
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.idProducto())
            .toUri();

        log.info(VERDE + "PRODUCTO CREADO CON EL ID " + response.idProducto() + RESET); 
        return ResponseEntity.created(location).body(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizarDetalles(
        @PathVariable UUID id,
        @RequestBody @Valid ProductoPatchRequest request){

        log.info(AZUL + "PETICION PARA ACTUALIZAR DETALLES DEL PRODUCTO CON ID " + id + RESET);
        Producto productoActualizado = productoUseCase.actualizarProducto(temp, temp, id, request.nuevoNombre(), 
        request.nuevoCodigoBarras(), request.nuevaDescripcion(), request.nuevaIdCategoria(), 
        request.nuevoImporteRetornable());
        
        log.info(VERDE + "PRODUCTO " + id +  " ACTUALIZADO" + RESET);
        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("actualizar-precios/{id}")
    public ResponseEntity<ProductoResponse> actualizarPrecios(
        @PathVariable UUID id,
        @RequestBody @Valid ProductoPreciosPatchRequest request){

        log.info(AZUL + "PETICION PARA ACTUALIZAR PRECIOS DEL PRODUCTO CON ID "+ id + RESET);
        Producto productoActualizado = productoUseCase.actualizarPreciosProducto(temp, temp, id, 
            request.precioPublico(), request.precioMayoreo());

        log.info(VERDE + "PRECIOS DEL PRODUCTO " + id + " ACTUALIZADO" + RESET);
        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("desactivar/{id}")
    public ResponseEntity<ProductoResponse> desactivarProducto(
        @PathVariable UUID id,
        @RequestBody DesactivarProductoPatchRequest request){

        log.info(AZUL + "PETICION PARA DESACTIVAR PRODUCTO CON ID " + id + RESET);
        Producto productoActualizado = productoUseCase.desactivarProducto(temp, temp, id, request.liberarCodigoBarras());
        
        log.info(VERDE + "PRODUCTO " + id + " DESACTIVADO" + RESET);
        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @PatchMapping("reactivar/{id}")
    public ResponseEntity<ProductoResponse> reactivarProducto(
        @PathVariable UUID id,
        @RequestBody ReactivarProductoPatchRequest request){

        log.info(AZUL + "PETICION PARA REACTIVAR PRODUCTO CON ID " + id + RESET);
        Producto productoActualizado = productoUseCase.reactivarProducto(temp, temp, id, request.nuevoCodigoBarras());
        log.info(VERDE + "PRODUCTO " + id + " ACTIVADO" + RESET);
        return ResponseEntity.ok().body(ProductoResponse.de(productoActualizado));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<ProductoResponse> obtener(@PathVariable UUID id) {

        log.info(AZUL + "PETICION PARA BUSCAR PRODUCTO CON ID " + id + RESET);
        ProductoResponse response = ProductoResponse.de(consultasUseCase.obtenerProducto(id));
        log.info(VERDE + "PRODUCTO " + id + " ENCONTRADO" + RESET);
        return ResponseEntity.ok().body(response);
    }
    
    @GetMapping("/codigo-de-barras/{codigo}")
    public ResponseEntity<ProductoResponse> buscarPorCodigo(@PathVariable String codigo) {

        log.info(AZUL + "PETICION PARA BUSCAR PRODUCTO CON CODIGO DE BARRAS " + codigo + RESET);
        ProductoResponse response = ProductoResponse.de(consultasUseCase.buscarProductoPorCodigoBarras(codigo));
        log.info(VERDE + "PRODUCTO CON CODIGO DE BARRAS " + codigo + " ENCONTRADO" + RESET);
        return ResponseEntity.ok().body(response);
    }

    @GetMapping("/todos")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagna(
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        log.info(AZUL + "PETICION DE PAGINA DE RESULTADOS DE PRODUCTOS, NUMERO PAG. " + page + " TAMAÑO " + size + RESET);
        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductos(true, new SolicitudPagina(page, size));
        log.info(VERDE + "PAGINA " + page + " DE PRODUCTOS OBTENIDA" + RESET);
        return ResponseEntity.ok().body(responsePage);
    }

    @GetMapping("/todos-por-categoria/{id}")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagnaPorCategoria(
        @PathVariable UUID id,
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        log.info(AZUL + "PETICION DE PAGINA DE RESULTADOS DE PRODUCTOS CON ID DE CATEGORIA " + id + " NUMERO PAG. " + page + " TAMAÑO " + size + RESET);
        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductosPorCategoria(id, new SolicitudPagina(page, size));
        log.info(VERDE + "PAGINA " + page + " DE PRODUCTOS OBTENIDA" + RESET);
        return ResponseEntity.ok().body(responsePage);
    }

    @GetMapping("/todos-por-nombre/{nombre}")
    public ResponseEntity<ResultadoPagina<ProductoResumen>> obtenerPagnaPorNombre(
        @PathVariable String nombre,
        @RequestParam(defaultValue = PAGINA_INICIAL) @Min(value = 0) int page,
        @RequestParam(defaultValue = TAMANO) @Min(value = 1) @Max(value = MAX_TAMANO) int size) {

        log.info(AZUL + "PETICION DE PAGINA DE RESULTADOS DE PRODUCTOS CON NOMBRE " + nombre + " NUMERO PAG. " + page + " TAMAÑO " + size + RESET);
        ResultadoPagina<ProductoResumen> responsePage = consultasUseCase.obtenerPaginaDeProductosPorNombre(nombre, new SolicitudPagina(page, size));
        log.info(VERDE + "PAGINA " + page + " DE PRODUCTOS OBTENIDA" + RESET);
        return ResponseEntity.ok().body(responsePage);
    }

    @PostMapping("/liberar-codigo-de-barras/{id}")
    public ResponseEntity<ProductoResponse> liberarCodigoBarras(@PathVariable UUID id){

        log.info(AZUL + "PETICION PARA LIBERAR CODIGO DE PRODUCTO DESACTIVADO CON ID " + id + RESET);
        ProductoResponse response = ProductoResponse
        .de(productoUseCase.liberarCodigoBarrasDeProductoDesactivado(temp, temp, id)); 
        
        log.info(VERDE + "CODIGO DE BARRAS LIBERADO DE PRODUCTO " + id + RESET);
        return ResponseEntity.ok().body(response);
    }
}
/* 
    @GetMapping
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