package com.jmmm.pos_project.catalogo.service;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.controller.dto.ProductoRequest;
import com.jmmm.pos_project.catalogo.controller.dto.ProductoResponse;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.repository.JpaRepository.ProductoJpaRepository;
/* 
@Service
public class ProductoService {
    
    @Autowired
    private ProductoJpaRepository productoRepo;

    public ProductoResponse crear(ProductoRequest request){
        if(productoRepo.findByCodigoBarras(request.codigoBarras()).isPresent())
            throw new Exception("Ya existe un producto con este codigo de barras");

        if(request.idCategoria() != null)
            if(!categoriaRepo.findById(UUID.fromString(request.idCategoria())).isPresent)
                throw new Exception("No se encontro una categoria con la id ingresada"); // Cambiar por una excepcion propia para la api

        Producto nuevoProducto = Producto.crear(null, false, null, null, null, null, null)
    
        productoRepo.save(nuevoProducto);

        return ProductoResponse.de(nuevoProducto);
    }
}
*/