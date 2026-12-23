package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.CategoriaJpaEntity;

@Component
public class CategoriaMapper {
    
    Categoria toDomain(CategoriaJpaEntity entidad){
        
        return Categoria.reconstruir(entidad.getId(), entidad.getNombre(), entidad.getDescripcion(), 
        entidad.isActivo(), entidad.getFechaCreado(), entidad.getFechaUltimaModificacion());
    }

    CategoriaJpaEntity toEntity(Categoria dominio){
       
        return new CategoriaJpaEntity(dominio.getId(), dominio.getNombre(), dominio.getDescripcion(), 
        dominio.isActivo(), dominio.getFechaCreado(), dominio.getFechaUltimaModificacion());
    }
}