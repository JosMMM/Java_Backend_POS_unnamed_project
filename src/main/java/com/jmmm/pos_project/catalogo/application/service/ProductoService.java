package com.jmmm.pos_project.catalogo.application.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.application.port.in.CrearProductoUseCase;
import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.application.port.out.PermisosCatalogo;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.application.port.out.VerificadorPermisos;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.shared.domain.valueObject.DineroMapper;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

import jakarta.transaction.Transactional;

// NOTA IMPORTANTE: AUN FALTA CREAR EXCEPTIONS ADECUADAS, ReglaDeNegocioException usada temporalmente
@Service
@Transactional
public class ProductoService implements CrearProductoUseCase {
    
    
    private final ProductoRepository productoRepo;
    private final CategoriaRepository categoriaRepo;
    private final VerificadorPermisos verificador;

    public ProductoService(ProductoRepository productoRepo, CategoriaRepository categoriaRepo, VerificadorPermisos verificador){
        this.productoRepo = productoRepo;
        this.categoriaRepo = categoriaRepo;
        this.verificador = verificador;
    }

    @Override
    public Producto crearProducto(UUID idUsuario, UUID idSesion, UUID idCategoria, boolean retornable,
        BigDecimal importeRetornable, String codigoBarras, String nombre, String descripcion,
        BigDecimal precioPublico, BigDecimal precioMayoreo){
        
        if(!verificador.autenticar(idUsuario, PermisosCatalogo.CREAR_PRODUCTO))
            throw new ReglaDeNegocioException("Accion denegada");
        
        if(idCategoria != null){
            Categoria cate = categoriaRepo.buscarPorId(idCategoria)
                .orElseThrow(() -> new ReglaDeNegocioException("No existe la categoria"));
            // Cambiar por una excepcion propia para la api
            if (!cate.isActivo()) throw new ReglaDeNegocioException("Categoria no activa");
        }
        // primero crear la entidad dominio y despues verificar unicidad para evitar que se rompa
        // si los parametros como strings no estan normalizados y no detectarian que son el mismo
        Producto nuevoProducto = Producto.crear(idCategoria, retornable, DineroMapper.toDinero(importeRetornable), 
            codigoBarras, nombre, descripcion, 
            DineroMapper.toDinero(precioPublico), DineroMapper.toDinero(precioMayoreo));

        if(productoRepo.existeCodigoBarras(nuevoProducto.getCodigoBarras())) throw new ReglaDeNegocioException("Codigo");
        if(productoRepo.existePorNombre(nuevoProducto.getNombre())) throw new ReglaDeNegocioException("nombre");
        
        return productoRepo.guardar(nuevoProducto);
    }
}