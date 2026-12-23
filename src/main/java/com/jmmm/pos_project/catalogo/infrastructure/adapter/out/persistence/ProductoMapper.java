package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.jmmm.pos_project.catalogo.domain.producto.Imagen;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.ImagenEmbeddable;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.ProductoJpaEntity;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

// En el o los adaptadores de persistencia se utilizan las entidades tanto de dominio como persistencia (las representaciones en tablas)
// por lo que hay que convertir de uno a otro en cada metodo utilizando estos auxiliares
@Component
public class ProductoMapper {
    
    Producto toDomain(ProductoJpaEntity entidad){
        List<Imagen> imagenesDominio = entidad.getImagenes().stream()
            .map(i -> new Imagen(i.pathRelativo())).toList();

        return Producto.reconstruir(entidad.getId(), entidad.getIdCategoria(), entidad.isActivo(),
         entidad.isRetornable(), Dinero.de(entidad.getImporteRetornable()), entidad.getCodigoBarras(), 
         entidad.getNombre(), entidad.getDescripcion(), Dinero.de(entidad.getPrecioPublico()), 
         Dinero.de(entidad.getPrecioMayoreo()), imagenesDominio, entidad.getFechaCreado(), 
         entidad.getFechaUltimaModificacion());
    }

    ProductoJpaEntity toEntity(Producto dominio){
        List<ImagenEmbeddable> imagenesEmbedded = dominio.getImagenes().stream()
            .map(i -> new ImagenEmbeddable(i.pathRelativo()))
            .collect(Collectors.toCollection(ArrayList::new)); // Reune los elementos en orden de aparicion en una coleccion, crea un nuevo tipo de coleccion con toCollection, en este caso ArrayList, especificando el metodo constructor new

        BigDecimal mayoreo = (dominio.getPrecioMayoreo() == null) ? null : dominio.getPrecioMayoreo().cantidad();
        return new ProductoJpaEntity(dominio.getId(), dominio.getIdCategoria(), dominio.isActivo(),
         dominio.isRetornable(), dominio.getCodigoBarras(), dominio.getImporteRetornable().cantidad(), 
         dominio.getNombre(), dominio.getDescripcion(), dominio.getPrecioPublico().cantidad(), 
         mayoreo, imagenesEmbedded, dominio.getFechaCreado(),
         dominio.getFechaUltimaModificacion());
    }
}