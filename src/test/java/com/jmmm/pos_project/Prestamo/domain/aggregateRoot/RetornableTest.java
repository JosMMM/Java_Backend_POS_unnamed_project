package com.jmmm.pos_project.Prestamo.domain.aggregateRoot;

import static com.jmmm.pos_project.testSupport.EntidadTestSupport.PASADO;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.asignarId;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertActualizaFecha;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertEntre;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.retrocederFechaUltimaModificacion;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.jmmm.pos_project.Prestamo.domain.entity.ItemRetornable;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoRetornable;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/** "POSIBLE FALLO": comportamiento correcto que el código actual no cumple. */
@DisplayName("Capa de dominio: Prestamos, Retornable (AR) con ItemRetornable")
public class RetornableTest {

    private static final UUID VENTA = UUID.randomUUID();
    private static final UUID ITEM_A = UUID.randomUUID();
    private static final UUID ITEM_B = UUID.randomUUID();
    private Retornable retornable;     // cobra importe

    private static Dinero d(String v) { return new Dinero(new BigDecimal(v)); }

    private static Map<UUID, Integer> mapa(Object... paresIdCantidad) {
        Map<UUID, Integer> m = new LinkedHashMap<>();           // orden de insercion garantizado
        for (int i = 0; i < paresIdCantidad.length; i += 2) m.put((UUID) paresIdCantidad[i], (Integer) paresIdCantidad[i + 1]);
        return m;
    }

    private ItemRetornable item(Retornable r, UUID idItem) {
        return r.getItemsRetornables().stream().filter(i -> i.getIdItem().equals(idItem)).findFirst().orElseThrow();
    }

    @BeforeEach
    void setUp() {
        retornable = Retornable.crear(VENTA, null, true);
    }

    @Nested
    @DisplayName("crear")
    class Crear {
        @Test
        void valores_iniciales() {
            LocalDateTime antes = LocalDateTime.now();
            Retornable r = Retornable.crear(VENTA, "Don Pepe", false);
            LocalDateTime despues = LocalDateTime.now();
            assertAll(
                () -> assertNotNull(r.getId()), () -> assertEquals(VENTA, r.getIdVenta()),
                () -> assertEquals("Don Pepe", r.getReferencia()), () -> assertFalse(r.isSeCobroImporte()),
                () -> assertEquals(EstadoRetornable.PENDIENTE, r.getEstadoRetornable()),
                () -> assertTrue(r.getItemsRetornables().isEmpty()),
                () -> assertNull(r.getRazonCancelacion()), () -> assertNull(r.getFechaDevuelto()),
                () -> assertEntre(antes, despues, r.getFechaCreado()),
                () -> assertEntre(antes, despues, r.getFechaUltimaModificacion()));
        }

        @Test
        void referencia_opcional_y_normalizada() {
            assertAll(
                () -> assertNull(Retornable.crear(VENTA, null, true).getReferencia()),
                () -> assertNull(Retornable.crear(VENTA, "   ", true).getReferencia()),
                () -> assertEquals("Juan", Retornable.crear(VENTA, "  Juan  ", true).getReferencia()));
        }

        @Test
        void referencia_100_valida_y_101_viola_PRES23() {
            assertEquals(100, Retornable.crear(VENTA, "a".repeat(100), true).getReferencia().length());
            assertViolaRegla("PRES-23", () -> Retornable.crear(VENTA, "a".repeat(101), true));
        }

        @Test
        void id_de_venta_nulo() {
            assertRechaza(() -> Retornable.crear(null, null, true));
        }
    }

    @Nested
    @DisplayName("agregarItemRetornable")
    class AgregarItem {
        @Test
        void devuelve_el_importe_cobrado_y_guarda_el_item() {
            Dinero importe = retornable.agregarItemRetornable(ITEM_A, 3, d("10"));
            ItemRetornable i = item(retornable, ITEM_A);
            assertAll(
                () -> assertEquals(d("30"), importe), () -> assertEquals(3, i.getCantidad()),
                () -> assertEquals(d("10"), i.getImportePorUnidadAlMomento()), () -> assertEquals(0, i.getCantidadDevuelta()),
                () -> assertEquals(d("30"), retornable.obtenerImporteCalculado()));
        }

