package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jmmm.pos_project.catalogo.application.port.in.CrearProductoUseCase;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoResponse;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("api/${api.version}/productos")
@Tag(name = "Productos", description = "Endpoints para gestionar el catalogo")
public class ProductoController {
    
    private final CrearProductoUseCase productoUseCase;

    public ProductoController(CrearProductoUseCase productoUseCase){
        this.productoUseCase = productoUseCase;
    }

    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@RequestBody @Valid ProductoRequest request) {
        // TEMPORAL HASTA QUE SE IMPLEMENTE MODULO DE CUENTAS
        UUID temp = UUID.fromString("00000000-0000-0000-0000-000000000000");

        ProductoResponse response = ProductoResponse.de(productoUseCase.crearProducto(temp, temp, request.idCategoria(), 
            request.retornable(), request.importeRetornable(), request.codigoBarras(), 
            request.nombre(), request.descripcion(), request.precioPublico(), request.precioMayoreo()));

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}