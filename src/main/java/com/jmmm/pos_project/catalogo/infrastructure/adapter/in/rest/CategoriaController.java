package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.jmmm.pos_project.catalogo.application.port.in.ConsultarCategoriasQuery;
import com.jmmm.pos_project.catalogo.application.port.in.GestionarCategoriasUseCase;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.CategoriaResponse;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ListarCategoriasRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.CategoriaRequest;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("api/${api.version}/categorias")
@Tag(name = "Categorias", description = "Endpoints para gestionar las categorias")
public class CategoriaController {
    
    private final GestionarCategoriasUseCase categoriasUseCase;
    private final ConsultarCategoriasQuery consultasQuery;
    
    private final UUID temp = UUID.fromString("00000000-0000-0000-0000-000000000000");

    public CategoriaController(GestionarCategoriasUseCase categoriasUseCase, ConsultarCategoriasQuery consultasQuery) {
        this.categoriasUseCase = categoriasUseCase;
        this.consultasQuery = consultasQuery;
    }

    @PostMapping
    public ResponseEntity<CategoriaResponse> crear(@RequestBody @Valid CategoriaRequest request){

        CategoriaResponse response = CategoriaResponse.de(categoriasUseCase.crearCategoria(temp, temp, request.nombre(),
        request.descripcion()));

        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.id())
            .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CategoriaResponse> actualizar(
        @PathVariable UUID id,
        @RequestBody @Valid CategoriaRequest request){

        CategoriaResponse response = CategoriaResponse.de(categoriasUseCase.actualizarCategoria(temp, temp, 
            id, request.nombre(), request.descripcion()));

        return ResponseEntity.ok().body(response);
    }

    @PatchMapping("/desactivar/{id}")
    public ResponseEntity<CategoriaResponse> desactivar(@PathVariable UUID id){

        CategoriaResponse response = CategoriaResponse.de(categoriasUseCase.desactivarCategoria(temp, temp, id));

        return ResponseEntity.ok().body(response);
    }

    @PatchMapping("/reactivar/{id}")
    public ResponseEntity<CategoriaResponse> reactivar(@PathVariable UUID id){

        CategoriaResponse response = CategoriaResponse.de(categoriasUseCase.reactivarCategoria(temp, temp, id));

        return ResponseEntity.ok().body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponse> obtener(@PathVariable UUID id){

        CategoriaResponse response = CategoriaResponse.de(consultasQuery.obtenerCategoria(id));
        
        return ResponseEntity.ok().body(response);
    }

    @GetMapping
    public ResponseEntity<List<CategoriaResponse>> listar(@RequestBody ListarCategoriasRequest request){

        List<CategoriaResponse> response;
        if(request.activas() == null){
           
            response = consultasQuery.listarTodasCategorias()
           .stream()
           .map(CategoriaResponse::de)
           .toList();
        }else{
           
            response = consultasQuery.listarCategorias(request.activas())
            .stream()
            .map(CategoriaResponse::de)
            .toList();
        }

        return ResponseEntity.ok().body(response);
    }
}