package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Table(name = "categorias")
/**
 * 
 * Contiene unicamente los campos de la Categoria con anotaciones para poder ser persistidas en la base de datos
 * @author JMMM
 */
public class CategoriaJpaEntity {

    @Id UUID id;
    @Column(name = "nombre", nullable = false) String nombre;
    @Column(name = "descripcion_categoria") String descripcion;
    @Column(name = "esta_activo") boolean activo;
    @Column(name = "fecha_creado", nullable = false) LocalDateTime fechaCreado;
    @Column(name = "fecha_ultima_modificacion", nullable = false) LocalDateTime fechaUltimaModificacion;   
}