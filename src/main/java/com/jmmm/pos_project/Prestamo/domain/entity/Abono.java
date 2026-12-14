package com.jmmm.pos_project.Prestamo.domain.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.jmmm.pos_project.Prestamo.domain.enumeration.MetodoPagoAbono;
import com.jmmm.pos_project.Prestamo.domain.enumeration.VigenciaAbono;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

// Un abono es un pago que cubre parcial o totalmente la deuda de un prestamo asociado a un cliente registrado en el sistema
// Tanto los abonos como los prestamos tienen ciclos de vida pero deben tener consistencia incluso con la venta que esta en otro BC
// Es decir si una venta ya se liquido no deberia poder cancelarse un abono en especifico, en todo caso si la venta se cancela
// porque se hace una devolucion completa entonces se cancela el prestamo aunque ya este liquidado y se cancelan todos los abonos
// Se puede dar que el unico que abono que cubre todo el prestamo o, el ultimo de varios, se page un excedente por lo que hay que
// dar cambio, pero para simplificar este cambio se guarda en Prestamo y si es muy necesario identificar de cual abono se origino
// el cambio entonces se obtiene del abono mas reciente (fecha) por metodo efectivo sin cancelar
public class Abono {
    private UUID id;
    private UUID idUsuarioRecibido;
    private UUID idSesionRecibido;
    private Dinero montoPagado;
    private MetodoPagoAbono metodoPago; // Solo EFECTIVO o TRANSFERENCIA
    private String codigoTransferencia;
    private LocalDateTime fechaPago;
    private VigenciaAbono vigenciaAbono;
    private String razonCancelado;

    private Abono(){}

    static public Abono crear(UUID idUsuario, UUID idSesion, Dinero montoPagado, 
        MetodoPagoAbono metodoPago, String codigoTransferencia){
        if(idUsuario == null || idSesion == null || montoPagado == null 
           || metodoPago == null) throw new ReglaDeNegocioException("Parametros obligatorios nulos");
        
        Abono abono = new Abono();
        abono.id = UUID.randomUUID();
        abono.idUsuarioRecibido = idUsuario;
        abono.idSesionRecibido = idSesion;
        abono.montoPagado = montoPagado;
        abono.metodoPago = metodoPago;
        abono.codigoTransferencia = (metodoPago == MetodoPagoAbono.TRANSFERENCIA) ? codigoTransferencia.strip() : null;
        abono.fechaPago = LocalDateTime.now();
        abono.vigenciaAbono = VigenciaAbono.ACTIVO;
        abono.razonCancelado = null;

        return abono;
    }

    public void actualizarCodigoTransferencia(String nuevoCodigoTransferencia){
        if(nuevoCodigoTransferencia == null) throw new ReglaDeNegocioException("Parametro obligatorio nulo");
        if(this.vigenciaAbono == VigenciaAbono.CANCELADO) throw new ReglaDeNegocioException("Abono cancelado");
        if(this.metodoPago != MetodoPagoAbono.TRANSFERENCIA) throw new ReglaDeNegocioException("PRES-20", "El metodo de pago no es una transferencia");
        if(nuevoCodigoTransferencia.isBlank() || nuevoCodigoTransferencia.strip().length() > 34)
            throw new ReglaDeNegocioException("PRES-11","El codigo de trasnferencia es invalido");
        this.codigoTransferencia = nuevoCodigoTransferencia.strip();
    }

    // Se regresa un monto aun si el abono fue por transferencia ya que en una situacion real al cliente se le
    // reembolsa de la caja a pesar de que el dinero todavia podria estar en la cuenta bancaria del dueño
    // de la tienda o algun encargado
    public Dinero cancelarAbono(String razon){
        if(this.vigenciaAbono == VigenciaAbono.CANCELADO) throw new ReglaDeNegocioException("El abono ya ha sido cancelado");
        this.razonCancelado = razon;
        this.vigenciaAbono = VigenciaAbono.CANCELADO;
        return this.montoPagado;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdUsuarioRecibido() {
        return idUsuarioRecibido;
    }

    public UUID getIdSesionRecibido() {
        return idSesionRecibido;
    }

    public Dinero getMontoPagado() {
        return montoPagado;
    }

    public MetodoPagoAbono getMetodoPago() {
        return metodoPago;
    }

    public String getCodigoTransferencia() {
        return codigoTransferencia;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public VigenciaAbono getVigenciaAbono() {
        return vigenciaAbono;
    }

    public String getRazonCancelado() {
        return razonCancelado;
    }
}
