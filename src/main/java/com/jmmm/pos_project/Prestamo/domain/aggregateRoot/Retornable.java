package com.jmmm.pos_project.Prestamo.domain.aggregateRoot;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.Prestamo.domain.entity.ItemRetornable;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoRetornable;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

// Registro de el o los productos retornables que se prestan de una venta
// Puede o no cobrarse un importe, por ejemplo en un prestamo si el cliente tambien se le prestan los retornables
// es muy seguro que ni siquiera pague un importe pero si es necesario llevar un registro de los propios retornables prestados
// Si se marca que no se cobro importe hay que especificar en los metodos donde devuelva cantidades de dinero
// para que solo devuelva 0
// Para simplificar aqui no se hacen devoluciones por partes como en ventas o los abonos de un prestamo
// lo unico que podria variar son las cantidades a devolver por ejemplo si en una venta hubo devoluciones de un retornable
public class Retornable {
    private UUID id;
    private UUID idVenta;
    private String referencia; // Nombre o descripcion corta opcional
    private List<ItemRetornable> itemsRetornables;
    private boolean seCobroImporte;
    private LocalDateTime fechaCreado;
    private LocalDateTime fechaUltimaModificacion;
    private LocalDateTime fechaDevuelto;
    private EstadoRetornable estadoRetornable;
    private String razonCancelacion;

    private Retornable(){}

    // helpers -------------------------------------
    // Valida la regla de negocio PRES-27 que se repite en 7 metodos
    private void validarModificable(){
        if(this.estadoRetornable != EstadoRetornable.PENDIENTE)
            throw new ReglaDeNegocioException("PRES-27", "Solo se puede realizar la accion si el retornable sigue PENDIENTE");
    }
    // Encuenta el retornable en la lista de retornables por id o lanza regla de negocio excpetion: PRES-26
    private ItemRetornable encontrarItemRetornable(UUID idItemVenta){
        ItemRetornable itemRetornable = itemsRetornables.stream()
            .filter(i -> i.getIdItem().equals(idItemVenta))
            .findFirst()
            .orElseThrow(() -> new ReglaDeNegocioException("PRES-26", "El id debe ser de un item retornable en la lista"));
        return itemRetornable;
    }
    // Si ya se registro el item retornable ya esta presente en la lista y devuelve True
    // Por ID de item del PRODUCTO NO el de ITEM RETORNABLE
    private boolean itemRetornableYaAgregado(UUID idItemVenta){
        Optional <ItemRetornable> item = itemsRetornables.stream()
            .filter(i -> i.getIdItem().equals(idItemVenta)).findFirst();
        return item.isPresent();
    }
    // --------------------------------------------------
    static public Retornable crear(UUID idVenta, String referencia, boolean seCobroImporte){
        // Parametro no nulo
        if(idVenta == null) throw new ReglaDeNegocioException("El id de venta es nulo");
        // Regla de negocio
        // PRES-23
        if(referencia != null && referencia.strip().length() > 100) throw new ReglaDeNegocioException("PRES-23", "Referencia de cliente excede 100 caracteres");
        Retornable retornable = new Retornable();
        retornable.id = UUID.randomUUID();
        retornable.idVenta = idVenta;
        retornable.referencia = (referencia == null || referencia.isBlank()) ? null : referencia.strip();
        retornable.itemsRetornables = new ArrayList<>(1);
        retornable.seCobroImporte = seCobroImporte; // Se utilizara por service para decidir si el dinero entra o sale de la caja
        retornable.estadoRetornable = EstadoRetornable.PENDIENTE;
        retornable.razonCancelacion = null;
        retornable.fechaCreado = LocalDateTime.now();
        retornable.fechaUltimaModificacion = LocalDateTime.now();

        return retornable;
    }

    // Regresa el monto de importe correspondiente al importe por unidad del articulo por la cantidad a devolver
    public Dinero agregarItemRetornable(UUID idItemVenta, int cantidad, Dinero importePorUnidad){
        if(idItemVenta == null) throw new ReglaDeNegocioException("Id item nulo");
        if(importePorUnidad == null) throw new ReglaDeNegocioException("Monto de importe por unidad del item nulo");
        // PRES-24, 27
        if(cantidad <= 0 || !importePorUnidad.esMayorQueCero()) throw new ReglaDeNegocioException("PRES-24",
         "La cantidad a devolver y el importe por unidad deben ser mayor a 0");
        validarModificable();
        if(itemRetornableYaAgregado(idItemVenta)) throw new ReglaDeNegocioException("PRES-28",
         "Item ya agregado a la lista, usar modificarCantidadItemRetornable en su lugar");

        ItemRetornable item = ItemRetornable.crear(idItemVenta, cantidad, importePorUnidad);
        this.itemsRetornables.add(item);
        fechaUltimaModificacion = LocalDateTime.now();
        if(!seCobroImporte) return Dinero.CERO;
        return item.obtenerImporteTotalDeItem();
    }