        @Test
        void sin_cobro_de_importe_devuelve_cero_pero_registra_el_item() {
            Retornable r = Retornable.crear(VENTA, null, false);
            assertEquals(Dinero.CERO, r.agregarItemRetornable(ITEM_A, 3, d("10")));
            assertAll(() -> assertEquals(1, r.getItemsRetornables().size()), () -> assertEquals(Dinero.CERO, r.obtenerImporteCalculado()));
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(retornable, retornable::getFechaUltimaModificacion, () -> retornable.agregarItemRetornable(ITEM_A, 1, d("10")));
        }

        @Test
        void mismo_item_dos_veces_PRES28() {
            retornable.agregarItemRetornable(ITEM_A, 1, d("10"));
            assertViolaRegla("PRES-28", () -> retornable.agregarItemRetornable(ITEM_A, 2, d("10")));
            assertEquals(1, retornable.getItemsRetornables().size());
        }

        @ParameterizedTest(name = "cantidad {0} viola PRES-24")
        @ValueSource(ints = { 0, -1 })
        void cantidad_no_positiva(int cantidad) {
            assertViolaRegla("PRES-24", () -> retornable.agregarItemRetornable(ITEM_A, cantidad, d("10")));
        }

        @ParameterizedTest(name = "importe {0} viola PRES-24")
        @ValueSource(strings = { "0", "-1" })
        void importe_no_positivo(String importe) {
            assertViolaRegla("PRES-24", () -> retornable.agregarItemRetornable(ITEM_A, 1, d(importe)));
        }

        @Test
        void nulos() {
            assertAll(() -> assertRechaza(() -> retornable.agregarItemRetornable(null, 1, d("10"))),
                      () -> assertRechaza(() -> retornable.agregarItemRetornable(ITEM_A, 1, null)));
        }

        @Test
        void solo_en_estado_pendiente_PRES27() {
            retornable.cancelar(null);
            assertViolaRegla("PRES-27", () -> retornable.agregarItemRetornable(ITEM_A, 1, d("10")));
        }
    }

    @Nested
    @DisplayName("modificarCantidadItemRetornable")
    class ModificarCantidad {
        @BeforeEach
        void items() { retornable.agregarItemRetornable(ITEM_A, 3, d("10")); }

        @Test
        void aumentar_devuelve_diferencia_positiva() {
            assertEquals(d("20"), retornable.modificarCantidadItemRetornable(ITEM_A, 5));
            assertEquals(5, item(retornable, ITEM_A).getCantidad());
        }

        @Test
        void disminuir_devuelve_diferencia_negativa() {
            assertEquals(d("-20"), retornable.modificarCantidadItemRetornable(ITEM_A, 1));
        }

        @Test
        void misma_cantidad_no_mueve_dinero() {
            assertEquals(Dinero.CERO, retornable.modificarCantidadItemRetornable(ITEM_A, 3));
        }

        @Test
        void sin_cobro_de_importe_devuelve_cero() {
            Retornable r = Retornable.crear(VENTA, null, false);
            r.agregarItemRetornable(ITEM_A, 3, d("10"));
            assertEquals(Dinero.CERO, r.modificarCantidadItemRetornable(ITEM_A, 8));
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(retornable, retornable::getFechaUltimaModificacion, () -> retornable.modificarCantidadItemRetornable(ITEM_A, 4));
        }

        @ParameterizedTest(name = "cantidad {0} viola PRES-24")
        @ValueSource(ints = { 0, -2 })
        void cantidad_no_positiva(int cantidad) {
            assertViolaRegla("PRES-24", () -> retornable.modificarCantidadItemRetornable(ITEM_A, cantidad));
            assertEquals(3, item(retornable, ITEM_A).getCantidad());
        }

        @Test
        void item_inexistente_nulo_y_estado() {
            assertAll(
                () -> assertViolaRegla("PRES-26", () -> retornable.modificarCantidadItemRetornable(UUID.randomUUID(), 2)),
                () -> assertRechaza(() -> retornable.modificarCantidadItemRetornable(null, 2)));
            retornable.cancelar(null);
            assertViolaRegla("PRES-27", () -> retornable.modificarCantidadItemRetornable(ITEM_A, 2));
        }
    }

    @Nested
    @DisplayName("eliminarItemRetornable")
    class Eliminar {
        @BeforeEach
        void items() {
            retornable.agregarItemRetornable(ITEM_A, 3, d("10"));
            retornable.agregarItemRetornable(ITEM_B, 2, d("5"));
        }

