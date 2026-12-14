package com.jmmm.pos_project.Ventas.domain.aggregateRoot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;
import com.jmmm.pos_project.Ventas.domain.entity.Devolucion;
import com.jmmm.pos_project.Ventas.domain.entity.ItemVenta;
import static com.jmmm.pos_project.Ventas.domain.enumeration.EstadoVenta.*;

import com.jmmm.pos_project.Ventas.domain.enumeration.EstadoVenta;
import com.jmmm.pos_project.Ventas.domain.enumeration.MetodoPago;
import com.jmmm.pos_project.shared.domain.enumeration.UnidadMedida;


/**
 * Pruebas unitarias de dominio del agregado Venta (con ItemVenta y Devolucion).
 * Sin Spring, sin base de datos, sin mocks.
 *
 * Convenciones:
 *  - Se afirma por ID de regla (VENT-xx), nunca por el texto del mensaje.
 *  - assertRechaza(...) se usa cuando la regla todavía no tiene ID en el código;
 *    cuando se lo asignes, cámbialo por assertViolaRegla("VENT-NN", ...).
 *  - "POSIBLE FALLO" marca pruebas que describen el comportamiento correcto pero
 *    que el código actual podría no cumplir: si fallan, es lo que falta corregir.
 *
 * Datos base: una venta "estándar" suma 100.00 (item A 1 × 30.00 + item B 1 × 70.00).
 */
@DisplayName("Venta")
class VentaTest {

    // =====================================================================
    // datos y ayudas
    // =====================================================================
    private static final UUID USUARIO = UUID.randomUUID();
    private static final UUID SESION = UUID.randomUUID();
    private static final UUID ID_A = UUID.randomUUID();
    private static final UUID ID_B = UUID.randomUUID();
    private static final String FOLIO = "V-2026-11-17-0001";

    /** Ajusta al nombre de una unidad a granel (permite decimales) de tu enum. */
    private static final UnidadMedida GRANEL = UnidadMedida.KILOGRAMO;

    private static final List<EstadoVenta> ESTADOS = List.of(EN_CREACION, PENDIENTE, PRESTADO, PAGADO, CANCELADO);

    private static Dinero d(String valor) {
        return Dinero.de(valor);
    }

    private static BigDecimal n(String valor) {
        return new BigDecimal(valor);
    }
    
    private static void assertViolaRegla(String codigo, ThrowingCallable accion) {
        assertThatThrownBy(accion).isInstanceOfSatisfying(ReglaDeNegocioException.class,
                e -> assertThat(e.getRegla()).isEqualTo(codigo));
    }

    private static void assertRechaza(ThrowingCallable accion) {
        assertThatThrownBy(accion).isInstanceOf(ReglaDeNegocioException.class);
    }

    private static void agregar(Venta v, UUID idProducto, String nombre, String precio, String cantidad) {
        v.agregarItem(idProducto, false, nombre, d(precio), n(cantidad), UnidadMedida.PIEZA, false);
    }

    private static UUID idItem(Venta v, int indice) {
        return v.getItemsVenta().get(indice).getId();
    }

    private static Dinero suma(List<Devolucion> devoluciones) {
        return devoluciones.stream().map(Devolucion::getMontoTotalRegresado).reduce(Dinero.CERO, Dinero::sumar);
    }

