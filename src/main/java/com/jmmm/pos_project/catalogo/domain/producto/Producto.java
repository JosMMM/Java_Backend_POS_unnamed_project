package com.jmmm.pos_project.catalogo.domain.producto;

import java.util.UUID;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.time.LocalDateTime;
/**
 * 
 * Aggregate root Producto modelado de acuerdo al contexto del negocio
 * @author JMMM
 */
public class Producto {
    private UUID id; 
    private UUID idCategoria; // opcional, nulo = no categoria
    private boolean activo; 
    private Dinero importeRetornable; // opcional, Dinero.cero = No es retornable
    private String codigoBarras;
    private String nombre;
    private String descripcion; // opcional, "" = No descripcion
    private Dinero precioPublico;
    private Dinero precioMayoreo; // opcional, Dinero.cero = No se vende por mayoreo
    private List<Imagen> imagenes; // Opcional de 0 a 9 imagenes
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion; // FechaCreado = FechaUltimaModificacion al crear


    protected  Producto(){}

    /**
    * Factory method para crear un nuevo producto de dominio, se validan las reglas de negocio: CATA-01, 02, 07, 09 y 11
    * @param idCategoria UUID perteneciente a una categoria existente activa
    * @param importeRetornable Monto no negativo de la clase Dinero. Si es cero equivale a que el producto no es un retornable
    * @param codigoBarras String unico no mayor a 50 caracteres que identifica en el negocio el producto
    * @param nombre String nombre del producto unico de entre 3 a 200 caracteres
    * @param descripcion String descripcion opcional del producto, no mayor a 300 caracteres. Si no hay descripcion se crea un string vacio
    * @param precioPublico Monto de Dinero mayor a cero del precio al que el producto se vende al publico
    * @param precioMayoreo Monto de Dinero no negativo del precio al que el producto se vende por mayoreo al publico. Si es cero equivale a que el producto no se vende por mayoreo
    * @return Producto valido con un id asignado y activo al momento
    */
    public static Producto crear(UUID idCategoria, Dinero importeRetornable, String codigoBarras, 
        String nombre, String descripcion, Dinero precioPublico, Dinero precioMayoreo){
            // parametros obligatorios no vacios
            if(codigoBarras == null || codigoBarras.isBlank()) throw new ReglaDeNegocioException("Codigo de barras del producto es nulo o vacio");
            if(nombre == null || nombre.isBlank()) throw new ReglaDeNegocioException("Nombre del producto es nulo o vacio");    
            if(precioPublico == null) throw new ReglaDeNegocioException("Precio al publico nulo");
            if(importeRetornable == null) throw new ReglaDeNegocioException("El monto de importe del retornable no puede ser nulo, ingresar 0.00 en su lugar");
            //Reglas de negocio
            if(nombre.strip().length() < 3 || nombre.strip().length() > 200) throw new ReglaDeNegocioException("CATA-01",
            "El nombre del producto esta fuera del rango de 3 a 200 caracteres, " + nombre.strip().length());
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

        Producto producto = new Producto();
        producto.id = UUID.randomUUID();
        producto.idCategoria = idCategoria;
        producto.activo = true;
        producto.importeRetornable = (importeRetornable == null || importeRetornable.esCero()) ? Dinero.CERO : importeRetornable;
        producto.codigoBarras = codigoBarras.strip();
        producto.nombre = nombre.strip();
        producto.descripcion = (descripcion == null || descripcion.isBlank()) ? "" : descripcion.strip();   
        producto.precioPublico = precioPublico;
        producto.precioMayoreo = (precioMayoreo == null || precioMayoreo.esCero()) ? Dinero.CERO : precioMayoreo;
        producto.imagenes = new ArrayList<>(9);
        producto.fechaCreado = LocalDateTime.now();  
        producto.fechaUltimaModificacion = LocalDateTime.now();

        return producto;
    }