        @Test
        void devuelve_el_importe_y_quita_el_item() {
            assertEquals(d("30"), retornable.eliminarItemRetornable(ITEM_A));
            assertAll(() -> assertEquals(1, retornable.getItemsRetornables().size()),
                      () -> assertEquals(EstadoRetornable.PENDIENTE, retornable.getEstadoRetornable()),
                      () -> assertEquals(d("10"), retornable.obtenerImporteCalculado()));
        }

        @Test
        void sin_cobro_devuelve_cero() {
            Retornable r = Retornable.crear(VENTA, null, false);
            r.agregarItemRetornable(ITEM_A, 3, d("10"));
            r.agregarItemRetornable(ITEM_B, 1, d("10"));
            assertEquals(Dinero.CERO, r.eliminarItemRetornable(ITEM_A));
        }

        @Test
        void eliminar_el_ultimo_item_cancela_el_registro() {
            retornable.eliminarItemRetornable(ITEM_A);
            retornable.eliminarItemRetornable(ITEM_B);
            assertAll(() -> assertEquals(EstadoRetornable.CANCELADO, retornable.getEstadoRetornable()),
                      () -> assertTrue(retornable.getItemsRetornables().isEmpty()));
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(retornable, retornable::getFechaUltimaModificacion, () -> retornable.eliminarItemRetornable(ITEM_A));
        }

        @Test
        void inexistente_nulo_y_estado() {
            assertAll(() -> assertViolaRegla("PRES-26", () -> retornable.eliminarItemRetornable(UUID.randomUUID())),
                      () -> assertRechaza(() -> retornable.eliminarItemRetornable(null)));
            retornable.cancelar(null);
            assertViolaRegla("PRES-27", () -> retornable.eliminarItemRetornable(ITEM_A));
        }
    }

    @Nested
    @DisplayName("registrarDevolucion")
    class Devolucion {
        @BeforeEach
        void items() {
            retornable.agregarItemRetornable(ITEM_A, 12, d("10"));
            retornable.agregarItemRetornable(ITEM_B, 2, d("5"));
        }

        @Test
        void devolucion_completa() {
            LocalDateTime antes = LocalDateTime.now();
            Dinero importe = retornable.registrarDevolucion(mapa(ITEM_A, 12, ITEM_B, 2));
            assertAll(
                () -> assertEquals(d("130"), importe), () -> assertEquals(EstadoRetornable.DEVUELTO, retornable.getEstadoRetornable()),
                () -> assertEntre(antes, LocalDateTime.now(), retornable.getFechaDevuelto()),
                () -> assertEntre(antes, LocalDateTime.now(), retornable.getFechaUltimaModificacion()),
                () -> assertEquals(12, item(retornable, ITEM_A).getCantidadDevuelta()),
                () -> assertEquals(d("130"), retornable.obtenerImporteDevuelto()));
        }

        @Test
        void devuelve_el_importe_solo_de_lo_devuelto() {
            assertEquals(d("80"), retornable.registrarDevolucion(mapa(ITEM_A, 8)));
            assertEquals(d("130"), retornable.obtenerImporteCalculado());
        }

        @Test
        void sin_cobro_de_importe_devuelve_cero() {
            Retornable r = Retornable.crear(VENTA, null, false);
            r.agregarItemRetornable(ITEM_A, 3, d("10"));
            assertAll(() -> assertEquals(Dinero.CERO, r.registrarDevolucion(mapa(ITEM_A, 3))),
                      () -> assertEquals(EstadoRetornable.DEVUELTO, r.getEstadoRetornable()));
        }

        @Test
        void lista_nula_o_vacia_PRES29() {
            assertAll(() -> assertViolaRegla("PRES-29", () -> retornable.registrarDevolucion(null)),
                      () -> assertViolaRegla("PRES-29", () -> retornable.registrarDevolucion(new LinkedHashMap<>())));
        }

        @Test
        void item_que_no_pertenece_PRES26() {
            assertViolaRegla("PRES-26", () -> retornable.registrarDevolucion(mapa(UUID.randomUUID(), 1)));
        }

        @Test
        void cantidades_invalidas_PRES25() {
            Map<UUID, Integer> conNulo = new LinkedHashMap<>();
            conNulo.put(ITEM_A, null);
            assertAll(
                () -> assertViolaRegla("PRES-25", () -> retornable.registrarDevolucion(mapa(ITEM_A, 0))),
                () -> assertViolaRegla("PRES-25", () -> retornable.registrarDevolucion(mapa(ITEM_A, -1))),
                () -> assertViolaRegla("PRES-25", () -> retornable.registrarDevolucion(mapa(ITEM_A, 13))),
                () -> assertViolaRegla("PRES-25", () -> retornable.registrarDevolucion(conNulo)));
            assertEquals(EstadoRetornable.PENDIENTE, retornable.getEstadoRetornable());
        }

