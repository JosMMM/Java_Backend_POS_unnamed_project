package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

@Repository
public class CategoriaPersistenceAdapter implements CategoriaRepository {

    private final CategoriaJpaRepository jpaRepo;
    private final CategoriaMapper mapper;

    public CategoriaPersistenceAdapter(CategoriaJpaRepository jpaRepo, CategoriaMapper mapper){
        this.jpaRepo = jpaRepo;
        this.mapper = mapper;
    }

    @Override
    public Categoria guardar(Categoria categoria) {
        return mapper.toDomain(jpaRepo.save(mapper.toEntity(categoria)));
    }

    @Override
    public Optional<Categoria> buscarPorId(UUID id) {
       return jpaRepo.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existeNombre(String nombre) {
       return jpaRepo.existsByNombreIgnoreCase(nombre);
    }

    @Override
    public List<Categoria> buscarPorActivoOrdenadas(boolean activo) {
        return jpaRepo.findByActivoOrderByNombre(activo).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Categoria> buscarTodas() {
        
        return jpaRepo.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existeOtroPorNombre(String nombre, UUID idExcluir) {
       return jpaRepo.existsByNombreIgnoreCaseAndIdNot(nombre, idExcluir);
    }
}