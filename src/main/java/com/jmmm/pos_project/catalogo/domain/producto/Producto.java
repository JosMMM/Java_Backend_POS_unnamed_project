package com.jmmm.pos_project.catalogo.domain.producto;

import java.util.UUID;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

public class Producto {
    private UUID id; 
    private UUID idCategoria;
    private boolean activo;
    private boolean retornable; // <---------------- se tiene que remover -------------------------
    private Dinero importeRetornable;
    private String codigoBarras;
    private String nombre;
    private String descripcion;
    private Dinero precioPublico;
    private Dinero precioMayoreo;
    private List<Imagen> imagenes;
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion;


    protected  Producto(){}
    // Factory method
    public static Producto crear(UUID idCategoria, boolean retornable, Dinero importeRetornable, String codigoBarras, 
        String nombre, String descripcion, Dinero precioPublico, Dinero precioMayoreo){
            // parametros obligatorios no vacios
            if(codigoBarras == null || codigoBarras.isBlank()) throw new ReglaDeNegocioException("Codigo de barras del producto es nulo o vacio");
            if(nombre == null || nombre.isBlank()) throw new ReglaDeNegocioException("Nombre del producto es nulo o vacio");    
            if(precioPublico == null) throw new ReglaDeNegocioException("Precio al publico nulo");
            if(importeRetornable == null) throw new ReglaDeNegocioException("El monto de importe del retornable no puede ser nulo, ingresar 0.00 en su lugar");
            //Reglas de negocio
            if(nombre.strip().length() < 3 || nombre.strip().length() > 200) throw new ReglaDeNegocioException("CATA-01",
            "El nombre del producto esta fuera del rango de 3 a 200 caracteres, " + nombre.strip().length());
            if(!retornable && importeRetornable.esMayorQue(Dinero.CERO)) throw new ReglaDeNegocioException("CATA-", "Solo es puede ingresar un importe a un producto marcado como retornable");
            if(importeRetornable.esNegativo()) throw new ReglaDeNegocioException("El importe del retornable no puede ser negativo");
            if(!precioPublico.esMayorQueCero()) throw new ReglaDeNegocioException("CATA-02",
                "El precio al publico del producto es cero o negativo, "
               + precioPublico.toString());
            
            if(precioMayoreo != null && precioMayoreo.esNegativo()) throw new ReglaDeNegocioException("CATA-02",
                "El precio de mayoreo negativo, "
               + precioMayoreo.toString());

            if(descripcion != null && descripcion.strip().length() > 300) throw new ReglaDeNegocioException("CATA-07",
                "La descripcion dada del producto es mayor a 300 caracteres, "
               + descripcion.length());

            if(codigoBarras.strip().length() > 50) throw new ReglaDeNegocioException("CATA-11", 
            "Codigo de barras muy largo, " + codigoBarras.length());

        UUID productoId = UUID.randomUUID();
        Producto producto = new Producto();
        producto.id = productoId;
        producto.idCategoria = idCategoria;
        producto.activo = true;
        producto.retornable = retornable;
        producto.importeRetornable = importeRetornable;
        producto.codigoBarras = codigoBarras.strip();
        producto.nombre = nombre.strip();
        producto.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.strip();   
        producto.precioPublico = precioPublico;
        producto.precioMayoreo = precioMayoreo;
        producto.imagenes = new ArrayList<>(9);
        producto.fechaCreado = LocalDateTime.now();  
        producto.fechaUltimaModificacion = LocalDateTime.now();

        return producto;
    }
// TEMPORAL: Para los test desactualizados: FALTA EL DINERO DEL IMPORTE!!
    static Producto crear(UUID idCategoria, boolean retornable, String codigoBarras, 
        String nombre, String descripcion, Dinero precioPublico, Dinero precioMayoreo){
            // parametros obligatorios no vacios
            if(codigoBarras == null || codigoBarras.isBlank()) throw new ReglaDeNegocioException("Codigo de barras del producto es nulo o vacio");
            if(nombre == null || nombre.isBlank()) throw new ReglaDeNegocioException("Nombre del producto es nulo o vacio");    
            if(precioPublico == null) throw new ReglaDeNegocioException("Precio al publico nulo");
             //Reglas de negocio
            if(nombre.strip().length() < 3 || nombre.strip().length() > 200) throw new ReglaDeNegocioException("CATA-01",
            "El nombre del producto esta fuera del rango de 3 a 200 caracteres, " + nombre.strip().length());
            if(!precioPublico.esMayorQueCero()) throw new ReglaDeNegocioException("CATA-02",
                "El precio al publico del producto es cero o negativo, "
               + precioPublico.toString());
            
            if(precioMayoreo != null && precioMayoreo.esNegativo()) throw new ReglaDeNegocioException("CATA-02",
                "El precio de mayoreo del producto negativo, "
               + precioMayoreo.toString());

            if(descripcion != null && descripcion.strip().length() > 300) throw new ReglaDeNegocioException("CATA-07",
                "La descripcion dada del producto es mayor a 300 caracteres, "
               + descripcion.length());

            if(codigoBarras.strip().length() > 50) throw new ReglaDeNegocioException("CATA-11", 
            "Codigo de barras muy largo, " + codigoBarras.length());

        UUID productoId = UUID.randomUUID();
        Producto producto = new Producto();
        producto.id = productoId;
        producto.idCategoria = idCategoria;
        producto.activo = true;
        producto.retornable = retornable;
        producto.codigoBarras = codigoBarras.strip();
        producto.nombre = nombre.strip();
        producto.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.strip();   
        producto.precioPublico = precioPublico;
        producto.precioMayoreo = precioMayoreo;
        producto.imagenes = new ArrayList<>(9);
        producto.fechaCreado = LocalDateTime.now();  
        producto.fechaUltimaModificacion = LocalDateTime.now();

        return producto;
    }


