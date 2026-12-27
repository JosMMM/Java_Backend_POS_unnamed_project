package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED) // Requerido por Jpa
@Getter
@Setter
@Table(name = "productos")
/**
 * 
 * Contiene unicamente los campos del Producto con anotaciones para poder ser persistidas en la base de datos
 * @author JMMM
 */
public class ProductoJpaEntity {
    
    @Id UUID id;
    @Column(name = "id_categoria") UUID idCategoria;
    @Column(name = "esta_activo", nullable = false) boolean activo;
    @Column(name = "codigo_de_barras") String codigoBarras;
    @Column(name = "importe_por_retornable", precision = 12, scale = 2) BigDecimal importeRetornable;
    @Column(nullable = false) String nombre;
    @Column(name = "descripcion") String descripcion;
    @Column(name = "precio_al_publico", nullable = false, precision = 12, scale = 2) BigDecimal precioPublico;
    @Column(name = "precio_de_mayoreo", precision = 12, scale = 2) BigDecimal precioMayoreo;
    @ElementCollection(fetch = FetchType.EAGER) // Asi se indica que cargue todas las imagenes del repositorio a la memoria, ya que son hasta 9 imagenes no deberia ser una gran carga
    @CollectionTable( //Tabla secundaria la cual se asocia a productos con la llave foranea llamada producto_id
        name = "producto_imagenes",
        joinColumns = @JoinColumn(name = "producto_id")
    )
    @OrderColumn(name = "orden") // ordenacion automatica por Hibernate, deberia recorrer posiciones si se elimina una imagen
    List<ImagenEmbeddable> imagenes;
    @Column(name = "fecha_creacion", nullable = false) LocalDateTime fechaCreado;
    @Column(name = "fecha_ultima_modificacion", nullable = false) LocalDateTime fechaUltimaModificacion;
}