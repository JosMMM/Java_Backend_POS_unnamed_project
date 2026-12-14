package com.jmmm.pos_project.Prestamo.domain.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoPrestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.MetodoPagoAbono;
import com.jmmm.pos_project.Prestamo.domain.enumeration.VigenciaAbono;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

public class Prestamo {
    private UUID id;
    private UUID idVenta;
    private Dinero montoDeuda;
    private LocalDateTime fechaLiquidado;
    private List<Abono> abonos;
    private EstadoPrestamo estadoPrestamo;
    private String razonCancelado;
    private Dinero montoCambio;
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion;

    private Prestamo(){}

    public static Prestamo crear(UUID idVenta, Dinero montoDeuda){
        if(idVenta == null || montoDeuda == null) throw new ReglaDeNegocioException("Parametros nulos");
        Prestamo prestamo = new Prestamo();
        prestamo.id = UUID.randomUUID();
        prestamo.idVenta = idVenta;
        prestamo.montoDeuda = montoDeuda;
        prestamo.abonos = new ArrayList<>(1);
        prestamo.estadoPrestamo = EstadoPrestamo.ACTIVO;
        prestamo.razonCancelado = null;
        prestamo.montoCambio = Dinero.CERO;
        prestamo.fechaCreado = LocalDateTime.now();
        prestamo.fechaUltimaModificacion = LocalDateTime.now();

        return prestamo;
    }

    // devolver cambio si aplica
    public Dinero  actualizarMontoDeuda(Dinero nuevoMonto){
        if(nuevoMonto == null) throw new ReglaDeNegocioException("Parametro nulo");
        if(nuevoMonto.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("PRES-07", "El nuevo monto debe ser mayor a 0");
        if(nuevoMonto.esMayorOIgualQue(this.montoDeuda)) throw new ReglaDeNegocioException("PRES-09","El monto solo puede disminuir");
        if(this.estadoPrestamo != EstadoPrestamo.ACTIVO) throw new ReglaDeNegocioException("PRES-19", "El prestamo debe estar marcado como activo");
        this.fechaUltimaModificacion = LocalDateTime.now();
        this.montoDeuda = nuevoMonto;

        // Ultimo caso posible que sea extrictamente menor a la deuda actual:
        Dinero abonadoHastaElMomento = obtenerTotalAbonado();
        // No se liquida, no hay cambio
        if(nuevoMonto.esMayorQue(abonadoHastaElMomento)) return Dinero.CERO;
        // ya cubre la deuda se liquida y calcula cambio (PRES-18)
        registrarLiquidacion();
        this.montoCambio = abonadoHastaElMomento.restar(nuevoMonto);
        return this.montoCambio;
    }

    // devolver cambio si aplica
    public Dinero agregarAbono(Abono nuevoAbono){
        if(nuevoAbono == null) throw new ReglaDeNegocioException("Parametro obligatorio nulo");
        this.abonos.add(nuevoAbono);
        // Comprobacion de liquidado y cambio
        Dinero abonadoHastaElMomento = obtenerTotalAbonado();
        if(this.montoDeuda.esMayorQue(abonadoHastaElMomento)) return Dinero.CERO;
        
        this.registrarLiquidacion();
        this.montoCambio = abonadoHastaElMomento.restar(this.montoDeuda);
        return this.montoCambio;
    }

    // SOLO ABONOS ACTIVOS Y PAGADOS EN EFECTIVO
    public Dinero obtenerEfectivoNeto(){
        if(this.estadoPrestamo == EstadoPrestamo.CANCELADO) return Dinero.CERO;
        Dinero abonadoEfectivo = abonos.stream()
            .filter(a -> a.getVigenciaAbono() == VigenciaAbono.ACTIVO && a.getMetodoPago() == MetodoPagoAbono.EFECTIVO)
            .map(Abono::getMontoPagado).reduce(Dinero.CERO, Dinero::sumar);
        return abonadoEfectivo.restar(this.montoCambio);
    }

    public Dinero obtenerMontoDeudaPendiente(){
        if(this.estadoPrestamo != EstadoPrestamo.ACTIVO) return Dinero.CERO;
        // Calcular cuanto falta para liquidar = deuda - abonadoHastaElMomento
        Dinero abonadoHastaElMomento = obtenerTotalAbonado();
        return this.montoDeuda.restar(abonadoHastaElMomento);
    }

    // SOLO ABONOS ACTIVOS
    public Dinero obtenerTotalAbonado(){
        if(this.estadoPrestamo == EstadoPrestamo.CANCELADO) return Dinero.CERO;
        Dinero totalAbonado = abonos.stream()
        .filter(a -> a.getVigenciaAbono() == VigenciaAbono.ACTIVO)
        .map(Abono::getMontoPagado).reduce(Dinero.CERO, Dinero::sumar);

        return totalAbonado;
    }

    public void registrarLiquidacion(){
        this.estadoPrestamo = EstadoPrestamo.LIQUIDADO;
        this.fechaLiquidado = LocalDateTime.now();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public Dinero registrarCancelacion(String razonCancelacion){
        if(razonCancelacion != null && razonCancelacion.strip().length() > 200)
            throw new ReglaDeNegocioException("PRES-14", "La razon de cancelacion excede 200 caracteres");
        
        Dinero montoDevolucion = Dinero.CERO;
        if(abonos.size() != 0){
            for(Abono a : abonos){
                if(a.getVigenciaAbono() == VigenciaAbono.ACTIVO){
                    montoDevolucion = montoDevolucion.sumar(a.getMontoPagado());
                    a.cancelarAbono("Prestamo cancelado");
                }
            }
        }
        this.estadoPrestamo = EstadoPrestamo.CANCELADO;
        this.razonCancelado = (razonCancelacion == null || razonCancelacion.isBlank()) ? null : razonCancelacion.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
        // Se le resta el cambio si es que existe
        return montoDevolucion.restar(montoCambio);
    }

    public Abono recuperarAbono(UUID idAbono){
        Abono abono = this.abonos.stream()
            .filter(i -> i.getId().equals(idAbono)).findFirst()
            .orElseThrow(() -> new ReglaDeNegocioException("PRES-15", "El id del abono no pertenece a ningun prestamo del cliente"));
        
            return abono;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdVenta() {
        return idVenta;
    }

    public Dinero getMontoDeuda() {
        return montoDeuda;
    }

    public LocalDateTime getFechaLiquidado() {
        return fechaLiquidado;
    }

    public List<Abono> getAbonos() {
        return List.copyOf(abonos);
    }

    public EstadoPrestamo getEstadoPrestamo() {
        return estadoPrestamo;
    }

    public String getRazonCancelado() {
        return razonCancelado;
    }

    public Dinero getMontoCambio() {
        return montoCambio;
    }

    public LocalDateTime getFechaCreado() {
        return fechaCreado;
    }

    public LocalDateTime getFechaUltimaModificacion() {
        return fechaUltimaModificacion;
    }
}
