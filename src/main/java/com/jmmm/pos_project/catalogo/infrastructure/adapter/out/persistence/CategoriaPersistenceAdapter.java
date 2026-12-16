package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

public class CategoriaPersistenceAdapter implements CategoriaRepository {

    private final CategoriaJpaRepository jpaRepo;
    private final CategoriaMapper mapper;

    public CategoriaPersistenceAdapter(CategoriaJpaRepository jpaRepo, CategoriaMapper mapper){
        this.jpaRepo = jpaRepo;
        this.mapper = mapper;
    }

    @Override
    public Categoria guardar(Categoria categoria) {
        // mapear categoria de dominio a categoriaJpaEntity para el argumento
        // y en direccion inversa para la respuesta
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'guardar'");
    }

    @Override
    public Optional<Categoria> buscarPorId(UUID id) {
       return jpaRepo.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existeNombre(String nombre) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existeNombre'");
    }

    @Override
    public List<Categoria> buscarActivasOrdenadas() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'buscarActivasOrdenadas'");
    }

    @Override
    public List<Categoria> buscarInactivasOrdenadas() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'buscarInactivasOrdenadas'");
    }
    
}
