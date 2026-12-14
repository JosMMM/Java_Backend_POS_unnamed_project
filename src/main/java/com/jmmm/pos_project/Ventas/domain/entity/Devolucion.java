package com.jmmm.pos_project.Ventas.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

public class Devolucion {
    private UUID id;
    private UUID idItemVenta;
    private UUID idUsuarioDevuelto;
    private UUID idSesionDevuelto;
    private Dinero precioUnitarioCobrado;
    private String razon;
    private BigDecimal cantidadDevuelta;
    private Dinero montoTotalRegresado;
    private LocalDateTime fechaDevolucion;
    
    private Devolucion(){}

    public static Devolucion crear(UUID idItemVenta, UUID idUsuarioDevuelto, UUID idSesionDevuelto,
         Dinero precioUnitarioCobrado, String razon, BigDecimal cantidadDevuelta, Dinero montoRegresado) {
        Devolucion devolucion = new Devolucion();
        devolucion.id = UUID.randomUUID(); 
        devolucion.idItemVenta = idItemVenta;
        devolucion.idUsuarioDevuelto = idUsuarioDevuelto;
        devolucion.idSesionDevuelto = idSesionDevuelto;
        devolucion.precioUnitarioCobrado = precioUnitarioCobrado;
        devolucion.razon = razon;  devolucion.cantidadDevuelta = cantidadDevuelta;
        devolucion.montoTotalRegresado = montoRegresado;  
        devolucion.fechaDevolucion = LocalDateTime.now();
        return devolucion;
    }
    /*
    public void modificarCantidad(BigDecimal nuevaCantidad){
        this.cantidadDevuelta = nuevaCantidad;
        this.montoTotalRegresado = precioUnitarioCobrado.multiplicar(nuevaCantidad);
        this.fechaDevolucion = LocalDateTime.now();
    }*/

    public UUID getIdUsuarioDevuelto() {
        return idUsuarioDevuelto;
    }

    public UUID getIdSesionDevuelto() {
        return idSesionDevuelto;
    }

    public void modificarRazon(String nuevaRazon){
        this.razon = nuevaRazon;
        // No es necesario actualizar la fecha, no hubo nada a devolver
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdItemVenta() {
        return idItemVenta;
    }

    public Dinero getPrecioUnitarioCobrado() {
        return precioUnitarioCobrado;
    }

    public String getRazon() {
        return razon;
    }

    public BigDecimal getCantidadDevuelta() {
        return cantidadDevuelta;
    }

    public Dinero getMontoTotalRegresado() {
        return montoTotalRegresado;
    }

    public LocalDateTime getFechaDevolucion() {
        return fechaDevolucion;
    }
}