    private static void cobrarEfectivo(Venta v, String monto) {
        v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d(monto), Dinero.CERO, null, USUARIO, SESION);
    }

    /** Total 100.00: A (1 × 30.00) y B (1 × 70.00). */
    private static Venta ventaEnCreacion() {
        Venta v = Venta.crear();
        agregar(v, ID_A, "Producto A", "30.00", "1");
        agregar(v, ID_B, "Producto B", "70.00", "1");
        return v;
    }

    private static Venta ventaPendiente() {
        Venta v = ventaEnCreacion();
        v.marcarPendiente();
        return v;
    }

    private static Venta ventaPrestada() {
        Venta v = ventaEnCreacion();
        v.marcarPrestado(USUARIO, SESION, FOLIO);
        return v;
    }

    private static Venta ventaPagada() {
        Venta v = ventaEnCreacion();
        cobrarEfectivo(v, "100.00");
        return v;
    }

    private static Venta ventaCancelada() {
        Venta v = ventaPagada();
        v.cancelarVenta(USUARIO, SESION, "motivo");
        return v;
    }

    private static Venta ventaEn(EstadoVenta estado) {
        return switch (estado) {
            case EN_CREACION -> ventaEnCreacion();
            case PENDIENTE -> ventaPendiente();
            case PRESTADO -> ventaPrestada();
            case PAGADO -> ventaPagada();
            case CANCELADO -> ventaCancelada();
            default -> throw new IllegalArgumentException("Estado sin constructor de prueba: " + estado);
        };
    }

    /** Total 100.00: Refresco (5 × 14.00 = 70.00) y Galletas (1 × 30.00), pagada en efectivo. */
    private static Venta ventaPagadaConCincoUnidades() {
        Venta v = Venta.crear();
        agregar(v, ID_A, "Refresco", "14.00", "5");
        agregar(v, ID_B, "Galletas", "30.00", "1");
        cobrarEfectivo(v, "100.00");
        return v;
    }

    // =====================================================================
    // crear
    // =====================================================================
    @Nested
    @DisplayName("crear")
    class Crear {

        @Test
        void nace_en_creacion_vacia_y_sin_cobro() {
            Venta v = Venta.crear();

            assertThat(v.getId()).isNotNull();
            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
            assertThat(v.getItemsVenta()).isEmpty();
            assertThat(v.getItemsDevueltos()).isEmpty();
            assertThat(v.getFolio()).isNull();
            assertThat(v.getIdUsuarioRealizado()).isNull();
            assertThat(v.getIdSesionRealizado()).isNull();
            assertThat(v.getMetodoPago()).isNull();
            assertThat(v.getFechaVentaRealizado()).isNull();
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(Dinero.CERO);
            assertThat(v.getMontoPagadoTransferencia()).isEqualTo(Dinero.CERO);
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
            assertThat(v.getTotal()).isEqualTo(Dinero.CERO);
            assertThat(v.obtenerCantidadItems()).isZero();
        }

        @Test
        void cada_venta_recibe_un_id_distinto() {
            assertThat(Venta.crear().getId()).isNotEqualTo(Venta.crear().getId());
        }
    }

    // =====================================================================
    // agregarItem (VENT-01, 02, 03, 04, 06, 07)
    // =====================================================================
    @Nested
    @DisplayName("agregarItem")
    class AgregarItem {

        @Test
        void producto_registrado_crea_un_item_con_sus_datos() {
            Venta v = Venta.crear();

            v.agregarItem(ID_A, false, "Coca Cola 600 ml", d("20.00"), n("2"), UnidadMedida.PIEZA, false);

            assertThat(v.obtenerCantidadItems()).isEqualTo(1);
            ItemVenta i = v.getItemsVenta().get(0);
            assertThat(i.getId()).isNotNull();
            assertThat(i.getIdProducto()).isEqualTo(ID_A);
            assertThat(i.isProductoNoRegistrado()).isFalse();
            assertThat(i.getNombreAlMomento()).isEqualTo("Coca Cola 600 ml");
            assertThat(i.getPrecioUnitarioAlMomento()).isEqualTo(d("20.00"));
            assertThat(i.getCantidad()).isEqualByComparingTo("2");
            assertThat(i.getMedida()).isEqualTo(UnidadMedida.PIEZA);
            assertThat(i.isMayoreo()).isFalse();
            assertThat(i.getSubtotal()).isEqualTo(d("40.00"));
        }

        @Test
        void el_total_es_la_suma_de_los_subtotales() {
            Venta v = Venta.crear();
            agregar(v, ID_A, "Coca", "20.00", "2");
            agregar(v, ID_B, "Pan", "5.00", "3");

            assertThat(v.getTotal()).isEqualTo(d("55.00"));
            assertThat(v.obtenerCantidadItems()).isEqualTo(2);
        }

        @Test
        void agregar_el_mismo_producto_suma_cantidades_VENT_06() {
            Venta v = Venta.crear();
            agregar(v, ID_A, "Coca", "20.00", "2");
            agregar(v, ID_A, "Coca", "20.00", "3");

            assertThat(v.obtenerCantidadItems()).isEqualTo(1);
            assertThat(v.getItemsVenta().get(0).getCantidad()).isEqualByComparingTo("5");
            assertThat(v.getTotal()).isEqualTo(d("100.00"));
        }

        @Test
        void productos_distintos_no_se_fusionan() {
            Venta v = ventaEnCreacion();

            assertThat(v.obtenerCantidadItems()).isEqualTo(2);
        }

        @Test
        void producto_no_registrado_conserva_su_nombre_sin_espacios_sobrantes() {
            Venta v = Venta.crear();

            v.agregarItem(null, true, "  Pan Dulce  ", d("8.50"), n("2"), UnidadMedida.PIEZA, false);

            ItemVenta i = v.getItemsVenta().get(0);
            assertThat(i.getIdProducto()).isNull();
            assertThat(i.isProductoNoRegistrado()).isTrue();
            assertThat(i.getNombreAlMomento()).isEqualTo("Pan Dulce"); // sin pasar a minúsculas
            assertThat(i.getSubtotal()).isEqualTo(d("17.00"));
        }

        @ParameterizedTest(name = "no registrado repetido: \"{0}\"")
        @ValueSource(strings = { "Pan Dulce", "pan dulce", "  PAN DULCE  " })
        void no_registrado_con_el_mismo_nombre_viola_VENT_04(String repetido) {
            Venta v = Venta.crear();
            v.agregarItem(null, true, "Pan Dulce", d("8.50"), n("1"), UnidadMedida.PIEZA, false);

            assertViolaRegla("VENT-04",
                    () -> v.agregarItem(null, true, repetido, d("9.00"), n("1"), UnidadMedida.PIEZA, false));

            assertThat(v.obtenerCantidadItems()).isEqualTo(1);
        }

        @Test
        void no_registrado_con_el_nombre_de_un_item_registrado_viola_VENT_04() {
            Venta v = Venta.crear();
            agregar(v, ID_A, "Coca Cola", "20.00", "1");

            assertViolaRegla("VENT-04",
                    () -> v.agregarItem(null, true, "coca cola", d("18.00"), n("1"), UnidadMedida.PIEZA, false));
        }

        @Test
        void el_id_de_producto_es_nulo_si_y_solo_si_es_no_registrado_VENT_07() {
            Venta v = Venta.crear();

            assertAll(
                    () -> assertViolaRegla("VENT-07",
                            () -> v.agregarItem(null, false, "X", d("5.00"), n("1"), UnidadMedida.PIEZA, false)),
                    () -> assertViolaRegla("VENT-07",
                            () -> v.agregarItem(ID_A, true, "X", d("5.00"), n("1"), UnidadMedida.PIEZA, false)));
        }

        @ParameterizedTest(name = "precio {0} en no registrado viola VENT-03")
        @ValueSource(strings = { "0", "-1" })
        void no_registrado_con_precio_no_positivo_viola_VENT_03(String precio) {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-03",
                    () -> v.agregarItem(null, true, "Algo", d(precio), n("1"), UnidadMedida.PIEZA, false));
        }

        @ParameterizedTest(name = "cantidad {0} viola VENT-01")
        @ValueSource(strings = { "0", "-1", "-0.5" })
        void cantidad_cero_o_negativa_viola_VENT_01(String cantidad) {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-01",
                    () -> v.agregarItem(ID_A, false, "X", d("5.00"), n(cantidad), UnidadMedida.PIEZA, false));
            assertThat(v.obtenerCantidadItems()).isZero();
        }

        @ParameterizedTest(name = "{0} no admite decimales (VENT-02)")
        @EnumSource(value = UnidadMedida.class, names = { "PIEZA", "PAQUETE" })
        void pieza_y_paquete_con_decimales_violan_VENT_02(UnidadMedida medida) {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-02",
                    () -> v.agregarItem(ID_A, false, "X", d("5.00"), n("1.5"), medida, false));
        }

        @Test
        void pieza_con_cantidad_entera_escrita_con_ceros_es_valida() {
            Venta v = Venta.crear();

            v.agregarItem(ID_A, false, "X", d("5.00"), n("2.00"), UnidadMedida.PIEZA, false);

            assertThat(v.obtenerCantidadItems()).isEqualTo(1);
        }

        @Test
        void a_granel_si_admite_decimales() {
            Venta v = Venta.crear();

            v.agregarItem(ID_A, false, "Arroz", d("22.00"), n("1.5"), GRANEL, false);

            assertThat(v.getItemsVenta().get(0).getSubtotal()).isEqualTo(d("33.00"));
        }

        @Test
        void parametros_nulos_se_rechazan() {
            Venta v = Venta.crear();

            assertAll(
                    () -> assertRechaza(() -> v.agregarItem(ID_A, false, null, d("5.00"), n("1"), UnidadMedida.PIEZA, false)),
                    () -> assertRechaza(() -> v.agregarItem(ID_A, false, "X", null, n("1"), UnidadMedida.PIEZA, false)),
                    () -> assertRechaza(() -> v.agregarItem(ID_A, false, "X", d("5.00"), null, UnidadMedida.PIEZA, false)),
                    () -> assertRechaza(() -> v.agregarItem(ID_A, false, "X", d("5.00"), n("1"), null, false)));
            assertThat(v.obtenerCantidadItems()).isZero();
        }

        @ParameterizedTest(name = "nombre no registrado \"{0}\" se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void no_registrado_con_nombre_vacio_se_rechaza(String nombre) {
            Venta v = Venta.crear();

            assertRechaza(() -> v.agregarItem(null, true, nombre, d("5.00"), n("1"), UnidadMedida.PIEZA, false));
        }
    }

    // =====================================================================
    // eliminarItem (VENT-08)
    // =====================================================================
    @Nested
    @DisplayName("eliminarItem")
    class EliminarItem {

        @Test
        void quita_el_item_indicado_y_actualiza_el_total() {
            Venta v = ventaEnCreacion();
            UUID idA = idItem(v, 0);

            v.eliminarItem(idA);

            assertThat(v.getItemsVenta()).extracting(ItemVenta::getIdProducto).containsExactly(ID_B);
            assertThat(v.getTotal()).isEqualTo(d("70.00"));
        }

        @Test
        void se_puede_dejar_la_venta_sin_items_mientras_se_edita() {
            Venta v = Venta.crear();
            agregar(v, ID_A, "A", "10.00", "1");

            v.eliminarItem(idItem(v, 0));

            assertThat(v.obtenerCantidadItems()).isZero();
            assertThat(v.getTotal()).isEqualTo(Dinero.CERO);
        }

        @Test
        void item_inexistente_viola_VENT_08_y_no_cambia_nada() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-08", () -> v.eliminarItem(UUID.randomUUID()));

            assertThat(v.obtenerCantidadItems()).isEqualTo(2);
        }

        @Test
        void id_nulo_viola_VENT_08() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-08", () -> v.eliminarItem(null));
        }
    }

    // =====================================================================
    // modificarCantidadItem (VENT-01, 02, 08)
    // =====================================================================
    @Nested
    @DisplayName("modificarCantidadItem")
    class ModificarCantidadItem {

        @Test
        void cambia_la_cantidad_absoluta_y_recalcula_subtotal_y_total() {
            Venta v = ventaEnCreacion();

            v.modificarCantidadItem(idItem(v, 0), n("3"));

            assertThat(v.getItemsVenta().get(0).getCantidad()).isEqualByComparingTo("3");
            assertThat(v.getItemsVenta().get(0).getSubtotal()).isEqualTo(d("90.00"));
            assertThat(v.getTotal()).isEqualTo(d("160.00"));
        }

        @Test
        void se_puede_disminuir_la_cantidad() {
            Venta v = Venta.crear();
            agregar(v, ID_A, "A", "10.00", "5");

            v.modificarCantidadItem(idItem(v, 0), n("2"));

            assertThat(v.getTotal()).isEqualTo(d("20.00"));
        }

        @ParameterizedTest(name = "cantidad 0 viola VENT-01")
        @ValueSource(strings = { "0", "-1" })
        void cantidad_cero_o_negativa_viola_VENT_01(String cantidad) {
            // POSIBLE FALLO: ItemVenta.modificarCantidad lanza la excepción sin el ID VENT-01
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-01", () -> v.modificarCantidadItem(idItem(v, 0), n(cantidad)));

            assertThat(v.getItemsVenta().get(0).getCantidad()).isEqualByComparingTo("1");
        }

        @Test
        void pieza_con_decimales_viola_VENT_02() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-02", () -> v.modificarCantidadItem(idItem(v, 0), n("2.5")));
        }

        @Test
        void a_granel_admite_decimales() {
            Venta v = Venta.crear();
            v.agregarItem(ID_A, false, "Arroz", d("22.00"), n("1"), GRANEL, false);

            v.modificarCantidadItem(idItem(v, 0), n("0.5"));

            assertThat(v.getTotal()).isEqualTo(d("11.00"));
        }

        @Test
        void la_misma_cantidad_se_rechaza() {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.modificarCantidadItem(idItem(v, 0), n("1")));
        }

        @Test
        void cantidad_nula_se_rechaza() {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.modificarCantidadItem(idItem(v, 0), null));
        }

        @Test
        void item_inexistente_o_nulo_viola_VENT_08() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertViolaRegla("VENT-08", () -> v.modificarCantidadItem(UUID.randomUUID(), n("2"))),
                    () -> assertViolaRegla("VENT-08", () -> v.modificarCantidadItem(null, n("2"))));
        }
    }

    // =====================================================================
    // modificarEsMayoreo
    // =====================================================================
    @Nested
    @DisplayName("modificarEsMayoreo")
    class ModificarEsMayoreo {

        @Test
        void cambia_el_flag_el_precio_y_recalcula_subtotal_y_total() {
            // POSIBLE FALLO: si ItemVenta.modificarEsMayoreo no recalcula el subtotal, el total no cambia
            Venta v = ventaEnCreacion();

            v.modificarEsMayoreo(idItem(v, 0), true, d("25.00"));

            ItemVenta i = v.getItemsVenta().get(0);
            assertThat(i.isMayoreo()).isTrue();
            assertThat(i.getPrecioUnitarioAlMomento()).isEqualTo(d("25.00"));
            assertThat(i.getSubtotal()).isEqualTo(d("25.00"));
            assertThat(v.getTotal()).isEqualTo(d("95.00"));
        }

        @Test
        void se_puede_volver_a_menudeo() {
            Venta v = ventaEnCreacion();
            v.modificarEsMayoreo(idItem(v, 0), true, d("25.00"));

            v.modificarEsMayoreo(idItem(v, 0), false, d("30.00"));

            assertThat(v.getItemsVenta().get(0).isMayoreo()).isFalse();
            assertThat(v.getTotal()).isEqualTo(d("100.00"));
        }

        @Test
        void el_mismo_flag_se_rechaza() {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.modificarEsMayoreo(idItem(v, 0), false, d("30.00")));
        }

        @Test
        void precio_nulo_cero_o_negativo_se_rechaza() {
            Venta v = ventaEnCreacion();
            UUID id = idItem(v, 0);

            assertAll(
                    () -> assertRechaza(() -> v.modificarEsMayoreo(id, true, null)),
                    () -> assertRechaza(() -> v.modificarEsMayoreo(id, true, Dinero.CERO)),
                    () -> assertRechaza(() -> v.modificarEsMayoreo(id, true, d("-1.00"))));
            assertThat(v.getItemsVenta().get(0).isMayoreo()).isFalse();
        }

        @Test
        void item_inexistente_viola_VENT_08() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-08", () -> v.modificarEsMayoreo(UUID.randomUUID(), true, d("25.00")));
        }
    }

    // =====================================================================
    // agregarTitulo (VENT-27)
    // =====================================================================
    @Nested
    @DisplayName("agregarTitulo")
    class AgregarTitulo {

        @Test
        void asigna_el_titulo_sin_espacios_sobrantes() {
            Venta v = ventaEnCreacion();

            v.agregarTitulo("  Mesa 3  ");

            assertThat(v.getTitulo()).isEqualTo("Mesa 3");
        }

        @Test
        void un_titulo_nuevo_reemplaza_al_anterior() {
            Venta v = ventaEnCreacion();
            v.agregarTitulo("Mesa 3");

            v.agregarTitulo("Mesa 4");

            assertThat(v.getTitulo()).isEqualTo("Mesa 4");
        }

        @Test
        void titulo_de_50_caracteres_es_valido() {
            Venta v = ventaEnCreacion();

            v.agregarTitulo("t".repeat(50));

            assertThat(v.getTitulo()).hasSize(50);
        }

        @Test
        void titulo_de_51_caracteres_viola_VENT_27_y_no_cambia_el_anterior() {
            Venta v = ventaEnCreacion();
            v.agregarTitulo("Mesa 3");

            assertViolaRegla("VENT-27", () -> v.agregarTitulo("t".repeat(51)));

            assertThat(v.getTitulo()).isEqualTo("Mesa 3");
        }

        @ParameterizedTest(name = "titulo \"{0}\" se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void titulo_nulo_o_en_blanco_se_rechaza(String titulo) {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.agregarTitulo(titulo));
        }
    }

    // =====================================================================
    // marcarPendiente (VENT-11, VENT-21)
    // =====================================================================
    @Nested
    @DisplayName("marcarPendiente")
    class MarcarPendiente {

        @Test
        void una_venta_en_creacion_con_items_pasa_a_pendiente() {
            Venta v = ventaEnCreacion();

            v.marcarPendiente();

            assertThat(v.getEstado()).isEqualTo(PENDIENTE);
        }

        @Test
        void sin_items_viola_VENT_21() {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-21", v::marcarPendiente);

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
        }

        @Test
        void una_pendiente_no_se_puede_marcar_de_nuevo_VENT_11() {
            Venta v = ventaPendiente();

            assertViolaRegla("VENT-11", v::marcarPendiente);
        }

        @Test
        void una_pendiente_sigue_permitiendo_editar_items() {
            Venta v = ventaPendiente();

            agregar(v, UUID.randomUUID(), "Nuevo", "5.00", "1");

            assertThat(v.obtenerCantidadItems()).isEqualTo(3);
            assertThat(v.getEstado()).isEqualTo(PENDIENTE);
        }
    }

    // =====================================================================
    // registrarVenta (VENT-14 a VENT-21, VENT-28, VENT-30, VENT-31)
    // =====================================================================
    @Nested
    @DisplayName("registrarVenta")
    class RegistrarVenta {

        // ---- efectivo ----

        @Test
        void efectivo_exacto_queda_pagada_con_todos_los_datos_del_cobro() {
            Venta v = ventaEnCreacion();
            LocalDateTime antes = LocalDateTime.now();

            cobrarEfectivo(v, "100.00");

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMetodoPago()).isEqualTo(MetodoPago.EFECTIVO);
            assertThat(v.getFolio()).isEqualTo(FOLIO);
            assertThat(v.getIdUsuarioRealizado()).isEqualTo(USUARIO);
            assertThat(v.getIdSesionRealizado()).isEqualTo(SESION);
            assertThat(v.getFechaVentaRealizado()).isBetween(antes, LocalDateTime.now());
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(d("100.00"));
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
            assertThat(v.getEfectivoNeto()).isEqualTo(d("100.00"));
        }

        @Test
        void efectivo_con_excedente_registra_el_cambio_y_el_efectivo_neto() {
            Venta v = ventaEnCreacion();

            cobrarEfectivo(v, "150.00");

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(d("150.00"));
            assertThat(v.getMontoCambio()).isEqualTo(d("50.00"));
            assertThat(v.getEfectivoNeto()).isEqualTo(d("100.00"));
        }

        @Test
        void efectivo_menor_al_total_viola_VENT_20_y_no_cambia_nada() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-20", () -> cobrarEfectivo(v, "99.99"));

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
            assertThat(v.getFolio()).isNull();
            assertThat(v.getMetodoPago()).isNull();
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(Dinero.CERO);
        }

        @Test
        void efectivo_con_monto_de_transferencia_viola_VENT_18() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-18", () -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO,
                    d("100.00"), d("5.00"), null, USUARIO, SESION));
        }

        // ---- transferencia ----

        @Test
        void transferencia_exacta_queda_pagada_con_su_codigo_y_sin_efectivo() {
            Venta v = ventaEnCreacion();

            v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA, Dinero.CERO, d("100.00"), "SPEI-0001", USUARIO, SESION);

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMetodoPago()).isEqualTo(MetodoPago.TRANSFERENCIA);
            assertThat(v.getMontoPagadoTransferencia()).isEqualTo(d("100.00"));
            assertThat(v.getCodigoTransferencia()).isEqualTo("SPEI-0001");
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
            assertThat(v.getEfectivoNeto()).isEqualTo(Dinero.CERO);
        }

        @Test
        void transferencia_con_monto_en_efectivo_viola_VENT_18() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-18", () -> v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                    d("5.00"), d("100.00"), "SPEI-0001", USUARIO, SESION));
        }

        @ParameterizedTest(name = "codigo \"{0}\" viola VENT-30")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void transferencia_sin_codigo_viola_VENT_30(String codigo) {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-30", () -> v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                    Dinero.CERO, d("100.00"), codigo, USUARIO, SESION));
        }

        @Test
        void codigo_de_34_caracteres_es_valido_y_de_35_viola_VENT_31() {
            Venta v = ventaEnCreacion();
            Venta otra = ventaEnCreacion();

            v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA, Dinero.CERO, d("100.00"), "A".repeat(34), USUARIO, SESION);

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertViolaRegla("VENT-31", () -> otra.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                    Dinero.CERO, d("100.00"), "A".repeat(35), USUARIO, SESION));
        }

        @Test
        void transferencia_menor_al_total_viola_VENT_20() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-20", () -> v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                    Dinero.CERO, d("99.99"), "SPEI-0001", USUARIO, SESION));
        }

        @Test
        void transferencia_mayor_al_total_se_rechaza() {
            // Regla sin ID todavía (propuesta VENT-32): cuando la tenga, usa assertViolaRegla
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                    Dinero.CERO, d("120.00"), "SPEI-0001", USUARIO, SESION));

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
        }

        // ---- mixto ----

        @Test
        void mixto_exacto_queda_pagada_sin_cambio() {
            Venta v = ventaEnCreacion();

            v.registrarVenta(FOLIO, MetodoPago.MIXTO, d("40.00"), d("60.00"), "REF-123", USUARIO, SESION);

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMetodoPago()).isEqualTo(MetodoPago.MIXTO);
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(d("40.00"));
            assertThat(v.getMontoPagadoTransferencia()).isEqualTo(d("60.00"));
            assertThat(v.getCodigoTransferencia()).isEqualTo("REF-123");
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
            assertThat(v.getEfectivoNeto()).isEqualTo(d("40.00"));
        }

        @Test
        void mixto_con_excedente_calcula_el_cambio_y_el_efectivo_neto() {
            Venta v = ventaEnCreacion();

            v.registrarVenta(FOLIO, MetodoPago.MIXTO, d("50.00"), d("60.00"), "REF-123", USUARIO, SESION);

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMontoCambio()).isEqualTo(d("10.00"));
            assertThat(v.getEfectivoNeto()).isEqualTo(d("40.00"));
        }

        @Test
        void mixto_con_un_monto_en_cero_viola_VENT_17() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertViolaRegla("VENT-17", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            Dinero.CERO, d("100.00"), "REF-123", USUARIO, SESION)),
                    () -> assertViolaRegla("VENT-17", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            d("100.00"), Dinero.CERO, "REF-123", USUARIO, SESION)));
        }

        @Test
        void mixto_donde_un_tipo_cubre_todo_el_total_viola_VENT_28() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertViolaRegla("VENT-28", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            d("100.00"), d("10.00"), "REF-123", USUARIO, SESION)),
                    () -> assertViolaRegla("VENT-28", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            d("10.00"), d("100.00"), "REF-123", USUARIO, SESION)));
        }

        @Test
        void mixto_menor_al_total_viola_VENT_20() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-20", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                    d("40.00"), d("50.00"), "REF-123", USUARIO, SESION));
        }

        @Test
        void mixto_exige_codigo_de_transferencia_VENT_30_y_de_maximo_34_VENT_31() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertViolaRegla("VENT-30", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            d("40.00"), d("60.00"), null, USUARIO, SESION)),
                    () -> assertViolaRegla("VENT-31", () -> v.registrarVenta(FOLIO, MetodoPago.MIXTO,
                            d("40.00"), d("60.00"), "A".repeat(35), USUARIO, SESION)));
        }

        // ---- validaciones generales ----

        @Test
        void liquidacion_no_es_un_metodo_valido_para_cobrar() {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.LIQUIDACION,
                    d("100.00"), Dinero.CERO, null, USUARIO, SESION));

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
        }

        @Test
        void sin_items_viola_VENT_21() {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-21", () -> cobrarEfectivo(v, "0.00"));
        }

        @ParameterizedTest(name = "folio \"{0}\" viola VENT-14")
        @ValueSource(strings = { "V-2026-11-17-001", "2026-11-17-0001", "V-20261117-0001",
                "v-2026-11-17-0001", "V-2026-11-17-00012", "V-2026-1-17-0001" })
        void folio_con_formato_invalido_viola_VENT_14(String folio) {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-14", () -> v.registrarVenta(folio, MetodoPago.EFECTIVO,
                    d("100.00"), Dinero.CERO, null, USUARIO, SESION));
        }

        @ParameterizedTest(name = "folio \"{0}\" se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " " })
        void folio_nulo_o_en_blanco_se_rechaza(String folio) {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.registrarVenta(folio, MetodoPago.EFECTIVO,
                    d("100.00"), Dinero.CERO, null, USUARIO, SESION));
        }

        @Test
        void montos_negativos_violan_VENT_16() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertViolaRegla("VENT-16", () -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO,
                            d("-1.00"), Dinero.CERO, null, USUARIO, SESION)),
                    () -> assertViolaRegla("VENT-16", () -> v.registrarVenta(FOLIO, MetodoPago.TRANSFERENCIA,
                            Dinero.CERO, d("-1.00"), "SPEI-0001", USUARIO, SESION)));
        }

        @Test
        void parametros_nulos_se_rechazan_y_la_venta_no_cambia() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d("100.00"), Dinero.CERO, null, null, SESION)),
                    () -> assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d("100.00"), Dinero.CERO, null, USUARIO, null)),
                    () -> assertRechaza(() -> v.registrarVenta(FOLIO, null, d("100.00"), Dinero.CERO, null, USUARIO, SESION)),
                    () -> assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, null, Dinero.CERO, null, USUARIO, SESION)),
                    () -> assertRechaza(() -> v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d("100.00"), null, null, USUARIO, SESION)));
            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
            assertThat(v.getFolio()).isNull();
        }

        @Test
        void solo_se_puede_cobrar_una_vez_VENT_15() {
            Venta v = ventaPagada();

            assertViolaRegla("VENT-15", () -> cobrarEfectivo(v, "100.00"));
        }

        @Test
        void una_venta_pendiente_la_cobra_otro_usuario_y_queda_a_su_nombre() {
            Venta v = ventaPendiente();
            UUID otroUsuario = UUID.randomUUID();
            UUID otraSesion = UUID.randomUUID();

            v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d("100.00"), Dinero.CERO, null, otroUsuario, otraSesion);

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getIdUsuarioRealizado()).isEqualTo(otroUsuario);
            assertThat(v.getIdSesionRealizado()).isEqualTo(otraSesion);
        }
    }

    // =====================================================================
    // marcarPrestado (VENT-12, VENT-14, VENT-21)
    // =====================================================================
    @Nested
    @DisplayName("marcarPrestado")
    class MarcarPrestado {

        @Test
        void queda_prestada_con_folio_usuario_sesion_y_fecha_pero_sin_cobro() {
            Venta v = ventaEnCreacion();
            LocalDateTime antes = LocalDateTime.now();

            v.marcarPrestado(USUARIO, SESION, FOLIO);

            assertThat(v.getEstado()).isEqualTo(PRESTADO);
            assertThat(v.getFolio()).isEqualTo(FOLIO);
            assertThat(v.getIdUsuarioRealizado()).isEqualTo(USUARIO);
            assertThat(v.getIdSesionRealizado()).isEqualTo(SESION);
            assertThat(v.getFechaVentaRealizado()).isBetween(antes, LocalDateTime.now());
            assertThat(v.getFechaUltimaModificacion()).isNotNull();
            assertThat(v.getMetodoPago()).isNull();
            assertThat(v.getMontoPagadoEfectivo()).isEqualTo(Dinero.CERO);
            assertThat(v.getEfectivoNeto()).isEqualTo(Dinero.CERO);
        }

        @Test
        void una_venta_pendiente_tambien_se_puede_prestar() {
            Venta v = ventaPendiente();

            v.marcarPrestado(USUARIO, SESION, FOLIO);

            assertThat(v.getEstado()).isEqualTo(PRESTADO);
        }

        @Test
        void sin_items_viola_VENT_21() {
            Venta v = Venta.crear();

            assertViolaRegla("VENT-21", () -> v.marcarPrestado(USUARIO, SESION, FOLIO));

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
        }

        @Test
        void folio_invalido_viola_VENT_14() {
            Venta v = ventaEnCreacion();

            assertViolaRegla("VENT-14", () -> v.marcarPrestado(USUARIO, SESION, "V-2026-11-17-001"));

            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
            assertThat(v.getFolio()).isNull();
        }

        @ParameterizedTest(name = "folio \"{0}\" se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " " })
        void folio_nulo_o_en_blanco_se_rechaza(String folio) {
            Venta v = ventaEnCreacion();

            assertRechaza(() -> v.marcarPrestado(USUARIO, SESION, folio));
        }

        @Test
        void usuario_o_sesion_nulos_se_rechazan() {
            Venta v = ventaEnCreacion();

            assertAll(
                    () -> assertRechaza(() -> v.marcarPrestado(null, SESION, FOLIO)),
                    () -> assertRechaza(() -> v.marcarPrestado(USUARIO, null, FOLIO)));
            assertThat(v.getEstado()).isEqualTo(EN_CREACION);
        }
    }

    // =====================================================================
    // registrarDevolucion (VENT-08, 22, 23, 24, 25)
    // =====================================================================
    @Nested
    @DisplayName("registrarDevolucion")
    class RegistrarDevolucion {

        @Test
        void devolucion_parcial_registra_quien_cuanto_y_cuanto_dinero() {
            Venta v = ventaPagadaConCincoUnidades();
            UUID idRefresco = idItem(v, 0);

            Devolucion d = v.registrarDevolucion(idRefresco, USUARIO, SESION, "  Producto dañado  ", n("2"));

            assertThat(d.getIdItemVenta()).isEqualTo(idRefresco);
            assertThat(d.getIdUsuarioDevuelto()).isEqualTo(USUARIO);
            assertThat(d.getIdSesionDevuelto()).isEqualTo(SESION);
            assertThat(d.getCantidadDevuelta()).isEqualByComparingTo("2");
            assertThat(d.getPrecioUnitarioCobrado()).isEqualTo(d("14.00"));
            assertThat(d.getMontoTotalRegresado()).isEqualTo(d("28.00"));
            assertThat(d.getRazon()).isEqualTo("Producto dañado");
            assertThat(d.getFechaDevolucion()).isNotNull();
            assertThat(v.getItemsDevueltos()).containsExactly(d);
            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getTotalNeto()).isEqualTo(d("72.00"));
        }

        @Test
        void varias_devoluciones_del_mismo_item_son_independientes() {
            Venta v = ventaPagadaConCincoUnidades();

            Devolucion primera = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, "a", n("2"));
            Devolucion segunda = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, "b", n("3"));

            assertThat(v.getItemsDevueltos()).hasSize(2);
            assertThat(primera.getId()).isNotEqualTo(segunda.getId());
            assertThat(primera.getMontoTotalRegresado()).isEqualTo(d("28.00"));
            assertThat(segunda.getMontoTotalRegresado()).isEqualTo(d("42.00")); // lo que faltaba del subtotal
        }

        @Test
        void la_devolucion_que_completa_el_item_reembolsa_lo_que_falta_sin_perder_centavos() {
            Venta v = Venta.crear();
            v.agregarItem(ID_A, false, "Especia", d("0.05"), n("0.5"), GRANEL, false); // subtotal 0.03
            cobrarEfectivo(v, "0.03");

            Devolucion a = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("0.25"));
            Devolucion b = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("0.25"));

            assertThat(a.getMontoTotalRegresado().sumar(b.getMontoTotalRegresado())).isEqualTo(d("0.03"));
        }

        @Test
        void devolver_todo_de_una_vez_cancela_la_venta() {
            Venta v = ventaPagada();

            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));
            assertThat(v.getEstado()).isEqualTo(PAGADO);
            v.registrarDevolucion(idItem(v, 1), USUARIO, SESION, "Cliente se arrepintió", n("1"));

            assertThat(v.getEstado()).isEqualTo(CANCELADO);
            assertThat(v.getRazonCancelado()).isEqualTo("Cliente se arrepintió");
            assertThat(v.getTotalNeto()).isEqualTo(Dinero.CERO);
        }

        @Test
        void devolver_todo_por_partes_cancela_con_la_ultima() {
            Venta v = ventaPagadaConCincoUnidades();

            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("2"));
            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("3"));
            assertThat(v.getEstado()).isEqualTo(PAGADO);
            v.registrarDevolucion(idItem(v, 1), USUARIO, SESION, null, n("1"));

            assertThat(v.getEstado()).isEqualTo(CANCELADO);
        }

        @Test
        void exceder_lo_vendido_viola_VENT_25_y_no_registra_nada() {
            Venta v = ventaPagadaConCincoUnidades();

            assertViolaRegla("VENT-25", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("6")));

            assertThat(v.getItemsDevueltos()).isEmpty();
            assertThat(v.getEstado()).isEqualTo(PAGADO);
        }

        @Test
        void exceder_lo_que_queda_despues_de_otra_devolucion_viola_VENT_25() {
            Venta v = ventaPagadaConCincoUnidades();
            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("3"));

            assertViolaRegla("VENT-25", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("3")));

            assertThat(v.getItemsDevueltos()).hasSize(1);
        }

        @ParameterizedTest(name = "cantidad {0} viola VENT-23")
        @ValueSource(strings = { "0", "-1" })
        void cantidad_no_positiva_viola_VENT_23(String cantidad) {
            Venta v = ventaPagada();

            assertViolaRegla("VENT-23", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n(cantidad)));
        }

        @Test
        void cantidad_nula_viola_VENT_23() {
            Venta v = ventaPagada();

            assertViolaRegla("VENT-23", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, null));
        }

        @Test
        void razon_de_201_caracteres_viola_VENT_22_y_de_200_es_valida() {
            Venta v = ventaPagadaConCincoUnidades();

            assertViolaRegla("VENT-22", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, "r".repeat(201), n("1")));
            Devolucion ok = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, "r".repeat(200), n("1"));

            assertThat(ok.getRazon()).hasSize(200);
            assertThat(v.getItemsDevueltos()).hasSize(1);
        }

        @ParameterizedTest(name = "razon \"{0}\" queda sin razon")
        @NullAndEmptySource
        @ValueSource(strings = { "   " })
        void la_razon_es_opcional_y_en_blanco_queda_nula(String razon) {
            Venta v = ventaPagadaConCincoUnidades();

            Devolucion d = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, razon, n("1"));

            assertThat(d.getRazon()).isNull();
        }

        @Test
        void usuario_o_sesion_nulos_se_rechazan_y_no_crean_devolucion() {
            Venta v = ventaPagada();

            assertAll(
                    () -> assertRechaza(() -> v.registrarDevolucion(idItem(v, 0), null, SESION, null, n("1"))),
                    () -> assertRechaza(() -> v.registrarDevolucion(idItem(v, 0), USUARIO, null, null, n("1"))));
            assertThat(v.getItemsDevueltos()).isEmpty();
        }

        @Test
        void item_inexistente_o_nulo_viola_VENT_08() {
            Venta v = ventaPagada();

            assertAll(
                    () -> assertViolaRegla("VENT-08", () -> v.registrarDevolucion(UUID.randomUUID(), USUARIO, SESION, null, n("1"))),
                    () -> assertViolaRegla("VENT-08", () -> v.registrarDevolucion(null, USUARIO, SESION, null, n("1"))));
        }

        @Test
        void en_un_prestamo_la_devolucion_baja_el_total_neto_y_devolver_todo_cancela() {
            Venta v = ventaPrestada();

            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));
            assertThat(v.getEstado()).isEqualTo(PRESTADO);
            assertThat(v.getTotalNeto()).isEqualTo(d("70.00"));

            v.registrarDevolucion(idItem(v, 1), USUARIO, SESION, null, n("1"));
            assertThat(v.getEstado()).isEqualTo(CANCELADO);
        }

        @Test
        void actualiza_la_fecha_de_ultima_modificacion() {
            Venta v = ventaPagadaConCincoUnidades();
            LocalDateTime antes = LocalDateTime.now();

            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));

            assertThat(v.getFechaUltimaModificacion()).isNotNull().isBetween(antes, LocalDateTime.now());
        }
    }

    // =====================================================================
    // cancelarVenta (VENT-09, VENT-10)
    // =====================================================================
    @Nested
    @DisplayName("cancelarVenta")
    class CancelarVenta {

        @Test
        void cancelar_devuelve_lo_cobrado_y_no_el_efectivo_recibido() {
            Venta v = ventaEnCreacion();
            cobrarEfectivo(v, "120.00"); // total 100, cambio 20

            List<Devolucion> devoluciones = v.cancelarVenta(USUARIO, SESION, "Cliente devolvió todo");

            assertThat(devoluciones).hasSize(2);
            assertThat(suma(devoluciones)).isEqualTo(d("100.00"));
            assertThat(v.getEstado()).isEqualTo(CANCELADO);
            assertThat(v.getRazonCancelado()).isEqualTo("Cliente devolvió todo");
            assertThat(v.getTotalNeto()).isEqualTo(Dinero.CERO);
            assertThat(devoluciones).allSatisfy(d -> {
                assertThat(d.getIdUsuarioDevuelto()).isEqualTo(USUARIO);
                assertThat(d.getIdSesionDevuelto()).isEqualTo(SESION);
            });
        }

        @Test
        void despues_de_una_devolucion_solo_devuelve_lo_que_queda() {
            Venta v = ventaPagada();
            Devolucion previa = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1")); // A: 30.00

            List<Devolucion> nuevas = v.cancelarVenta(USUARIO, SESION, "resto");

            assertThat(nuevas).hasSize(1);
            assertThat(nuevas.get(0).getIdItemVenta()).isEqualTo(idItem(v, 1));
            assertThat(nuevas.get(0).getMontoTotalRegresado()).isEqualTo(d("70.00"));
            assertThat(previa.getMontoTotalRegresado().sumar(suma(nuevas))).isEqualTo(d("100.00"));
        }

        @Test
        void con_un_item_parcialmente_devuelto_reembolsa_lo_que_falta_de_su_subtotal() {
            Venta v = ventaPagadaConCincoUnidades();
            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("2")); // 28.00

            List<Devolucion> nuevas = v.cancelarVenta(USUARIO, SESION, null);

            assertThat(nuevas).hasSize(2);
            assertThat(nuevas.get(0).getCantidadDevuelta()).isEqualByComparingTo("3");
            assertThat(nuevas.get(0).getMontoTotalRegresado()).isEqualTo(d("42.00"));
            assertThat(nuevas.get(1).getMontoTotalRegresado()).isEqualTo(d("30.00"));
        }

        @Test
        void un_prestamo_tambien_se_puede_cancelar_y_devuelve_todos_los_items() {
            Venta v = ventaPrestada();

            List<Devolucion> devoluciones = v.cancelarVenta(USUARIO, SESION, "Ya no lo quiso");

            assertThat(v.getEstado()).isEqualTo(CANCELADO);
            assertThat(devoluciones).hasSize(2);
            assertThat(suma(devoluciones)).isEqualTo(d("100.00"));
        }

        @Test
        void la_razon_es_opcional() {
            Venta v = ventaPagada();

            v.cancelarVenta(USUARIO, SESION, null);

            assertThat(v.getEstado()).isEqualTo(CANCELADO);
            assertThat(v.getRazonCancelado()).isNull();
        }

        @Test
        void razon_de_201_caracteres_viola_VENT_09_sin_dejar_devoluciones_a_medias() {
            Venta v = ventaPagada();

            assertViolaRegla("VENT-09", () -> v.cancelarVenta(USUARIO, SESION, "r".repeat(201)));

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getItemsDevueltos()).isEmpty();
        }

        @Test
        void usuario_o_sesion_nulos_se_rechazan_sin_crear_devoluciones() {
            Venta v = ventaPagada();

            assertAll(
                    () -> assertRechaza(() -> v.cancelarVenta(null, SESION, "x")),
                    () -> assertRechaza(() -> v.cancelarVenta(USUARIO, null, "x")));
            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getItemsDevueltos()).isEmpty();
        }

        @Test
        void no_se_puede_cancelar_dos_veces_VENT_10() {
            Venta v = ventaCancelada();

            assertViolaRegla("VENT-10", () -> v.cancelarVenta(USUARIO, SESION, "otra vez"));
        }

        @Test
        void actualiza_la_fecha_de_ultima_modificacion() {
            Venta v = ventaPagada();
            LocalDateTime antes = LocalDateTime.now();

            v.cancelarVenta(USUARIO, SESION, "x");

            assertThat(v.getFechaUltimaModificacion()).isNotNull().isBetween(antes, LocalDateTime.now());
        }
    }

    // =====================================================================
    // liquidarPrestamo (VENT-29) y total neto
    // =====================================================================
    @Nested
    @DisplayName("liquidarPrestamo")
    class LiquidarPrestamo {

        @Test
        void abono_igual_al_total_pasa_a_pagada_sin_cambio() {
            Venta v = ventaPrestada();

            v.liquidarPrestamo(d("100.00"));

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMetodoPago()).isEqualTo(MetodoPago.LIQUIDACION);
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
            assertThat(v.getFechaUltimaModificacion()).isNotNull();
        }

        @Test
        void abono_mayor_registra_el_excedente_como_cambio() {
            Venta v = ventaPrestada();

            v.liquidarPrestamo(d("120.00"));

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMontoCambio()).isEqualTo(d("20.00"));
        }

        @Test
        void abono_menor_al_total_se_rechaza_y_sigue_prestada() {
            Venta v = ventaPrestada();

            assertRechaza(() -> v.liquidarPrestamo(d("99.99")));

            assertThat(v.getEstado()).isEqualTo(PRESTADO);
        }

        @Test
        void abono_nulo_se_rechaza() {
            Venta v = ventaPrestada();

            assertRechaza(() -> v.liquidarPrestamo(null));
        }

        @Test
        void se_liquida_contra_el_total_neto_despues_de_una_devolucion() {
            Venta v = ventaPrestada();
            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1")); // neto 70.00

            assertThat(v.getTotalNeto()).isEqualTo(d("70.00"));
            assertRechaza(() -> v.liquidarPrestamo(d("60.00")));
            v.liquidarPrestamo(d("80.00"));

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getMontoCambio()).isEqualTo(d("10.00"));
        }

        @Test
        void una_venta_liquidada_ya_permite_devoluciones() {
            Venta v = ventaPrestada();
            v.liquidarPrestamo(d("100.00"));

            Devolucion d = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));

            assertThat(d.getMontoTotalRegresado()).isEqualTo(d("30.00"));
        }
    }

    // =====================================================================
    // totales y efectivo neto
    // =====================================================================
    @Nested
    @DisplayName("totales y efectivo neto")
    class Totales {

        @Test
        void total_neto_sin_devoluciones_es_igual_al_total() {
            Venta v = ventaPagada();

            assertThat(v.getTotalNeto()).isEqualTo(v.getTotal());
        }

        @Test
        void el_total_bruto_no_cambia_con_las_devoluciones() {
            Venta v = ventaPagadaConCincoUnidades();

            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("2"));

            assertThat(v.getTotal()).isEqualTo(d("100.00"));
            assertThat(v.getTotalNeto()).isEqualTo(d("72.00"));
        }

        @Test
        void efectivo_neto_es_cero_mientras_no_haya_cobro() {
            assertThat(ventaEnCreacion().getEfectivoNeto()).isEqualTo(Dinero.CERO);
            assertThat(ventaPendiente().getEfectivoNeto()).isEqualTo(Dinero.CERO);
        }

        @Test
        void efectivo_neto_de_una_venta_pagada_en_efectivo_con_cambio() {
            Venta v = ventaEnCreacion();
            cobrarEfectivo(v, "120.00");

            assertThat(v.getEfectivoNeto()).isEqualTo(d("100.00"));
        }

        @Test
        void efectivo_neto_de_prestamos_y_liquidaciones_es_cero() {
            Venta prestada = ventaPrestada();
            Venta liquidada = ventaPrestada();
            liquidada.liquidarPrestamo(d("120.00")); // el efectivo de un préstamo entra por sus abonos, no por la venta

            assertThat(prestada.getEfectivoNeto()).isEqualTo(Dinero.CERO);
            assertThat(liquidada.getEfectivoNeto()).isEqualTo(Dinero.CERO);
        }

        @Test
        void una_venta_pagada_y_luego_cancelada_conserva_el_efectivo_que_recibio() {
            Venta v = ventaCancelada(); // el reembolso es otro movimiento, no borra el cobro

            assertThat(v.getEfectivoNeto()).isEqualTo(d("100.00"));
        }
    }

    // =====================================================================
    // fecha de ultima modificacion
    // =====================================================================
    @Nested
    @DisplayName("fechaUltimaModificacion")
    class FechaUltimaModificacion {

        @Test
        void editar_en_creacion_o_pendiente_no_la_marca() {
            Venta enCreacion = ventaEnCreacion();
            enCreacion.modificarCantidadItem(idItem(enCreacion, 0), n("2"));
            Venta pendiente = ventaPendiente();
            pendiente.eliminarItem(idItem(pendiente, 0));

            assertThat(enCreacion.getFechaUltimaModificacion()).isNull();
            assertThat(pendiente.getFechaUltimaModificacion()).isNull();
        }
    }

    // =====================================================================
    // matriz: cada operacion solo en sus estados
    // =====================================================================
    record Operacion(String nombre, String regla, Set<EstadoVenta> permitidos, Consumer<Venta> accion) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    private static Operacion op(String nombre, String regla, Consumer<Venta> accion, EstadoVenta... permitidos) {
        return new Operacion(nombre, regla, EnumSet.copyOf(List.of(permitidos)), accion);
    }

    static Stream<Arguments> matriz() {
        List<Operacion> operaciones = List.of(
                op("agregarItem", "VENT-05",
                        v -> v.agregarItem(UUID.randomUUID(), false, "Nuevo", d("5.00"), n("1"), UnidadMedida.PIEZA, false),
                        EN_CREACION, PENDIENTE),
                op("eliminarItem", "VENT-05", v -> v.eliminarItem(idItem(v, 0)), EN_CREACION, PENDIENTE),
                op("modificarCantidadItem", "VENT-05", v -> v.modificarCantidadItem(idItem(v, 0), n("2")), EN_CREACION, PENDIENTE),
                op("modificarEsMayoreo", "VENT-05", v -> v.modificarEsMayoreo(idItem(v, 0), true, d("25.00")), EN_CREACION, PENDIENTE),
                op("agregarTitulo", "VENT-26", v -> v.agregarTitulo("Mesa 3"), EN_CREACION, PENDIENTE),
                op("marcarPendiente", "VENT-11", Venta::marcarPendiente, EN_CREACION),
                op("marcarPrestado", "VENT-12", v -> v.marcarPrestado(USUARIO, SESION, FOLIO), EN_CREACION, PENDIENTE),
                op("registrarVenta", "VENT-15", v -> cobrarEfectivo(v, "100.00"), EN_CREACION, PENDIENTE),
                op("registrarDevolucion", "VENT-24",
                        v -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, "r", n("1")), PAGADO, PRESTADO),
                op("cancelarVenta", "VENT-10", v -> v.cancelarVenta(USUARIO, SESION, "r"), PAGADO, PRESTADO),
                op("liquidarPrestamo", "VENT-29", v -> v.liquidarPrestamo(d("100.00")), PRESTADO));
        return operaciones.stream().flatMap(o -> ESTADOS.stream().map(e -> arguments(o, e)));
    }

    @ParameterizedTest(name = "{0} en {1}")
    @MethodSource("matriz")
    void cada_operacion_solo_se_permite_en_sus_estados(Operacion operacion, EstadoVenta estado) {
        Venta v = ventaEn(estado);

        if (operacion.permitidos().contains(estado)) {
            assertThatCode(() -> operacion.accion().accept(v)).doesNotThrowAnyException();
        } else {
            assertViolaRegla(operacion.regla(), () -> operacion.accion().accept(v));
        }
    }

    // =====================================================================
    // flujos completos
    // =====================================================================
    @Nested
    @DisplayName("flujos completos")
    class Flujos {

        @Test
        void venta_en_efectivo_devolucion_parcial_y_cancelacion_reembolsan_exactamente_lo_cobrado() {
            Venta v = ventaEnCreacion(); // A 30.00 + B 70.00
            v.registrarVenta(FOLIO, MetodoPago.EFECTIVO, d("120.00"), Dinero.CERO, null, USUARIO, SESION);
            Devolucion primera = v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));

            List<Devolucion> resto = v.cancelarVenta(USUARIO, SESION, "Cliente devolvió el resto");

            assertThat(primera.getMontoTotalRegresado().sumar(suma(resto))).isEqualTo(d("100.00"));
            assertThat(v.getEstado()).isEqualTo(CANCELADO);
            assertThat(v.getItemsDevueltos()).hasSize(2);
        }

        @Test
        void prestamo_con_devolucion_y_liquidacion() {
            Venta v = ventaEnCreacion();
            v.agregarTitulo("Don Pepe");
            v.marcarPendiente();
            v.marcarPrestado(USUARIO, SESION, FOLIO);
            v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("1"));

            v.liquidarPrestamo(d("70.00"));

            assertThat(v.getEstado()).isEqualTo(PAGADO);
            assertThat(v.getTotalNeto()).isEqualTo(d("70.00"));
            assertThat(v.getMontoCambio()).isEqualTo(Dinero.CERO);
        }
    }

    // =====================================================================
    // recomendadas: no estan en el documento de reglas, pero conviene decidirlas
    // =====================================================================
    @Nested
    @DisplayName("recomendadas (fuera del documento)")
    class Recomendadas {

        @Test
        void no_se_puede_devolver_una_cantidad_con_decimales_de_una_pieza() {
            // POSIBLE FALLO: VENT-02 solo se aplica hoy al agregar y modificar, no al devolver
            Venta v = ventaPagadaConCincoUnidades();

            assertViolaRegla("VENT-02", () -> v.registrarDevolucion(idItem(v, 0), USUARIO, SESION, null, n("0.5")));

            assertThat(v.getItemsDevueltos()).isEmpty();
        }
    }

    // =====================================================================
    // encapsulacion del agregado
    // =====================================================================
    @Nested
    @DisplayName("encapsulación")
    class Encapsulacion {

        @Test
        void las_listas_devueltas_no_se_pueden_modificar() {
            Venta v = ventaPagada();

            assertAll(
                    () -> assertThatThrownBy(() -> v.getItemsVenta().clear()).isInstanceOf(UnsupportedOperationException.class),
                    () -> assertThatThrownBy(() -> v.getItemsDevueltos().clear()).isInstanceOf(UnsupportedOperationException.class));
        }

    }

    // =====================================================================
    // equals y hashCode
    // =====================================================================
    @Nested
    @DisplayName("equals y hashCode")
    class Identidad {

        @Test
        void mismo_id_es_la_misma_venta_aunque_el_estado_difiera() {
            Venta a = ventaEnCreacion();
            Venta b = ventaPagada();
            asignarId(b, a.getId());

            assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        }

        @Test
        void distinto_id_no_es_la_misma_venta() {
            assertThat(ventaEnCreacion()).isNotEqualTo(ventaEnCreacion());
        }

        @Test
        void el_hashCode_no_cambia_al_cobrar_y_sigue_en_un_HashSet() {
            Venta v = ventaEnCreacion();
            int antes = v.hashCode();
            Set<Venta> conjunto = new HashSet<>(Set.of(v));

            cobrarEfectivo(v, "100.00");
            v.cancelarVenta(USUARIO, SESION, "x");

            assertThat(v.hashCode()).isEqualTo(antes);
            assertThat(conjunto).contains(v);
        }

        @Test
        void no_es_igual_a_null_ni_a_otro_tipo() {
            assertThat(ventaEnCreacion()).isNotEqualTo(null).isNotEqualTo("texto");
        }

        /** Mientras Venta no tenga un reconstruir(...) para persistencia, se usa reflexión. */
        private void asignarId(Venta venta, UUID id) {
            try {
                Field campo = Venta.class.getDeclaredField("id");
                campo.setAccessible(true);
                campo.set(venta, id);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
