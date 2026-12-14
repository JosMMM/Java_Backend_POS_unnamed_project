package com.jmmm.pos_project.Prestamo.domain.aggregateRoot;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.Prestamo.domain.entity.Abono;
import com.jmmm.pos_project.Prestamo.domain.entity.Prestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoCliente;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoPrestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.MetodoPagoAbono;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

// AR donde se registra un cliente con al menos un nombre y se almacenan los prestamos y abonos de cada uno
// Dentro de cada prestamo habra a su vez una lista de abonos lo que ocaciona que la informacion pueda crecer demasiado
// para ello cada que se recupere el historial de un cliente deberia cargar solo prestamos aun pendientes de pagar
// o si se decide cargar tambien los ya liquidados que no se carguen a partir de cierta antiguedad por ej: > 1 año
public class Cliente {
    private UUID id;
    private UUID idUsuarioCreado;
    private UUID idSesionCreado;
    private String numeroCliente;
    private EstadoCliente estado;
    private String nombre; 
    private String descripcion; // opcional pero si un nombre ya se repite sera necesario añadir una descripcion para no confundirlos
    private String telefono; // opcional
    private String correoElectronico; // opcional
    private boolean creditoLimitado;
    private Dinero limiteCredito; // null cuando creditoLimite = false
    private List<Prestamo> prestamos;
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion;

    // HELPERS -------------------------------------------------------------------
    // Cambiado por idVenta
    private Prestamo recuperarPrestamo(UUID idVenta){
        Prestamo prestamoExistente = this.prestamos.stream()
            .filter(i -> i.getIdVenta().equals(idVenta)).findFirst()
            .orElseThrow(() -> new ReglaDeNegocioException("PRES-08", "El id del prestamo no pertenece a ningun prestamo del cliente"));
        
            return prestamoExistente;
    }

    private boolean prestamoYaRegistrado(UUID idVenta){
        Optional<Prestamo> registrado = this.prestamos.stream()
            .filter(i -> i.getIdVenta().equals(idVenta))
            .findFirst();

        return registrado.isPresent();
    }

    private void validarModificacionPrestamo(UUID idVenta, String modifacion){
        Prestamo prestamo = recuperarPrestamo(idVenta);
        if(prestamo.getEstadoPrestamo() != EstadoPrestamo.ACTIVO) 
            throw new ReglaDeNegocioException("PRES-19", "El prestamo debe estar en ACTIVO para la modificacion " + modifacion);
    }

    private void validarModificacionCliente(String modifacion){
        if(this.estado != EstadoCliente.ACTIVO) 
            throw new ReglaDeNegocioException("PRES-21", "El cliente debe estar en ACTIVO para " + modifacion);
    }

    private Cliente(){}

    public static Cliente crear(UUID idUsuario, UUID idSesion, String numeroCliente, 
            String nombre, String descripcion, String telefono, 
            String correo, boolean creditoLimitado, Dinero limiteCredito){

        if(idUsuario == null) throw new ReglaDeNegocioException("id usuario es nulo");
        if(idSesion == null) throw new ReglaDeNegocioException("id sesion es nulo");
        if(numeroCliente == null || numeroCliente.isBlank()) throw new ReglaDeNegocioException("Numero de cliente nulo");
        if(nombre == null || nombre.isBlank()) throw new ReglaDeNegocioException("Nombre de cliente nulo");
        if(creditoLimitado && limiteCredito == null) throw new ReglaDeNegocioException("Credito limitado y el limite es nulo");
        // Reglas de negocio
        if(nombre.strip().length() < 3 || nombre.strip().length() > 100) throw new ReglaDeNegocioException("PRES-01","Nombre del cliente fuera del rango de 3 a 100 caracteres");
        if(descripcion != null && descripcion.strip().length() > 200) throw new ReglaDeNegocioException("PRES-02", "Descripcion ingresada excede los 200 caracteres");
        if((telefono != null && !telefono.isBlank()) && (!telefono.strip().matches("[0-9]+") || telefono.strip().length() < 10 || telefono.strip().length() > 15))
            throw new ReglaDeNegocioException("PRES-03", "El telefono solo puede contener 10 a 15 digitos");
        if((correo != null && !correo.isBlank()) && (!correo.strip().matches("^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,63}$")
            || correo.strip().length() > 200)) throw new ReglaDeNegocioException("PRES-04", "Correo electronico proporcionado no valido");
        if(creditoLimitado && limiteCredito.esMenorOIgualQue(Dinero.CERO)) 
            throw new ReglaDeNegocioException("PRES-05", "Limite de credito cero o negativo");
    
        Cliente nuevoCliente = new Cliente();
        nuevoCliente.id = UUID.randomUUID();
        nuevoCliente.idUsuarioCreado = idUsuario;
        nuevoCliente.idSesionCreado = idSesion;
        nuevoCliente.numeroCliente = numeroCliente.strip();
        nuevoCliente.estado = EstadoCliente.ACTIVO;
        nuevoCliente.nombre = nombre.strip();
        nuevoCliente.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.strip();
        nuevoCliente.telefono = (telefono == null || telefono.isBlank()) ? null : telefono.strip();
        nuevoCliente.correoElectronico = (correo == null || correo.isBlank()) ? null : correo.strip();
        nuevoCliente.creditoLimitado = creditoLimitado;
        nuevoCliente.limiteCredito = (creditoLimitado) ? limiteCredito : null;
        nuevoCliente.prestamos = new ArrayList<Prestamo>(1);
        nuevoCliente.fechaCreado = LocalDateTime.now();
        nuevoCliente.fechaUltimaModificacion = LocalDateTime.now();

        return nuevoCliente;
    }

