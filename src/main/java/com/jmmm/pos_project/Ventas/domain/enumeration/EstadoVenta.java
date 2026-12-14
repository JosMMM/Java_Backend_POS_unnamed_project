package com.jmmm.pos_project.Ventas.domain.enumeration;

public enum EstadoVenta {
    EN_CREACION, // Aun en la vista de venta
    PENDIENTE, // Venta guardada despues de cerrar sesion para cragar posteriormente sin importar el usuario si es que tiene permiso de vender
    PRESTADO, // Mercancia fuera de la tienda y pendiente de completar el pago, los abonos se gestionan en su BC
    PAGADO, // Venta hecha con el monto totalmente pagado o un prestamo liquidado
    CANCELADO, // Devolucion de la mercancia completa
}
