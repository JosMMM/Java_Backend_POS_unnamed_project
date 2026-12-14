package com.jmmm.pos_project.testSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.function.Executable;

import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

/**
 * Afirma sobre reglas de negocio por su ID ("CATA-01"), no solo por el tipo de excepción:
 * un assertThrows(ReglaDeNegocioException.class, ...) pasaría aunque se violara OTRA regla.
 *
 */
public final class ReglaAssert {

    private ReglaAssert() {
    }

    /** La acción debe lanzar ReglaDeNegocioException con exactamente este ID de regla. */
    public static void assertViolaRegla(String codigo, Executable accion) {
        ReglaDeNegocioException e = assertThrows(ReglaDeNegocioException.class, accion);
        assertEquals(codigo, e.getRegla(), "ID de la regla violada");
    }

    /** Para validaciones que todavía no tienen ID (nulos, vacíos): solo comprueba el tipo. */
    public static void assertRechaza(Executable accion) {
        assertThrows(ReglaDeNegocioException.class, accion);
    }
}
