package com.jmmm.pos_project.Ventas.domain.entity;

import java.math.BigDecimal;
import java.util.UUID;

import com.jmmm.pos_project.shared.domain.enumeration.UnidadMedida;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

public class ItemVenta {
    private UUID id;
    private UUID idProducto;
    private boolean productoNoRegistrado;
    private String nombreAlMomento;
    private Dinero precioUnitarioAlMomento;
    private boolean mayoreo;
    private BigDecimal cantidad;
    private UnidadMedida medida;
    private Dinero subtotal; // precioUnitarioAlMomento * cantidad

    private ItemVenta(){}

    public static ItemVenta crear(UUID idProducto, boolean productoNoRegistrado, String nombreAlMomento, 
        Dinero precioUnitarioAlMomento, boolean mayoreo, BigDecimal cantidad, UnidadMedida medida){
        ItemVenta itemVenta = new ItemVenta();
        itemVenta.id = UUID.randomUUID();
        itemVenta.idProducto = idProducto;
        itemVenta.productoNoRegistrado = productoNoRegistrado;
        itemVenta.nombreAlMomento = nombreAlMomento;
        itemVenta.precioUnitarioAlMomento = precioUnitarioAlMomento;
        itemVenta.mayoreo = mayoreo;
        itemVenta.cantidad = cantidad;
        itemVenta.medida = medida;
        itemVenta.subtotal = precioUnitarioAlMomento.multiplicar(cantidad);
        return itemVenta;
    }

    // nueva cantidad no representa un sumando o restando respecto a la cantidad actual
    // es la cantidad absoluta que hay ahora del item en la venta
    public void modificarCantidad(BigDecimal nuevaCantidad){
        if(this.cantidad.compareTo(nuevaCantidad)== 0) throw new ReglaDeNegocioException("La nueva cantidad es la misma que la actual");
        if(nuevaCantidad.compareTo(BigDecimal.ZERO) <= 0) throw new ReglaDeNegocioException("La nueva cantidad es 0 o negativa");
        this.cantidad = nuevaCantidad;
        // Recalcular subtotal
        this.subtotal = precioUnitarioAlMomento.multiplicar(cantidad);
    }

    public void modificarEsMayoreo(boolean mayoreo, Dinero nuevoPrecioUnitario){
        if(this.mayoreo == mayoreo) throw new ReglaDeNegocioException("El flag mayoreo ya es " + this.mayoreo);
        if(nuevoPrecioUnitario.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("El nuevo precio unitario es cero o negativo");
        this.mayoreo = mayoreo;
        this.precioUnitarioAlMomento = nuevoPrecioUnitario;
        this.subtotal = precioUnitarioAlMomento.multiplicar(cantidad);
    }

    public Dinero getSubtotal(){
        return this.subtotal; // No es necesario recalcular, cuando se crea el item o se modifica la cantidad ya se calcula 
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdProducto() {
        return idProducto;
    }

    public boolean isProductoNoRegistrado() {
        return productoNoRegistrado;
    }

    public String getNombreAlMomento() {
        return nombreAlMomento;
    }

    public Dinero getPrecioUnitarioAlMomento() {
        return precioUnitarioAlMomento;
    }

    public boolean isMayoreo() {
        return mayoreo;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public UnidadMedida getMedida() {
        return medida;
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
        ItemVenta other = (ItemVenta) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }
}