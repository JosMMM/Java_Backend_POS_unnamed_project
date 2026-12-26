package com.jmmm.pos_project.shared.domain.valueObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

public record Dinero (BigDecimal cantidad) implements Comparable<Dinero> {
    
    private static final int DECIMALES = 2;
    private static final RoundingMode TIPO_REDONDEO = RoundingMode.HALF_UP;

    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);

    public Dinero{
        Objects.requireNonNull(cantidad, "La cantidad es obligatoria");
        cantidad = cantidad.setScale(DECIMALES, TIPO_REDONDEO);
    }

    private static void validar(Object p){
        if(p == null){
            throw new ReglaDeNegocioException("Parametro nulo");
        }
    }

    //Crear una instancia dinero a partir de: BigDecimal, String, long
    public static Dinero de(BigDecimal cantidad){
        validar((Object) cantidad);
        return new Dinero(cantidad);
    }
    public static Dinero de(String cantidad){
        validar((Object) cantidad);
        return new Dinero(new BigDecimal(cantidad.strip()));
    }
    public static Dinero de(long cantidadEntero){
        return new Dinero(BigDecimal.valueOf(cantidadEntero));
    }

    public Dinero sumar(Dinero otraCantidad){
        validar((Object) cantidad);
        return new Dinero(this.cantidad.add(otraCantidad.cantidad));
    }

    public Dinero restar(Dinero otraCantidad){
        validar((Object) cantidad);
        return new Dinero(this.cantidad.subtract(otraCantidad.cantidad));
    }

    public Dinero multiplicar(BigDecimal por){
        validar((Object) por);
        return new Dinero(this.cantidad.multiply(por));
    }

    public Dinero multiplicar(long por){
        return multiplicar(BigDecimal.valueOf(por));
    }

    public Dinero porcentaje(BigDecimal cantidadEnPorcentaje){
        validar((Object) cantidadEnPorcentaje);
        return new Dinero(this.cantidad.multiply(cantidadEnPorcentaje).movePointLeft(2));
    }

    // Cantidad de un producto (granel) dado una cantidad de dinero
    public BigDecimal cantidadDadoImporte(Dinero precioUnitarioProducto, int escalaCantidadProducto){
        validar(precioUnitarioProducto);
        if(precioUnitarioProducto.esCero()){
            throw new ReglaDeNegocioException("Precio unitario del producto es cero");
        }
        return this.cantidad.divide(precioUnitarioProducto.cantidad, escalaCantidadProducto, TIPO_REDONDEO);
    }
    
    @Override public int compareTo(Dinero otraCantidad){
        validar(otraCantidad);
        return this.cantidad.compareTo(otraCantidad.cantidad);
    }

    public boolean esCero(){
        if(this.cantidad.compareTo(BigDecimal.ZERO) == 0){
            return true;
        }
        return false;
    }

    public boolean esMayorQueCero(){
        if(this.cantidad.compareTo(BigDecimal.ZERO) > 0){
            return true;
        }
        return false;
    }

    public boolean esNegativo(){
        if(this.cantidad.compareTo(BigDecimal.ZERO) < 0){
            return true;
        }
        return false;
    }

    public boolean esMayorQue(Dinero otraCantidad){
        validar(otraCantidad);
        return compareTo(otraCantidad) > 0;
    }

    public boolean esMayorOIgualQue(Dinero otraCantidad){
        validar(otraCantidad);
        return compareTo(otraCantidad) >= 0;
    }

    public boolean esMenorQue(Dinero otraCantidad){
        validar(otraCantidad);
        return compareTo(otraCantidad) < 0;
    }

    public boolean esMenorOIgualQue(Dinero otraCantidad){
        validar(otraCantidad);
        return compareTo(otraCantidad) <= 0;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((cantidad == null) ? 0 : cantidad.hashCode());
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
        Dinero other = (Dinero) obj;
        if (cantidad == null) {
            if (other.cantidad != null)
                return false;
        } else if (cantidad.compareTo(other.cantidad) != 0)
            return false;
        return true;
    }
    
}