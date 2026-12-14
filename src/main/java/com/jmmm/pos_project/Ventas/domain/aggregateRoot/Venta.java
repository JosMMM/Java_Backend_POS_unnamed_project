package com.jmmm.pos_project.Ventas.domain.aggregateRoot;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.Ventas.domain.entity.Devolucion;
import com.jmmm.pos_project.Ventas.domain.entity.ItemVenta;
import com.jmmm.pos_project.Ventas.domain.enumeration.EstadoVenta;
import com.jmmm.pos_project.Ventas.domain.enumeration.MetodoPago;
import com.jmmm.pos_project.shared.domain.enumeration.UnidadMedida;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

public class Venta {
    
    private UUID id;
    private UUID idUsuarioRealizado;
    private UUID idSesionRealizado;
    private String folio;
    private String titulo; // se puede usar para ventas pendientes
    private EstadoVenta estado;
    private String razonCancelado;
    private LocalDateTime fechaVentaRealizado;
    private LocalDateTime fechaUltimaModificacion;
    private MetodoPago metodoPago;
    private Dinero montoPagadoEfectivo;
    private Dinero montoPagadoTransferencia;
    private String codigoTransferencia;
    private Dinero montoCambio; // mayor claridad en historial de ventas
    private List<ItemVenta> itemsVenta;
    private List<Devolucion> itemsDevueltos;

    private Venta(){}

    // HELPERS -----------------------------------------------------------
    private void registrarModificacion(){
        // Cuando una venta esta en creacion o pendiente aun no se toma en cuenta
        // pues las acciones pueden ser de diferentes contextos en realidad
        if(!(this.estado == EstadoVenta.EN_CREACION || this.estado == EstadoVenta.PENDIENTE)) 
            this.fechaUltimaModificacion = LocalDateTime.now();
    }