        @Test
        @DisplayName("Atomicidad: si un item del mapa es invalido no se modifica ninguno ni el estado")
        void es_atomica() {
            retrocederFechaUltimaModificacion(retornable);
            assertViolaRegla("PRES-25", () -> retornable.registrarDevolucion(mapa(ITEM_A, 5, ITEM_B, 99)));
            assertAll(
                () -> assertEquals(0, item(retornable, ITEM_A).getCantidadDevuelta()),
                () -> assertEquals(EstadoRetornable.PENDIENTE, retornable.getEstadoRetornable()),
                () -> assertNull(retornable.getFechaDevuelto()),
                () -> assertEquals(PASADO, retornable.getFechaUltimaModificacion()));
        }

        @Test
        void no_se_devuelve_dos_veces_PRES27() {
            retornable.registrarDevolucion(mapa(ITEM_A, 12));
            assertViolaRegla("PRES-27", () -> retornable.registrarDevolucion(mapa(ITEM_A, 12)));
            assertEquals(d("120"), retornable.obtenerImporteDevuelto());
        }
    }

    @Nested
    @DisplayName("cancelar")
    class Cancelar {
        @BeforeEach
        void items() {
            retornable.agregarItemRetornable(ITEM_A, 3, d("10"));
            retornable.agregarItemRetornable(ITEM_B, 2, d("5"));
        }

        @Test
        void devuelve_todo_el_importe_y_guarda_la_razon() {
            assertEquals(d("40"), retornable.cancelar("  se cancelo la venta  "));
            assertAll(() -> assertEquals(EstadoRetornable.CANCELADO, retornable.getEstadoRetornable()),
                      () -> assertEquals("se cancelo la venta", retornable.getRazonCancelacion()));
        }

        @Test
        void sin_cobro_de_importe_tambien_se_cancela() {
            Retornable r = Retornable.crear(VENTA, null, false);
            r.agregarItemRetornable(ITEM_A, 3, d("10"));
            assertAll(() -> assertEquals(Dinero.CERO, r.cancelar(null)),
                      () -> assertEquals(EstadoRetornable.CANCELADO, r.getEstadoRetornable()));
        }

        @Test
        void razon_opcional() {
            retornable.cancelar("   ");
            assertNull(retornable.getRazonCancelacion());
        }

        @Test
        void razon_201_viola_PRES14_y_no_cambia_el_estado() {
            assertViolaRegla("PRES-14", () -> retornable.cancelar("r".repeat(201)));
            assertEquals(EstadoRetornable.PENDIENTE, retornable.getEstadoRetornable());
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(retornable, retornable::getFechaUltimaModificacion, () -> retornable.cancelar("x"));
        }

        @Test
        void solo_pendiente_PRES27() {
            retornable.registrarDevolucion(mapa(ITEM_A, 3, ITEM_B, 2));
            assertViolaRegla("PRES-27", () -> retornable.cancelar(null));
        }
    }

    @Nested
    @DisplayName("encapsulacion e identidad")
    class Encapsulacion {
        @Test
        void lista_inmutable() {
            retornable.agregarItemRetornable(ITEM_A, 1, d("10"));
            assertThrows(UnsupportedOperationException.class, () -> retornable.getItemsRetornables().clear());
        }

        @Test
        @DisplayName("POSIBLE FALLO: los metodos de ItemRetornable son publicos y se saltan las reglas del agregado")
        void mutadores_no_publicos() {
            Set<String> buscados = Set.of("crear", "actualizarCantidad", "registrarCantidadDevuelta", "validarItemDevuelto");
            for (Method m : ItemRetornable.class.getDeclaredMethods())
                if (buscados.contains(m.getName()))
                    assertFalse(Modifier.isPublic(m.getModifiers()), "ItemRetornable." + m.getName() + " no debe ser publico");
        }

        @Test
        void mismo_id_es_el_mismo_registro() {
            Retornable otro = Retornable.crear(UUID.randomUUID(), "otra", false);
            asignarId(otro, retornable.getId());
            assertAll(() -> assertEquals(retornable, otro), () -> assertEquals(retornable.hashCode(), otro.hashCode()));
        }
    }
}