    // En el service se debe invocar pasando un HASHMAP que contenga todos los items DEVUELTOS y las cantidades QUE SI DEVOLVIO
    // HAY QUE REVISAR QUE PASA CUANDO HAY UN ITEM EN MEDIO QUE PROVOCA UNA EXCEPTION PRES-25 O 26
    // SI ES POSIBLE QUE DEJE CORRUPTO EL ESTADO/TRANSACCION
    public Dinero registrarDevolucion(Map<UUID, Integer> devueltoPorItemVenta) {   // idItemVenta -> cantidad
        validarModificable(); // PRES-27
        if (devueltoPorItemVenta == null || devueltoPorItemVenta.isEmpty())
        throw new ReglaDeNegocioException("PRES-29", "Lista de retornables devueltos vacia");
        
        devueltoPorItemVenta.forEach((id, cantidad) -> 
        encontrarItemRetornable(id).validarItemDevuelto(cantidad)); // encontrarItemRetornable : PRES-26, ItemRetornable.validarItemDevuelto: PRES-25

        devueltoPorItemVenta.forEach((id, cantidad) -> 
        encontrarItemRetornable(id).registrarCantidadDevuelta(cantidad)); 
        
        this.estadoRetornable = EstadoRetornable.DEVUELTO;
        this.fechaDevuelto = this.fechaUltimaModificacion = LocalDateTime.now();
        return obtenerImporteDevuelto();                                     
    }

    // Si se aumenta la cantidad entonces se considera que entra mas dinero a caja: la diferencia es positiva
    // si se resta la cantidad entonces salio dinero de la caja: la diferencia es negativa
    public Dinero modificarCantidadItemRetornable(UUID idItemVenta, int nuevaCantidad){
        // PRES-24,26, 27
        if(idItemVenta == null) throw new ReglaDeNegocioException("Id de item retornable nulo");
        validarModificable();
        if(nuevaCantidad <= 0) throw new ReglaDeNegocioException("PRES-24",
        "La nueva cantidad a retornar es 0 o negativo, utilizar eliminarItemRetornable si se desea eliminar de la lista");
        ItemRetornable item = encontrarItemRetornable(idItemVenta);
        Dinero importeAnterior = item.obtenerImporteTotalDeItem();
        item.actualizarCantidad(nuevaCantidad);
        this.fechaUltimaModificacion = LocalDateTime.now();
        if(!this.seCobroImporte) return Dinero.CERO;

        return item.obtenerImporteTotalDeItem().restar(importeAnterior);
    }
    // Regresa el importe de ese item por la cantidad, si se cobro al cliente
    public Dinero eliminarItemRetornable(UUID idItemVenta){
        // PRES-26, 27
        if(idItemVenta == null) throw new ReglaDeNegocioException("Id de item retornable nulo");
        validarModificable();

        ItemRetornable item = encontrarItemRetornable(idItemVenta);
        itemsRetornables.remove(item);
        // Eliminar el ultimo/unico item en la lista provoca que se cancele
        // Se advertira primero al usuario sobre esto para confirmar o cancelar la accion
        if(itemsRetornables.isEmpty()) this.estadoRetornable = EstadoRetornable.CANCELADO;
        this.fechaUltimaModificacion = LocalDateTime.now();
        if(!this.seCobroImporte) return Dinero.CERO;

        return item.obtenerImporteTotalDeItem();
    }

    // Se devuelve todo el importe, si se le cobro al cliente, por todos los retornables prestados
    public Dinero cancelar(String razonCancelacion){
        // PRES-27
        validarModificable();
        if(razonCancelacion != null && razonCancelacion.strip().length() > 200) throw new ReglaDeNegocioException("PRES-14","La razon de la cancelacion excede los 200 caracteres");
        this.estadoRetornable = EstadoRetornable.CANCELADO;
        this.razonCancelacion = (razonCancelacion == null || razonCancelacion.isBlank()) ? null : razonCancelacion.strip();
        this.fechaUltimaModificacion = LocalDateTime.now();
        if(this.seCobroImporte){
            Dinero totalDevolver = itemsRetornables.stream()
                .map(ItemRetornable::obtenerImporteTotalDeItem).reduce(Dinero.CERO, Dinero::sumar);           
            return totalDevolver;
        }
        // Si no se cobro importe
       return Dinero.CERO;
    }

    // el total que se le cobro al cliente por los retornables prestados
    public Dinero obtenerImporteCalculado(){
        if(!this.seCobroImporte) return Dinero.CERO;
        Dinero totalImporte = itemsRetornables.stream()
            .map(ItemRetornable::obtenerImporteTotalDeItem).reduce(Dinero.CERO, Dinero::sumar);

        return totalImporte;
    }

    // el total que se le DEVOLVIO al cliente por lo que el regreso a la tienda
    public Dinero obtenerImporteDevuelto(){
        if(!this.seCobroImporte) return Dinero.CERO;
        Dinero totalRegresado = itemsRetornables.stream()
            .map(ItemRetornable::obtenerImporteDevuelto).reduce(Dinero.CERO, Dinero::sumar);
        return totalRegresado;
    }

    /* no usado por ahora
    public void marcarPerdido(){
        validarModificable();
        this.estadoRetornable = EstadoRetornable.PERDIDO;
        this.fechaUltimaModificacion = LocalDateTime.now();
    }
    */

    public UUID getId() {
        return id;
    }

    public UUID getIdVenta() {
        return idVenta;
    }

    public String getReferencia() {
        return referencia;
    }

    public List<ItemRetornable> getItemsRetornables() {
        return List.copyOf(itemsRetornables);
    }

    public boolean isSeCobroImporte() {
        return seCobroImporte;
    }

    public LocalDateTime getFechaCreado() {
        return fechaCreado;
    }

    public LocalDateTime getFechaUltimaModificacion() {
        return fechaUltimaModificacion;
    }

    public LocalDateTime getFechaDevuelto() {
        return fechaDevuelto;
    }

    public EstadoRetornable getEstadoRetornable() {
        return estadoRetornable;
    }

    public String getRazonCancelacion() {
        return razonCancelacion;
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
        Retornable other = (Retornable) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }   

    
}