    private Devolucion devolver(ItemVenta item, UUID idUsuario, UUID idSesion, String razon, BigDecimal cantidad) {
        // Calcula lo que posiblemente ya se devolvio anteriormente de un item
        BigDecimal resto = item.getCantidad().subtract(cantidadYaDevuelta(item.getId()));
        if (cantidad.compareTo(resto) > 0)
            throw new ReglaDeNegocioException("VENT-25", "La cantidad a devolver excede lo que hay en la venta sin devolver aun: " + resto);
        // Si nueva cantidad == a resto (lo que queda por devolver)
        // del subtotal de item de la venta se resta el monto ya regresado sobre el mismo item y ese el nuevo monto a devolver
        // otro caso multiplica el precio unitario por la cantidad y es el monto total a devolver
        Dinero monto = cantidad.compareTo(resto) == 0
                ? item.getSubtotal().restar(montoYaReembolsado(item.getId()))
                : item.getPrecioUnitarioAlMomento().multiplicar(cantidad);
        Devolucion nuevaDevolucion = Devolucion.crear(item.getId(), idUsuario, idSesion, item.getPrecioUnitarioAlMomento(), razon, cantidad, monto);
        itemsDevueltos.add(nuevaDevolucion);
        return nuevaDevolucion;
    }
    // Busca el item en la lista itemsDevueltos por id, puede haber mas de 1 del mismo item asi que va sumando cantidades
    private BigDecimal cantidadYaDevuelta(UUID idItem) {
        return itemsDevueltos.stream().filter(devuelto -> devuelto.getIdItemVenta().equals(idItem))
                .map(Devolucion::getCantidadDevuelta).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    // Suma los montos de dinero devueltos por cada devolucion del item
    private Dinero montoYaReembolsado(UUID idItem) {
        return itemsDevueltos.stream().filter(devuelto -> devuelto.getIdItemVenta().equals(idItem))
                .map(Devolucion::getMontoTotalRegresado).reduce(Dinero.CERO, Dinero::sumar);
    }
    // compara en toda la lista de items vendidos si hay iguales cantidades de todos los items devueltos
    private boolean todoDevuelto() {
        return itemsVenta.stream().allMatch(item -> cantidadYaDevuelta(item.getId()).compareTo(item.getCantidad()) >= 0);
    }
    // Comprueba si la venta esta en un estado u estados especificos para una operacion o si rompe una regla de negocio
    private void exigirEstado(String regla, EstadoVenta... permitidos) {
    if (!List.of(permitidos).contains(estado))
        throw new ReglaDeNegocioException(regla,
                "Acción no permitida en el estado " + estado + ", permitidos: " + Arrays.toString(permitidos));
    }

    private static String validarRazon(String razon, String regla) {
        if(razon == null || razon.isBlank()){
            return null;
        }else{
            String r = razon.strip();
            if (r.length() > 200)
            throw new ReglaDeNegocioException(regla, "La razón excede 200 caracteres, tamaño: " + r.length());
            return r;
        } 
    }
    // De la lista de items vendidos con un stream se filtra buscando coincidencias con el id, devuelve
    // el primero (aunque en cualquier caso no habria otro porque no se repite) si no encuentra coincidencias
    // lanza una exception de regla de negocio
    private ItemVenta buscarItem(UUID idItem) {
        if (idItem == null)
            throw new ReglaDeNegocioException("VENT-08", "El id del item es nulo");
        return itemsVenta.stream()
                .filter(item -> item.getId().equals(idItem))
                .findFirst()
                .orElseThrow(() -> new ReglaDeNegocioException("VENT-08", "El item no está en la venta, idItem: " + idItem));
    }

    private void validarCantidadSegunUnidad(UnidadMedida medida, BigDecimal cantidad) {
    if ((medida == UnidadMedida.PIEZA || medida == UnidadMedida.PAQUETE) && cantidad.stripTrailingZeros().scale() > 0)
        throw new ReglaDeNegocioException("VENT-02", "La unidad " + medida + " no admite decimales: " + cantidad);
    }
    // ----------------------------------------------------------------------------------------------   

    public static Venta crear(){
        // Desde que el usuario abre el sistema o termina una venta anterior se crea una nueva vista = una nueva venta
        // en casos donde ya era la ultima vista (no hay articulos agregados) porque el usuario cerro la sesion solo se desecha por completo si
        // cuando se cobra una venta ya sea prestada o pagada por completo se registra la fecha fechaRealizado
        Venta venta = new Venta();
        venta.id = UUID.randomUUID();
        venta.estado = EstadoVenta.EN_CREACION;
        venta.itemsVenta = new ArrayList<>();
        venta.itemsDevueltos = new ArrayList<>();
        venta.montoPagadoEfectivo = Dinero.CERO;
        venta.montoPagadoTransferencia = Dinero.CERO;
        venta.montoCambio = Dinero.CERO;

        return venta;
    }

    // Para simplificar ya no se permite que un producto no registrado con el mismo nombre pase por este metodo
    // Si se quiere modificar la cantidad entonces si sera necesario utilizar modificarCantidad
    public void agregarItem(UUID idProducto, boolean productoNoRegistrado, String nombreAlMomento, 
            Dinero precioUnitarioAlMomento, BigDecimal cantidad, UnidadMedida medida, boolean mayoreo){
        
        
        exigirEstado("VENT-05", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        if((idProducto == null && !productoNoRegistrado) || (idProducto != null && productoNoRegistrado) ) throw new ReglaDeNegocioException("VENT-07","ID de producto nulo si y solo si es producto no registrado");
        if(nombreAlMomento == null) throw new ReglaDeNegocioException("Nombre del producto nulo");
        if(precioUnitarioAlMomento == null) throw new ReglaDeNegocioException("Precio del producto es nulo");
        if(productoNoRegistrado && precioUnitarioAlMomento.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("VENT-03","El producto no registrado tiene un valor unitario de 0 o negativo");
        if(cantidad == null) throw new ReglaDeNegocioException("Cantidad del producto es nulo");
        if(medida == null) throw new ReglaDeNegocioException("Unidad de medida del producto es nulo");
        //Reglas de negocio
        if(cantidad.compareTo(BigDecimal.ZERO) <= 0) throw new ReglaDeNegocioException("VENT-01","La cantidad ingresada del producto es 0 o negativa, cantidad:" + cantidad.toString());
        // Comprobacion: Un producto que NO se vende a granel no se le puede indicar una cantidad con decimales
        // Si tiene medida de pieza o paquete y al big decimal de cantidad se le quitan los ceros al final (stripTrailingZeros)
        // y aun tiene decimales (scale > 0) entonces rompe la regla de negocio
        validarCantidadSegunUnidad(medida, cantidad);
        Optional<ItemVenta> item;
        // Dependiendo si es producto registrado o no compara por id o nombre dado
        if(productoNoRegistrado){
            String nombre = nombreAlMomento.strip();
            if (nombre.isEmpty()) throw new ReglaDeNegocioException("Nombre del producto vacío");
            boolean repetido = itemsVenta.stream().anyMatch(i -> i.getNombreAlMomento().strip().equalsIgnoreCase(nombre));
            /* antigua forma
            item = itemsVenta.stream()
            .filter(i -> i.getNombreAlMomento().equals(nombreAlMomento.strip()))
            .findFirst();*/

            if(repetido){
                throw new ReglaDeNegocioException("VENT-04","No se puede volver a agregar un item no registrado con el mismo nombre, item nombre: " + nombreAlMomento);
            }else{
                this.itemsVenta.add(ItemVenta.crear(
                idProducto, productoNoRegistrado, nombre, 
                precioUnitarioAlMomento, mayoreo, cantidad, medida));
            }
            
        }else{
            item = itemsVenta.stream()
            .filter(i -> !i.isProductoNoRegistrado() && i.getIdProducto().equals(idProducto))
            .findFirst();

            if(item.isPresent()){
                // Si se devolvio un item quiere decir que se deben sumar las cantidades
                BigDecimal nuevaCantidad = item.get().getCantidad().add(cantidad);
                modificarCantidadItem(item.get().getId(), nuevaCantidad);
            }else{
                // Caso contrario se crea un nuevo item venta a agregar a la lista
                this.itemsVenta.add(ItemVenta.crear(
                idProducto, productoNoRegistrado, nombreAlMomento, 
                precioUnitarioAlMomento, mayoreo, cantidad, medida));
            }
        }
        registrarModificacion();
    }

    public void eliminarItem(UUID idItem) {
        exigirEstado("VENT-05", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        itemsVenta.remove(buscarItem(idItem)); 
        registrarModificacion();
    }

    public void modificarCantidadItem(UUID idItem, BigDecimal nuevaCantidad) {
        if(nuevaCantidad == null) throw new ReglaDeNegocioException("Nueva cantidad es nulo");
        if(nuevaCantidad.compareTo(BigDecimal.ZERO) <= 0) throw new ReglaDeNegocioException("VENT-01", "La cantidad no puede ser negativa");
        exigirEstado("VENT-05", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        
        ItemVenta item = buscarItem(idItem);
        validarCantidadSegunUnidad(item.getMedida(), nuevaCantidad);
        item.modificarCantidad(nuevaCantidad);
        registrarModificacion();
    }

    public void modificarEsMayoreo(UUID idItem, boolean mayoreo, Dinero nuevoPrecioUnitario){
        exigirEstado("VENT-05", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        if(nuevoPrecioUnitario == null) throw new ReglaDeNegocioException("El precio unitario es nulo");
        if(nuevoPrecioUnitario.esMenorOIgualQue(Dinero.CERO)) throw new ReglaDeNegocioException("El nuevo precio unitario es cero o negativo");
       
        ItemVenta item = buscarItem(idItem);
        if (item.isMayoreo() == mayoreo) throw new ReglaDeNegocioException("El flag mayoreo ya es " + item.isMayoreo());
        item.modificarEsMayoreo(mayoreo, nuevoPrecioUnitario);
        registrarModificacion();
    }

    // Metodo que solo se puede invocar maximo 1 vez
    // En el caso de recibir cobros de prestamos estos se manejaran en su BC correspondiente
    public void registrarVenta(String folio, MetodoPago metodo, 
        Dinero montoPagadoEfectivo, Dinero montoPagadoTransferencia, String codigoTransferencia,
        UUID idUsuarioRealizado, UUID idSesionRealizado){
        exigirEstado("VENT-15", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        if(idUsuarioRealizado == null) throw new ReglaDeNegocioException("Id del usuario que ha creado la venta es nulo");
        if(idSesionRealizado == null) throw new ReglaDeNegocioException("Id de la sesion donde se ha creado la venta es nulo");
        if(folio == null || folio.isBlank()) throw new ReglaDeNegocioException("Folio es nulo o vacio");
        if(metodo == null) throw new ReglaDeNegocioException("Metodo de pago nulo");
        if(montoPagadoEfectivo == null || montoPagadoTransferencia == null) throw new ReglaDeNegocioException("Ambos montos de pago son nulos, ingresar un monto 0 en su lugar");
        if(this.itemsVenta.size() == 0) throw new ReglaDeNegocioException("VENT-21","La venta no tiene articulos");
        
        if(!folio.matches("^V-\\d{4}-\\d{2}-\\d{2}-\\d{4}$")) throw new ReglaDeNegocioException("VENT-14","Folio no valido, el formato es V-AAAA-MM-DD-VVVV, folio: " + folio);
        if(montoPagadoEfectivo.esNegativo() || montoPagadoTransferencia.esNegativo()) throw new ReglaDeNegocioException("VENT-16","Ningun monto de pago puede ser negativo, efectivo: " + montoPagadoEfectivo.toString() + " Transferencia: " + montoPagadoTransferencia.toString());
        
        switch (metodo) {
            case MetodoPago.EFECTIVO:
                if(!montoPagadoTransferencia.esCero()) throw new ReglaDeNegocioException("VENT-18","El metodo de pago no es coherente con los montos, metodo: " + metodo.toString() + " efectivo: " + montoPagadoEfectivo.toString() + " Transferencia: " + montoPagadoTransferencia.toString());
                if(montoPagadoEfectivo.esMenorQue(this.getTotal())) throw new ReglaDeNegocioException("VENT-20","No se puede ingresar una cantidad menor al total de la venta, total de venta: " + getTotal());
                this.estado = marcarPagado(); 
                this.montoPagadoEfectivo = montoPagadoEfectivo;
                this.montoCambio = montoPagadoEfectivo.restar(getTotal());
                break;
            case MetodoPago.TRANSFERENCIA:
                if(!montoPagadoEfectivo.esCero()) throw new ReglaDeNegocioException("VENT-18","El metodo de pago no es coherente con los montos, metodo: " + metodo.toString() + " efectivo: " + montoPagadoEfectivo.toString() + " Transferencia: " + montoPagadoTransferencia.toString());
                if(codigoTransferencia == null || codigoTransferencia.isBlank()) throw new ReglaDeNegocioException("VENT-30","Se requiere un codigo de transferencia");
                if(codigoTransferencia.length() > 34) throw new ReglaDeNegocioException("VENT-31","Codigo de trasnferencia muy largo, tamaño: " + codigoTransferencia.length());
                if(montoPagadoTransferencia.esMenorQue(this.getTotal())) throw new ReglaDeNegocioException("VENT-20","No se puede ingresar una cantidad menor al total de la venta, total de venta: " + getTotal());
                if(montoPagadoTransferencia.esMayorQue(this.getTotal())) throw new ReglaDeNegocioException("El monto por transferencia no puede exceder el total de la venta");
                this.estado = marcarPagado();
                this.montoPagadoTransferencia = montoPagadoTransferencia;
                this.codigoTransferencia = codigoTransferencia;
                break;
            case MetodoPago.MIXTO:
                if(codigoTransferencia == null || codigoTransferencia.isBlank()) throw new ReglaDeNegocioException("VENT-30","Se requiere un codigo de transferencia");
                if(codigoTransferencia.length() > 34) throw new ReglaDeNegocioException("VENT-31","Codigo de trasnferencia muy largo, tamaño: " + codigoTransferencia.length());
                if(montoPagadoEfectivo.esCero() || 
                montoPagadoTransferencia.esCero()) 
                throw new ReglaDeNegocioException("VENT-17",
                "Ambos tipos de montos deben ser mayor a 0, efectivo: "
                + montoPagadoEfectivo.toString() + " Transferencia: "
                + montoPagadoTransferencia.toString());

                if(montoPagadoEfectivo.esMayorOIgualQue(this.getTotal()) || 
                montoPagadoTransferencia.esMayorOIgualQue(this.getTotal())) 
                throw new ReglaDeNegocioException("VENT-28",
                "Un solo tipo de pago ya cubre toda la venta, usar solo efectivo o transferencia en su lugar, monto efectivo:"
                + montoPagadoEfectivo.toString() + " Transferencia: "
                + montoPagadoTransferencia.toString());
                
                Dinero totalCobrado = montoPagadoEfectivo.sumar(montoPagadoTransferencia);
                if(totalCobrado.esMenorQue(this.getTotal())) throw new ReglaDeNegocioException("VENT-20","No se puede ingresar una cantidad menor al total de la venta, total de venta: " + getTotal());
                Dinero cambio = totalCobrado.restar(this.getTotal());
                if(cambio.esMayorQue(montoPagadoEfectivo)) throw new ReglaDeNegocioException("El cambio es mayor a lo recibido en efectivo");
                this.estado = marcarPagado();
                this.montoPagadoEfectivo = montoPagadoEfectivo;
                this.montoPagadoTransferencia = montoPagadoTransferencia;
                this.montoCambio = cambio;
                this.codigoTransferencia = codigoTransferencia;
                break;
            case MetodoPago.LIQUIDACION : throw new ReglaDeNegocioException("El metodo de pago por liquidacion solo aplica en liquidar venta");
            default:
            throw new RuntimeException("Metodo de pago aun no implementado, metodo: "+ metodo.toString());
        }
        this.folio = folio;
        this.metodoPago = metodo;
        this.idUsuarioRealizado = idUsuarioRealizado;
        this.idSesionRealizado = idSesionRealizado;
        this.fechaVentaRealizado = LocalDateTime.now();
    }
    // En este caso si puede haber mas de 1 objeto Devolucion en la lista sobre un mismo item
    // Cada devolucion es independiente incluso si es del mismo item
    // Cuando se hace una devolucion de un item que ya se habia devuelto se debe calcular un maximo
    // sobre el cual aun se puede devolver, no tiene sentido registrar un total de 5 unidades devueltas de un item
    // si en la venta solo se vendieron 2 unidades
    public Devolucion registrarDevolucion(UUID idItem, UUID idUsuario, UUID idSesion, String razon, BigDecimal cantidadDevuelta) {
        exigirEstado("VENT-24", EstadoVenta.PAGADO, EstadoVenta.PRESTADO);
        if(idUsuario == null || idSesion == null) throw new ReglaDeNegocioException("Id de usuario o sesion nulos");
        // razon opcional pero no mayo a 200 caracteres
        razon = validarRazon(razon, "VENT-22");                              
        if (cantidadDevuelta == null || cantidadDevuelta.signum() <= 0)
            throw new ReglaDeNegocioException("VENT-23", "La cantidad devuelta debe ser mayor a 0");
        // Crear devolucion y comprobar si con esta devolucion la venta se ha regresado por completo para actualizar a CANCELADO
        ItemVenta item = buscarItem(idItem);
        validarCantidadSegunUnidad(item.getMedida(), cantidadDevuelta);
        Devolucion nuevaDevolucion = devolver(item, idUsuario, idSesion, razon, cantidadDevuelta);  
        if (todoDevuelto()){ 
            estado = EstadoVenta.CANCELADO; 
            razonCancelado = razon; 
        }
        registrarModificacion();
        return nuevaDevolucion;
    }

    public List<Devolucion> cancelarVenta(UUID idUsuario, UUID idSesion, String razon) {
        exigirEstado("VENT-10", EstadoVenta.PAGADO, EstadoVenta.PRESTADO);
        if(idUsuario == null || idSesion == null) throw new ReglaDeNegocioException("Id de usuario o sesion nulos");
        // razon opcional pero no mayo a 200 caracteres
        razon = validarRazon(razon, "VENT-09");                              // antes del ciclo: no dejar devoluciones a medias
        List<Devolucion> nuevas = new ArrayList<>();
        for (ItemVenta item : itemsVenta) {
            BigDecimal resto = item.getCantidad().subtract(cantidadYaDevuelta(item.getId()));
            if (resto.signum() > 0) nuevas.add(devolver(item, idUsuario, idSesion, razon, resto));    // los ya devueltos no generan nada
        }
        estado = EstadoVenta.CANCELADO;
        razonCancelado = razon;
        registrarModificacion();
        return nuevas;
    }

    public void agregarTitulo(String titulo){
        exigirEstado("VENT-26", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        // Se puede actualizar el titulo pero sin borrarlo
        if(titulo == null || titulo.strip().isBlank()) throw new ReglaDeNegocioException("Titulo nulo o vacio");
        if(titulo.strip().length() > 50 ) throw new ReglaDeNegocioException("VENT-27","El titutlo excede los 50 caracteres, tamaño: " + titulo.length());
        this.titulo = titulo.strip();
    }

    // Sera invocado por services/controllers que manejen el cierre de sesiones para guardar ventas que se quedaron en espera
    public void marcarPendiente(){
        if(this.estado != EstadoVenta.EN_CREACION) throw new ReglaDeNegocioException("VENT-11","La venta solo se puede marcar como pendiente si sigue en creacion");
        if(this.itemsVenta.size() == 0) throw new ReglaDeNegocioException("VENT-21","La venta debe tener al menos 1 item para marcarse como pendiente");
        this.estado = EstadoVenta.PENDIENTE;
    }

    private EstadoVenta marcarPagado(){
        return EstadoVenta.PAGADO;
    }

    public void marcarPrestado(UUID idUsuarioRealizado, UUID idSesionRealizado, String folio){
        // Registra cuando se empezo el prestamo, el quien y cuando se completa o se va
        // pagando por partes se realiza en BC Prestamos
        exigirEstado("VENT-12", EstadoVenta.EN_CREACION, EstadoVenta.PENDIENTE);
        if(folio == null || folio.strip().isBlank()) throw new ReglaDeNegocioException("Se debe ingresar un folio valido");
        if(idUsuarioRealizado == null || idSesionRealizado == null) throw new ReglaDeNegocioException("Id de usuario o sesion nulos");
        if(this.itemsVenta.size() == 0) throw new ReglaDeNegocioException("VENT-21","Debe haber articulos en la venta");
        if(!folio.matches("^V-\\d{4}-\\d{2}-\\d{2}-\\d{4}$")) throw new ReglaDeNegocioException("VENT-14","Folio no valido, el formato es V-AAAA-MM-DD-VVVV, folio: " + folio);
        this.idUsuarioRealizado = idUsuarioRealizado;
        this.idSesionRealizado = idSesionRealizado;
        this.folio = folio;
        this.fechaVentaRealizado = LocalDateTime.now();
        this.fechaUltimaModificacion = LocalDateTime.now();
        this.estado = EstadoVenta.PRESTADO;
    }

    public Dinero getTotal(){
        Dinero total = Dinero.CERO; // Ya sea que inicialice o se reinicie si es que ya tenia un valor para revalidar
        for(ItemVenta v : this.itemsVenta) total = total.sumar(v.getSubtotal());
        return total;
    }
    // Total de una venta descontando posibles devoluciones
    public Dinero getTotalNeto() {

        return getTotal().restar(itemsDevueltos.stream().map(Devolucion::getMontoTotalRegresado)
            .reduce(Dinero.CERO, Dinero::sumar));
    }

    public int obtenerCantidadItems(){
        return this.itemsVenta.size();
    }

    public void liquidarPrestamo(Dinero totalAbonado) {
        exigirEstado("VENT-29", EstadoVenta.PRESTADO);
        if (totalAbonado == null || totalAbonado.esMenorQue(getTotalNeto()))    
            throw new ReglaDeNegocioException("Lo abonado no cubre el total a pagar: " + getTotalNeto());
        this.montoCambio = totalAbonado.restar(getTotalNeto());                  
        this.estado = EstadoVenta.PAGADO;  
        this.metodoPago = MetodoPago.LIQUIDACION;
        registrarModificacion();                                                 
    }
    
    // Auto generado por IDE
    public UUID getId() {
        return id;
    }

    public UUID getIdUsuarioRealizado() {
        return idUsuarioRealizado;
    }

    public UUID getIdSesionRealizado() {
        return idSesionRealizado;
    }

    public String getFolio() {
        return folio;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public String getRazonCancelado() {
        return razonCancelado;
    }

    public LocalDateTime getFechaVentaRealizado() {
        return fechaVentaRealizado;
    }

    public LocalDateTime getFechaUltimaModificacion() {
        return fechaUltimaModificacion;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public Dinero getMontoPagadoEfectivo() {
        return montoPagadoEfectivo;
    }

    public Dinero getMontoPagadoTransferencia() {
        return montoPagadoTransferencia;
    }

    public List<ItemVenta> getItemsVenta() {
        return List.copyOf(itemsVenta);
    }

    public List<Devolucion> getItemsDevueltos() {
        return List.copyOf(itemsDevueltos);
    }

    public String getTitulo(){
        return titulo;
    }

    public Dinero getMontoCambio(){
        return montoCambio;
    }

    public String getCodigoTransferencia(){
        return codigoTransferencia;
    }

    public Dinero getEfectivoNeto(){
        if(metodoPago == null || metodoPago == MetodoPago.LIQUIDACION) return Dinero.CERO;
        return montoPagadoEfectivo.restar(montoCambio);        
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
        Venta other = (Venta) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }       
}