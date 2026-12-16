package com.jmmm.pos_project.catalogo.domain.categoria;

import java.time.LocalDateTime;
import java.util.UUID;

import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

public class Categoria {
    private UUID id;
    private String nombre;
    private String descripcion = null;
    private boolean activo;
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion;

    private Categoria(){}

    public static Categoria crear(String nombre, String descripcion){
        if(nombre == null){
            throw new ReglaDeNegocioException("El nombre es nulo");
        }
        nombre = nombre.strip();
        if(nombre.length() < 3 || nombre.length() > 200){
            throw new ReglaDeNegocioException("CATA-09",
            "El nombre esta fuera del rango de 3 a 200 caracteres");
        }
        if(descripcion != null && descripcion.strip().length() > 300){
            throw new ReglaDeNegocioException("CATA-10",
            "La descripcion excede los 300 caracteres");
        }

        Categoria categoria = new Categoria();
        categoria.id = UUID.randomUUID();
        categoria.nombre = nombre;
        categoria.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.strip();
        categoria.activo = true;
        categoria.fechaCreado = LocalDateTime.now();  
        categoria.fechaUltimaModificacion = LocalDateTime.now();

        return categoria;
    }

    public void actualizarNombre(String nuevoNombre){
        if(nuevoNombre == null){
            throw new ReglaDeNegocioException("Parametro nulo");
        }
        nuevoNombre = nuevoNombre.strip();
        if(nuevoNombre.length() < 3 || nuevoNombre.length() > 200){
            throw new ReglaDeNegocioException("CATA-09",
            "El nuevo nombre esta fuera del rango de 3 a 200 caracteres");
        }
        this.nombre = nuevoNombre;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }
  
    public void actualizarDescripcion(String nuevaDescripcion){
        if(nuevaDescripcion != null && nuevaDescripcion.strip().length() > 300) 
            throw new ReglaDeNegocioException("CATA-10", "La nueva descripcion dada excede los 300 caracteres");
        
        this.descripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? null : nuevaDescripcion.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void desactivar(){
        this.activo = false;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void activar(){
        this.activo = true;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public static Categoria reconstruir(UUID id, String nombre, String descripcion, boolean activo,
        LocalDateTime fechaCreado, LocalDateTime fechaUltimaModificacion){
        
        Categoria c = new Categoria();
        c.id = id;
        c.nombre = nombre;
        c.descripcion = descripcion;
        c.activo = activo;
        c.fechaCreado = fechaCreado;
        c.fechaUltimaModificacion = fechaUltimaModificacion;
        
        return c;
    }

    public UUID getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean isActivo() {
        return activo;
    }

    public LocalDateTime getFechaCreado() {
        return fechaCreado;
    }

    public LocalDateTime getFechaUltimaModificacion() {
        return fechaUltimaModificacion;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Categoria other = (Categoria) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }
}