    public void actualizarNombre(String nuevoNombre){
        if(nuevoNombre == null) throw new ReglaDeNegocioException("nuevo nombre nulo");
        nuevoNombre = nuevoNombre.strip();
        if(nuevoNombre.length() < 3 || nuevoNombre.length() > 200) throw new ReglaDeNegocioException("CATA-01",
            "El nuevo nombre esta fuera del rango de 3 a 200 caracteres, " + nuevoNombre.length());
        
        this.nombre = nuevoNombre;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarCodigoBarras(String nuevoCodigo){
        if(nuevoCodigo == null || nuevoCodigo.isBlank()) throw new ReglaDeNegocioException("Codigo de barras nulo o vacio");
        if(nuevoCodigo.strip().length() > 50) throw new ReglaDeNegocioException("CATA-11", 
        "Codigo de barras muy largo" + nuevoCodigo.length());

        this.codigoBarras = nuevoCodigo.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarDescripcion(String nuevaDescripcion){
        if(nuevaDescripcion != null){
            nuevaDescripcion = nuevaDescripcion.strip();
            if(nuevaDescripcion.length() > 300){
                throw new ReglaDeNegocioException("CATA-07",
                "La nueva descripcion excede 300 caracteres, " + nuevaDescripcion.length());
            }
        }
        this.descripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? null : nuevaDescripcion;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarPrecioPublico(Dinero nuevoPrecioPublico){
        if(nuevoPrecioPublico == null) throw new ReglaDeNegocioException("Nuevo precio unitario nulo");
        if(!nuevoPrecioPublico.esMayorQueCero()) throw new ReglaDeNegocioException("CATA-03",
        "El nuevo precio es cero o negativo, " + nuevoPrecioPublico.toString());

        this.precioPublico = nuevoPrecioPublico;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarPrecioMayoreo(Dinero nuevoPrecioMayoreo){
        if(nuevoPrecioMayoreo != null && nuevoPrecioMayoreo.esNegativo()) throw new ReglaDeNegocioException("CATA-03",
            "El nuevo precio es negativo, " + nuevoPrecioMayoreo.toString());
        
        this.precioMayoreo = nuevoPrecioMayoreo;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarCategoria(UUID nuevaIdCategoria){

        this.idCategoria = nuevaIdCategoria;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void  agregarImagen(Imagen nuevaImagen){
        if(nuevaImagen == null) throw new ReglaDeNegocioException("nueva imagen nulo");
        if(this.imagenes.size() == 9) throw new ReglaDeNegocioException("CATA-05",
        "El producto ya tiene 9 imagenes"); 
        if(this.imagenes.contains(nuevaImagen)) throw new ReglaDeNegocioException("La imagen ya esta agregada en el producto");
        
        this.imagenes.add(nuevaImagen);
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void removerImagen(int ordenImagen){
        if(ordenImagen < 0 || ordenImagen >= this.imagenes.size()) throw new ReglaDeNegocioException("CATA-06",
        "Orden fuera del rango" + ordenImagen);
        
        this.imagenes.remove(ordenImagen);
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void desactivarProducto(boolean liberarCodigoBarras){
        if(liberarCodigoBarras) this.codigoBarras = null;
        
        this.activo = false;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void activarProducto(String nuevoCodigoBarras){
        if(this.codigoBarras == null){
            if(nuevoCodigoBarras == null || nuevoCodigoBarras.isBlank()) throw new ReglaDeNegocioException("CATA-08",
            "El producto necesita un nuevo codigo de barras para activarse");
            if(nuevoCodigoBarras.strip().length() > 50) throw new ReglaDeNegocioException("CATA-11", 
            "Codigo de barras muy largo, " + nuevoCodigoBarras.length());
            
            this.codigoBarras = nuevoCodigoBarras.strip();
        }
        this.activo = true;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }
    
    public void actualizarEsRetornable(boolean nuevoEsRetornable){
        this.retornable = nuevoEsRetornable;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarImporteRetornable(Dinero nuevoImporte){
        if(nuevoImporte != null && nuevoImporte.esNegativo()) throw new ReglaDeNegocioException("CATA-","El nuevo importe es negativo");
        if(!this.retornable && nuevoImporte != null && nuevoImporte.esMayorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("CATA-","Importe a agregar en producto que no esta marcado como retornable");
        if(this.retornable && (nuevoImporte == null || nuevoImporte.esCero())) throw new ReglaDeNegocioException("CATA-","Eliminar importe de un producto que esta marcado como retornable");

        this.importeRetornable = nuevoImporte;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    // Solo para mappear de entidad a dominio
    public static Producto reconstruir(UUID id, UUID idCategoria, boolean activo, boolean retornable, 
        Dinero importeRetornable, String codigoBarras, String nombre, String descripcion, 
        Dinero precioPublico, Dinero precioMayoreo, List<Imagen> imagenes,
        LocalDateTime fechaCreado, LocalDateTime fechaUltimaModificacion){

        Producto p = new Producto();
        p.id = id; 
        p.idCategoria = idCategoria;
        p.activo = activo;
        p.retornable = retornable;
        p.importeRetornable = importeRetornable;
        p.codigoBarras = codigoBarras;
        p.nombre = nombre;
        p.descripcion = descripcion;
        p.precioPublico = precioPublico;
        p.precioMayoreo = precioMayoreo;
        p.imagenes = new ArrayList<Imagen>(imagenes); // Crea una nueva lista para no quedarse con la referencia que existe en el modelo de entidad
        p.fechaCreado = fechaCreado;
        p.fechaUltimaModificacion = fechaUltimaModificacion;

        return p;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdCategoria() {
        return idCategoria;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isRetornable() {
        return retornable;
    }

    public Dinero getImporteRetornable(){
        return importeRetornable;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Dinero getPrecioPublico() {
        return precioPublico;
    }

    public Dinero getPrecioMayoreo() {
        return precioMayoreo;
    }

    public List<Imagen> getImagenes() {
        return List.copyOf(imagenes);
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
        Producto other = (Producto) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }    
}