    public void actualizarNombre(String nuevoNombre){
        validarModificacionCliente("actualizar el nombre");
        if(nuevoNombre == null || nuevoNombre.isBlank()) throw new ReglaDeNegocioException("PRES-01", "Nombre nulo");
        if(nuevoNombre.strip().length() < 3 || nuevoNombre.strip().length() > 100) throw new ReglaDeNegocioException("PRES-01","Nombre del cliente fuera del rango de 3 a 100 caracteres");
        
        this.nombre = nuevoNombre.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarDescripcion(String nuevaDescripcion){
        validarModificacionCliente("actualizar la descripcion");
        if(nuevaDescripcion != null && nuevaDescripcion.strip().length() > 200) throw new ReglaDeNegocioException("PRES-02", "Descripcion ingresada excede los 200 caracteres");
        
        this.descripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? null : nuevaDescripcion.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarTelefono(String nuevoTelefono){
        validarModificacionCliente("actualizar telefono");
        if(nuevoTelefono != null && (!nuevoTelefono.strip().matches("[0-9]+") || nuevoTelefono.strip().length() < 10 || nuevoTelefono.strip().length() > 15))
            throw new ReglaDeNegocioException("PRES-03", "El telefono solo puede contener 10 a 15 digitos");
        this.telefono = (nuevoTelefono == null || nuevoTelefono.isBlank()) ? null : nuevoTelefono.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    } 

    public void actualizarCorreoElectronico(String nuevoCorreo){
        validarModificacionCliente("actualizar correo electronico");
        if(nuevoCorreo != null && (!nuevoCorreo.strip().matches("^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,63}$")
            || nuevoCorreo.strip().length() > 200)) throw new ReglaDeNegocioException("PRES-04", "Correo electronico proporcionado no valido");
        this.correoElectronico = (nuevoCorreo == null || nuevoCorreo.isBlank()) ? null : nuevoCorreo.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public void actualizarLimiteCredito(boolean limitado, Dinero nuevoLimite){
        // PRES-05,06, exigir nuevoLimite nulo si limitado = false
        validarModificacionCliente("actualizar limite de credito");
        if(limitado && nuevoLimite == null) throw new ReglaDeNegocioException("Credito limitado y el limite es nulo");
        if(!limitado && nuevoLimite != null) throw new ReglaDeNegocioException("Credito no limitado y se ingreso un limite");
        if(limitado){
            if(nuevoLimite.esMenorOIgualQue(Dinero.CERO)) 
                throw new ReglaDeNegocioException("PRES-05", "Limite de credito cero o negativo");
            if(nuevoLimite.esMenorQue(obtenerTotalDeuda())) 
                throw new ReglaDeNegocioException("PRES-06", "El nuevo limite de credito es inferior a la deuda activa actual del cliente");
        }
        this.creditoLimitado = limitado;
        this.limiteCredito = (limitado) ? nuevoLimite : null;
        this.fechaUltimaModificacion = LocalDateTime.now();        
    }

    public Prestamo registrarPrestamo(UUID idVenta, Dinero montoDeuda){
        // PRES-07,21,22 + el prestamo (por id venta) no este registrado ya en este cliente
        if(idVenta == null) throw new ReglaDeNegocioException("Id de venta nulo");
        if(montoDeuda == null) throw new ReglaDeNegocioException("Monto de la deuda nulo");

        if(montoDeuda.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("PRES-07","El monto de la deuda es negativo o cero");
        validarModificacionCliente("registrar un prestamo");
        if(prestamoYaRegistrado(idVenta)) throw new ReglaDeNegocioException("PRES-30", "Esta venta ya esta registrada como prestamo del cliente");
        if(this.creditoLimitado && this.limiteCredito.esMenorQue(montoDeuda.sumar(obtenerTotalDeuda()))) 
            throw new ReglaDeNegocioException("PRES-22", "Se excede el limite de credito con este nuevo prestamo");

        Prestamo nuevoPrestamo = Prestamo.crear(idVenta, montoDeuda);
        prestamos.add(nuevoPrestamo);
        this.fechaUltimaModificacion = LocalDateTime.now();

        return nuevoPrestamo;
    }

    public Dinero actualizarMontoDePrestamo(UUID idVenta, Dinero nuevoMonto){
        // PRES-07,08,09,18,19 (algunos ya se cumplen desde Prestamo)
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        if(nuevoMonto == null) throw new ReglaDeNegocioException("Monto de la deuda nulo");
        validarModificacionCliente("actualizar el monto de un prestamo");
        Prestamo prestamo = recuperarPrestamo(idVenta);
        // Si es que ya se liquida la venta con la reduccion
        Dinero cambio = prestamo.actualizarMontoDeuda(nuevoMonto);
        this.fechaUltimaModificacion = LocalDateTime.now();

        return cambio;
    }

    public Dinero registrarAbono(UUID idUsuario, UUID idSesion, UUID idVenta, 
        Dinero montoPagado, MetodoPagoAbono metodoPago, String codigoTransferencia){
        if(idUsuario == null) throw new ReglaDeNegocioException("id usuario es nulo");
        if(idSesion == null) throw new ReglaDeNegocioException("id sesion es nulo");
        if(idVenta == null) throw new ReglaDeNegocioException("id de prestamo es nulo");
        if(montoPagado == null) throw new ReglaDeNegocioException("Monto pagado es nulo");
        if(metodoPago == null) throw new ReglaDeNegocioException("Metodo de pago es nulo");
        if(metodoPago == MetodoPagoAbono.EFECTIVO && !(codigoTransferencia == null || codigoTransferencia.isBlank()))
            throw new ReglaDeNegocioException("Codigo de transferencia ingresado en un abono pagado con efectivo");
        if(metodoPago == MetodoPagoAbono.TRANSFERENCIA && (codigoTransferencia == null || codigoTransferencia.isBlank())) 
            throw new ReglaDeNegocioException("Se requiere un codigo para el abono pagado por transferencia");

            // PRES-07,08,11,12,13,19,21
        validarModificacionCliente("registrar un abono");
        if(metodoPago == MetodoPagoAbono.TRANSFERENCIA && codigoTransferencia.strip().length() > 34) throw new ReglaDeNegocioException("PRES-11","Codigo de referencia excede 34 caracteres");
        if(montoPagado.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("PRES-13", "El monto a pagar es menor o igual a cero");
        validarModificacionPrestamo(idVenta, "registrar un abono");
        
        Prestamo prestamo = recuperarPrestamo(idVenta);
        if(metodoPago == MetodoPagoAbono.TRANSFERENCIA && montoPagado.esMayorQue(prestamo.obtenerMontoDeudaPendiente())) throw new ReglaDeNegocioException("PRES-12", "El monto pagado por transferencia excede el monto pendiente de la deuda");
        Abono nuevoAbono = Abono.crear(idUsuario, idSesion, montoPagado, metodoPago, codigoTransferencia);

        Dinero cambio = prestamo.agregarAbono(nuevoAbono);
        this.fechaUltimaModificacion = LocalDateTime.now();
        return cambio;
    }

    public void actualizarCodigoTransferenciaDeAbono(UUID idVenta, UUID idAbono, String nuevoCodigo){
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        if(idAbono == null) throw new ReglaDeNegocioException("Id de abono nulo");
        if(nuevoCodigo == null || nuevoCodigo.isBlank()) throw new ReglaDeNegocioException("Codigo dde referencia vacio");
        
        validarModificacionCliente("actualizar el codigo de transferencia sobre un abono");
        validarModificacionPrestamo(idVenta, "actualizar el codigo de transferencia sobre un abono");
        // PRES-19,20
        recuperarPrestamo(idVenta).recuperarAbono(idAbono).actualizarCodigoTransferencia(nuevoCodigo);
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public Dinero cancelarAbono(UUID idVenta, UUID idAbono, String razon){
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        if(idAbono == null) throw new ReglaDeNegocioException("Id de abono nulo");
        if(razon != null && razon.strip().length() > 200) throw new ReglaDeNegocioException("PRES-14","La razon de cancelacion excede los 200 caracteres");
        
        validarModificacionCliente("cancelar un abono");
        validarModificacionPrestamo(idVenta, "cancelar un abono");
        // PRES-14, 15
        String r = (razon == null || razon.isBlank()) ? null : razon.strip();
        Dinero reembolso = recuperarPrestamo(idVenta).recuperarAbono(idAbono).cancelarAbono(r);
        this.fechaUltimaModificacion = LocalDateTime.now();
        return reembolso;
    }
    // monto total abonado que ya no se toma en cuenta
    public Dinero  cancelarPrestamo(UUID idVenta, String razon) {
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        if(razon != null && razon.strip().length() > 200) throw new ReglaDeNegocioException("PRES-14","La razon de cancelacion excede los 200 caracteres");
        // PRES-08,14,16,19
        Prestamo prestamo = recuperarPrestamo(idVenta);
        if(prestamo.getEstadoPrestamo() == EstadoPrestamo.CANCELADO) throw new ReglaDeNegocioException("El prestamo ya estaba cancelado");
        
        Dinero reembolso = prestamo.registrarCancelacion(razon);
        this.fechaUltimaModificacion = LocalDateTime.now();
        return reembolso; 
    }

    public Dinero obtenerEfectivoNetoDePrestamo(UUID idVenta){
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        // PRES-08
        return recuperarPrestamo(idVenta).obtenerEfectivoNeto();
    }

    public Dinero obtenerTotalAbonadoDePrestamo(UUID idVenta){
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        // PRES-08, devolver 0 si el prestamo se cancelo
        return recuperarPrestamo(idVenta).obtenerTotalAbonado();
        
    }

    public Dinero obtenerMontoPendienteDePrestamo(UUID idVenta){
        if(idVenta == null) throw new ReglaDeNegocioException("Id de prestamo nulo");
        // PRES-08, devolver 0 si el prestamo no esta activo
        return recuperarPrestamo(idVenta).obtenerMontoDeudaPendiente();
    }

    // MONRTO DE DEUDA ACTIVA
    public Dinero obtenerTotalDeuda(){
        Dinero total = prestamos.stream()
            .filter(p -> p.getEstadoPrestamo() == EstadoPrestamo.ACTIVO)
            .map(Prestamo::obtenerMontoDeudaPendiente)
            .reduce(Dinero.CERO, Dinero::sumar);
        
        return total;
    }

    public void desactivarCliente(){
        // PRES-17
        if(this.estado == EstadoCliente.INACTIVO) throw new ReglaDeNegocioException("El cliente ya estaba desactivado");
        if(prestamos.stream().anyMatch(p -> p.getEstadoPrestamo() == EstadoPrestamo.ACTIVO))
            throw new ReglaDeNegocioException("PRES-17", "Cliente con prestamos activos");

        this.estado = EstadoCliente.INACTIVO;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }
    // Posibilidad de cambiar el nombre si ya existe otro cliente activo con el mismo nombre o agregar una descripcion
    // para diferenciar
    public void reactivarCliente(String nuevoNombre, String nuevaDescripcion){
        // SI SE INGRESA NOMBRE Y/O DESCRIPCION: PRES-01, 02
        if(this.estado != EstadoCliente.INACTIVO) throw new ReglaDeNegocioException("El cliente no esta inactivo");
        if((nuevoNombre != null && !nuevoNombre.isBlank()) && (nuevoNombre.strip().length() < 3 || nuevoNombre.strip().length() > 100))
            throw new ReglaDeNegocioException("PRES-01","Nuevo nombre ingresado del cliente no esta en el rango de 3 a 100 caracteres");
        if(nuevaDescripcion != null && !nuevaDescripcion.isBlank() && nuevaDescripcion.strip().length() > 200)
            throw new ReglaDeNegocioException("PRES-02", "Nueva descripcion ingresada excede los 200 caracteres");
        
        this.nombre = (nuevoNombre != null && !nuevoNombre.isBlank()) ? nuevoNombre.strip() : this.nombre;
        this.descripcion = (nuevaDescripcion != null && !nuevaDescripcion.isBlank()) ? nuevaDescripcion.strip() : this.descripcion;

        this.estado = EstadoCliente.ACTIVO;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getIdUsuarioCreado() {
        return idUsuarioCreado;
    }

    public UUID getIdSesionCreado() {
        return idSesionCreado;
    }

    public String getNumeroCliente() {
        return numeroCliente;
    }

    public EstadoCliente getEstado() {
        return estado;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreoElectronico() {
        return correoElectronico;
    }

    public boolean isCreditoLimitado() {
        return creditoLimitado;
    }

    public Dinero getLimiteCredito() {
        return limiteCredito;
    }

    public List<Prestamo> getPrestamos() {
        return List.copyOf(prestamos);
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
        Cliente other = (Cliente) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }
}