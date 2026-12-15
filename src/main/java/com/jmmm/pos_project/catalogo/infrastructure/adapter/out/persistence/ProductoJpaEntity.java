package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Imagen;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Entity
@AllArgsConstructor
@Getter
@Setter
@Table(name = "productos")
public class ProductoJpaEntity {
    
    @Id UUID id;
    @Column(name = "id_categoria") UUID idCategoria;
    @Column(name = "esta_activo", nullable = false) boolean activo;
    @Column(name = "producto_retornable", nullable = false) boolean retornable;
    @Column(name = "codigo_de_barras", nullable = false) String codigoBarras;
    @Column(name = "importe_por_retornable", scale = 2) BigDecimal importeRetornable;
    @Column(nullable = false) String nombre;
    String descripcion;
    @Column(name = "precio_al_publico", nullable = false, scale = 2) BigDecimal precioPublico;
    @Column(name = "precio_de_mayoreo", scale = 2) BigDecimal precioMayoreo;
    @ElementCollection @CollectionTable(
        name = "producto_imagenes",
        joinColumns = @JoinColumn(name = "producto_id")
    )
    @OrderColumn(name = "orden")
    ArrayList<Imagen> imagenes;
    @Column(name = "fecha_creacion", nullable = false) LocalDateTime fechaCreado;
    @Column(name = "fecha_ultima_modificacion", nullable = false) LocalDateTime fechaUltimaModificacion;

    
}