    /**
     * Modifica el nombre del producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevoNombre String no nulo de 3 a 200 caracteres
     */
    public void actualizarNombre(String nuevoNombre){
        if(nuevoNombre == null) throw new ReglaDeNegocioException("nuevo nombre nulo");
        nuevoNombre = nuevoNombre.strip();
        if(nuevoNombre.length() < 3 || nuevoNombre.length() > 200) throw new ReglaDeNegocioException("CATA-01",
            "El nuevo nombre esta fuera del rango de 3 a 200 caracteres, " + nuevoNombre.length());
        
        if(nuevoNombre.compareTo(this.nombre) != 0){
            this.nombre = nuevoNombre;
            this.fechaUltimaModificacion = LocalDateTime.now();
        } 
    }

    /**
     * Modifica el codigo de barras del producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevoCodigo String que puede ser vacio o nulo no mayor a 50 caracteres
     */
    public void actualizarCodigoBarras(String nuevoCodigo){
        if(nuevoCodigo == null || nuevoCodigo.isBlank()) throw new ReglaDeNegocioException("Codigo de barras nulo o vacio");
        nuevoCodigo = nuevoCodigo.strip();
        if(nuevoCodigo.length() > 50) throw new ReglaDeNegocioException("CATA-11", 
        "Codigo de barras muy largo" + nuevoCodigo.length());

        if(this.codigoBarras == null || nuevoCodigo.compareTo(this.codigoBarras) != 0){
            this.codigoBarras = nuevoCodigo;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
        
    }

    /**
     * Agregaga, remueve o modifica descripcion del producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevaDescripcion String que puede ser nulo o vacio no mayor a 300 caracteres
     */
    public void actualizarDescripcion(String nuevaDescripcion){
        // Normalizacion de campo que puede removerse
        nuevaDescripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? "" : nuevaDescripcion.strip(); 
        if(nuevaDescripcion.length() > 300){
            throw new ReglaDeNegocioException("CATA-07",
            "La nueva descripcion excede 300 caracteres, " + nuevaDescripcion.length());
        }
        
        if(!Objects.equals(nuevaDescripcion, this.descripcion)){
            this.descripcion = nuevaDescripcion;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * Modifica precio de venta al publico del producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevoPrecioPublico Monto de Dinero mayor a cero
     */
    public void actualizarPrecioPublico(Dinero nuevoPrecioPublico){
        if(nuevoPrecioPublico == null) throw new ReglaDeNegocioException("Nuevo precio unitario nulo");
        if(!nuevoPrecioPublico.esMayorQueCero()) throw new ReglaDeNegocioException("CATA-03",
        "El nuevo precio es cero o negativo, " + nuevoPrecioPublico.toString());

        if(!Objects.equals(nuevoPrecioPublico, this.precioPublico)){
            this.precioPublico = nuevoPrecioPublico;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * Modifica precio de venta al publico por mayoreo del producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevoPrecioMayoreo Monto de Dinero no negativo. Si es cero el producto no se vende por mayoreo
     */
    public void actualizarPrecioMayoreo(Dinero nuevoPrecioMayoreo){
        if(nuevoPrecioMayoreo != null && nuevoPrecioMayoreo.esNegativo()) throw new ReglaDeNegocioException("CATA-03",
            "El nuevo precio es negativo, " + nuevoPrecioMayoreo.toString());
        
        if(!Objects.equals(nuevoPrecioMayoreo, this.precioMayoreo) && !(nuevoPrecioMayoreo == null && this.precioMayoreo.esCero())){
            this.precioMayoreo = (nuevoPrecioMayoreo == null || nuevoPrecioMayoreo.esCero()) ? Dinero.CERO : nuevoPrecioMayoreo;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * Agrega, elimina o modifica la categoria a la que pertenece el producto, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevaIdCategoria UUID de la categoria existente y activa o null para remover la categoria
     */
    public void actualizarCategoria(UUID nuevaIdCategoria){

        if(!Objects.equals(nuevaIdCategoria, this.idCategoria)){
            this.idCategoria = nuevaIdCategoria;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * Agrega imagenes al producto que seran visibles en el catalogo en la aplicacion cliente/frontend
     * @param nuevaImagen Hasta 9 Imagenes (Value Objects) que contienen el path relativo donde se almacene la imagen en el directorio del sistema
     */
    public void  agregarImagen(Imagen nuevaImagen){
        if(nuevaImagen == null) throw new ReglaDeNegocioException("nueva imagen nulo");
        if(this.imagenes.size() == 9) throw new ReglaDeNegocioException("CATA-05",
        "El producto ya tiene 9 imagenes"); 
        if(this.imagenes.contains(nuevaImagen)) throw new ReglaDeNegocioException("La imagen ya esta agregada en el producto");
        
        this.imagenes.add(nuevaImagen);
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    /**
     * Elimina una imagen del producto
     * @param ordenImagen El numero de la imagen a remover
     */
    public void removerImagen(int ordenImagen){
        if(ordenImagen < 0 || ordenImagen >= this.imagenes.size()) throw new ReglaDeNegocioException("CATA-06",
        "Orden fuera del rango" + ordenImagen);
        
        this.imagenes.remove(ordenImagen);
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    /**
     * Desactiva producto como alternativa a una eliminacion verdadera (soft delete)
     * @param liberarCodigoBarras opcion para liberar el codigo de barras y permitir su reutilizacion
     */
    public void desactivarProducto(boolean liberarCodigoBarras){
        if(liberarCodigoBarras) this.codigoBarras = null;
        
        this.activo = false;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    /**
     * Reactiva un producto para volver a cargar en el cliente/frontend y permitir su venta de nuevo
     * @param nuevoCodigoBarras Un nuevo codigo de barras si se habia liberado al desactivar
     */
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
    
    /**
     * Agrega, elimina o modifica el importe por producto retornable, actualiza fecha de ultima modificacion si realmente cambio
     * @param nuevoImporte monto de Dinero no negativo. Si es cero el producto no se marca como retornable
     */
    public void actualizarImporteRetornable(Dinero nuevoImporte){
        if(nuevoImporte != null && nuevoImporte.esNegativo()) 
            throw new ReglaDeNegocioException("CATA-","El nuevo importe es negativo");

        if(!Objects.equals(nuevoImporte, this.importeRetornable) && !(nuevoImporte == null && this.importeRetornable.esCero())){
            this.importeRetornable = (nuevoImporte == null || nuevoImporte.esCero()) ? Dinero.CERO : nuevoImporte;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * Libera el codigo de barras de un producto ya desactivado
     */
    public void liberarCodigoBarras(){

        if(this.activo) throw new ReglaDeNegocioException("No se puede liberar codigo de barras sobre producto activo");
        if(this.codigoBarras != null){
            this.codigoBarras = null;
            this.fechaUltimaModificacion = LocalDateTime.now();
        }
    }

    /**
     * USO EXCLUSIVO PARA MAPEAR DE PRODUCTO JPA ENTITY A PRODUCTO DE DOMINIO
     * @param id
     * @param idCategoria
     * @param activo
     * @param importeRetornable
     * @param codigoBarras
     * @param nombre
     * @param descripcion
     * @param precioPublico
     * @param precioMayoreo
     * @param imagenes
     * @param fechaCreado
     * @param fechaUltimaModificacion
     * @return El producto recuperado de la BD convertido a entidad de dominio
     */
    public static Producto reconstruir(UUID id, UUID idCategoria, boolean activo, 
        Dinero importeRetornable, String codigoBarras, String nombre, String descripcion, 
        Dinero precioPublico, Dinero precioMayoreo, List<Imagen> imagenes,
        LocalDateTime fechaCreado, LocalDateTime fechaUltimaModificacion){

        Producto p = new Producto();
        p.id = id; 
        p.idCategoria = idCategoria;
        p.activo = activo;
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