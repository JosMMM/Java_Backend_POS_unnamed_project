package com.jmmm.pos_project.testSupport;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Ayudas para probar entidades de dominio sin tocar su código de producción.
 *
 * Por qué existe assertActualizaFecha: como crear() ya deja fechaUltimaModificacion = ahora,
 * una prueba "la fecha cambió a este minuto" pasa aunque el método olvide actualizarla.
 * Aquí la fecha se retrocede al año 2000 antes de la operación y se comprueba que quedó
 * entre el instante previo y el posterior: solo pasa si la operación realmente la actualizó,
 * y no es frágil al cambio de minuto.
 */
public final class EntidadTestSupport {

    public static final LocalDateTime PASADO = LocalDateTime.of(2000, 1, 1, 0, 0);

    private EntidadTestSupport() {
    }

    private static void asignar(Object entidad, String campo, Object valor) {
        try {
            Field f = entidad.getClass().getDeclaredField(campo);
            f.setAccessible(true);
            f.set(entidad, valor);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo asignar el campo " + campo, e);
        }
    }

    /** Deja fechaUltimaModificacion en el año 2000. */
    public static void retrocederFechaUltimaModificacion(Object entidad) {
        asignar(entidad, "fechaUltimaModificacion", PASADO);
    }

    /**
     * Crea el caso "mismo id, datos distintos" para probar equals y hashCode.
     * Cuando la entidad tenga un reconstruir(...) para persistencia, úsalo en su lugar.
     */
    public static void asignarId(Object entidad, UUID id) {
        asignar(entidad, "id", id);
    }

    /** La fecha debe estar entre antes y despues (inclusive). */
    public static void assertEntre(LocalDateTime antes, LocalDateTime despues, LocalDateTime actual) {
        assertNotNull(actual, "La fecha es nula");
        assertFalse(actual.isBefore(antes),
                "La fecha " + actual + " es anterior a la operación (" + antes + "): no se actualizó");
        assertFalse(actual.isAfter(despues),
                "La fecha " + actual + " es posterior a la operación (" + despues + ")");
    }

    /** Ejecuta la acción y comprueba que fechaUltimaModificacion se actualizó de verdad. */
    public static void assertActualizaFecha(Object entidad, Supplier<LocalDateTime> fecha, Runnable accion) {
        retrocederFechaUltimaModificacion(entidad);
        LocalDateTime antes = LocalDateTime.now();
        accion.run();
        assertEntre(antes, LocalDateTime.now(), fecha.get());
    }
}
