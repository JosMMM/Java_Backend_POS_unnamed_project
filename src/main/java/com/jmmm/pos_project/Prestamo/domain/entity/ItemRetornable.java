package com.jmmm.pos_project.Prestamo.domain.entity;

import java.util.UUID;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

// Snapshots de los productos que son retornables
public class ItemRetornable {
    private UUID id; // tal vez deberia borrarse ya que mas afuera del AR no hay forma de obtener este id y en todo caso se utiliza el id del item (producto)
    private UUID idItem;
    private int cantidad;
    private Dinero importePorUnidadAlMomento;
    private int cantidadDevuelta;

    private ItemRetornable(){}

    static public ItemRetornable crear(UUID idItem, int cantidad, Dinero importe){
        if(idItem == null || importe == null) throw new ReglaDeNegocioException("Parametros nulos");
        ItemRetornable item = new ItemRetornable();
        item.id = UUID.randomUUID();
        item.idItem = idItem;
        item.cantidad = cantidad;
        item.importePorUnidadAlMomento = importe;
        item.cantidadDevuelta = 0;
        
        return item;
    }

    public void actualizarCantidad(int nuevaCantidad){
        this.cantidad = nuevaCantidad;
    }
    
    // Por cada item se valida las cantidades antes de registrar como devueltas para evitar
    // transacciones a medias
    public void validarItemDevuelto(Integer cantidad){
        if(cantidad == null || cantidad <= 0 || cantidad > this.cantidad)
            throw new ReglaDeNegocioException("PRES-25", "La cantidad debe ser mayor a 0 y menor o igual a la cantidad prestada");
        
    }

    // Devuelve el importe de este articulo en funcion de la cantidad que regreso el cliente al momento
    public Dinero registrarCantidadDevuelta(int cantidadDevuelta){
        this.cantidadDevuelta = cantidadDevuelta;
        return obtenerImporteDevuelto();
    }

    public Dinero obtenerImporteTotalDeItem(){
        return this.importePorUnidadAlMomento.multiplicar(cantidad);
    }

    public Dinero obtenerImporteDevuelto(){
        return this.importePorUnidadAlMomento.multiplicar((long) this.cantidadDevuelta);
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdItem() {
        return idItem;
    }

    public int getCantidad() {
        return cantidad;
    }

    public Dinero getImportePorUnidadAlMomento() {
        return importePorUnidadAlMomento;
    }

    public int getCantidadDevuelta() {
        return cantidadDevuelta;
    }
}
