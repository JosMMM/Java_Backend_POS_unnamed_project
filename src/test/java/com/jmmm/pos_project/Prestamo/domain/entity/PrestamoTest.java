package com.jmmm.pos_project.Prestamo.domain.entity;


import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertActualizaFecha;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertEntre;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.jmmm.pos_project.Prestamo.domain.entity.Abono;
import com.jmmm.pos_project.Prestamo.domain.entity.Prestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoPrestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.MetodoPagoAbono;
import com.jmmm.pos_project.Prestamo.domain.enumeration.VigenciaAbono;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/**
 * Prueba directa de las entidades internas. Prestamo y Abono hoy son publicos; cuando se muevan al paquete del
 * agregado y sus metodos pasen a package-private, estas pruebas deben vivir en ESE MISMO paquete (mismo nombre y
 * mayusculas), o se prueban solo a traves de Cliente (ClienteTest ya cubre esos flujos).
 */
@DisplayName("Capa de dominio: Prestamos, Prestamo y Abono (entidades)")
public class PrestamoTest {

    private static final UUID USUARIO = UUID.randomUUID();
    private static final UUID SESION = UUID.randomUUID();
    private Prestamo prestamo;

    private static Dinero d(String v) { return new Dinero(new BigDecimal(v)); }
    private static Abono efectivo(String m) { return Abono.crear(USUARIO, SESION, d(m), MetodoPagoAbono.EFECTIVO, null); }
    private static Abono transferencia(String m, String codigo) { return Abono.crear(USUARIO, SESION, d(m), MetodoPagoAbono.TRANSFERENCIA, codigo); }

    @BeforeEach
    void setUp() { prestamo = Prestamo.crear(UUID.randomUUID(), d("100")); }

    @Nested
    @DisplayName("crear")
    class Crear {
        @Test
        void valores_iniciales() {
            LocalDateTime antes = LocalDateTime.now();
            UUID venta = UUID.randomUUID();
            Prestamo p = Prestamo.crear(venta, d("250"));
            assertAll(
                () -> assertNotNull(p.getId()), () -> assertEquals(venta, p.getIdVenta()), () -> assertEquals(d("250"), p.getMontoDeuda()),
                () -> assertEquals(EstadoPrestamo.ACTIVO, p.getEstadoPrestamo()), () -> assertEquals(Dinero.CERO, p.getMontoCambio()),
                () -> assertTrue(p.getAbonos().isEmpty()), () -> assertNull(p.getRazonCancelado()), () -> assertNull(p.getFechaLiquidado()),
                () -> assertEntre(antes, LocalDateTime.now(), p.getFechaCreado()),
                () -> assertEquals(d("250"), p.obtenerMontoDeudaPendiente()));
        }

        @Test
        void parametros_nulos() {
            assertAll(() -> assertRechaza(() -> Prestamo.crear(null, d("1"))), () -> assertRechaza(() -> Prestamo.crear(UUID.randomUUID(), null)));
        }
    }

    @Nested
    @DisplayName("agregarAbono: liquidacion y cambio")
    class AgregarAbono {
        @Test
        void abono_parcial_no_liquida() {
            assertAll(
                () -> assertEquals(Dinero.CERO, prestamo.agregarAbono(efectivo("40"))),
                () -> assertEquals(EstadoPrestamo.ACTIVO, prestamo.getEstadoPrestamo()),
                () -> assertEquals(d("60"), prestamo.obtenerMontoDeudaPendiente()));
        }

        @Test
        void abono_exacto_liquida_y_fija_fecha() {
            LocalDateTime antes = LocalDateTime.now();
            assertEquals(Dinero.CERO, prestamo.agregarAbono(efectivo("100")));
            assertAll(() -> assertEquals(EstadoPrestamo.LIQUIDADO, prestamo.getEstadoPrestamo()),
                      () -> assertEntre(antes, LocalDateTime.now(), prestamo.getFechaLiquidado()));
        }

        @Test
        void excedente_es_cambio() {
            prestamo.agregarAbono(efectivo("70"));
            assertEquals(d("20"), prestamo.agregarAbono(efectivo("50")));
            assertEquals(d("20"), prestamo.getMontoCambio());
        }

        @Test
        void abono_nulo() { assertRechaza(() -> prestamo.agregarAbono(null)); }

        @Test
        void los_abonos_cancelados_no_cuentan() {
            Abono a = efectivo("60");
            prestamo.agregarAbono(a);
            prestamo.agregarAbono(efectivo("10"));
            a.cancelarAbono(null);
            assertAll(() -> assertEquals(d("10"), prestamo.obtenerTotalAbonado()), () -> assertEquals(d("90"), prestamo.obtenerMontoDeudaPendiente()));
        }
    }

    @Nested
    @DisplayName("actualizarMontoDeuda")
    class ActualizarMonto {
        @Test
        void baja_sin_liquidar() {
            prestamo.agregarAbono(efectivo("30"));
            assertEquals(Dinero.CERO, prestamo.actualizarMontoDeuda(d("60")));
            assertAll(() -> assertEquals(EstadoPrestamo.ACTIVO, prestamo.getEstadoPrestamo()), () -> assertEquals(d("30"), prestamo.obtenerMontoDeudaPendiente()));
        }

        @Test
        void liquida_con_cambio_cuando_lo_abonado_ya_lo_cubre() {
            prestamo.agregarAbono(efectivo("80"));
            assertEquals(d("30"), prestamo.actualizarMontoDeuda(d("50")));
            assertAll(() -> assertEquals(EstadoPrestamo.LIQUIDADO, prestamo.getEstadoPrestamo()), () -> assertNotNull(prestamo.getFechaLiquidado()));
        }

        @Test
        void validaciones() {
            assertAll(
                () -> assertRechaza(() -> prestamo.actualizarMontoDeuda(null)),
                () -> assertViolaRegla("PRES-07", () -> prestamo.actualizarMontoDeuda(Dinero.CERO)),
                () -> assertViolaRegla("PRES-09", () -> prestamo.actualizarMontoDeuda(d("100"))),
                () -> assertViolaRegla("PRES-09", () -> prestamo.actualizarMontoDeuda(d("120"))));
            assertEquals(d("100"), prestamo.getMontoDeuda());
        }

        @Test
        void solo_prestamo_activo_PRES19() {
            prestamo.agregarAbono(efectivo("100"));
            assertViolaRegla("PRES-19", () -> prestamo.actualizarMontoDeuda(d("50")));
        }
    }

    @Nested
    @DisplayName("registrarCancelacion y consultas")
    class CancelacionYConsultas {
        @Test
        void cancelacion_reembolsa_abonos_activos_menos_el_cambio() {
            prestamo.agregarAbono(efectivo("120")); // cambio 20
            assertEquals(d("100"), prestamo.registrarCancelacion("  devolucion total "));
            assertAll(() -> assertEquals(EstadoPrestamo.CANCELADO, prestamo.getEstadoPrestamo()),
                      () -> assertEquals("devolucion total", prestamo.getRazonCancelado()),
                      () -> assertEquals(VigenciaAbono.CANCELADO, prestamo.getAbonos().get(0).getVigenciaAbono()),
                      () -> assertEquals(Dinero.CERO, prestamo.obtenerTotalAbonado()));
        }

        @Test
        void cancelacion_sin_abonos_y_razon_en_blanco() {
            assertEquals(Dinero.CERO, prestamo.registrarCancelacion("  "));
            assertNull(prestamo.getRazonCancelado());
        }

        @Test
        void razon_201_viola_PRES14_y_no_cambia_el_estado() {
            assertViolaRegla("PRES-14", () -> prestamo.registrarCancelacion("r".repeat(201)));
            assertEquals(EstadoPrestamo.ACTIVO, prestamo.getEstadoPrestamo());
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(prestamo, prestamo::getFechaUltimaModificacion, () -> prestamo.registrarCancelacion(null));
        }

        @Test
        void efectivo_neto_solo_cuenta_efectivo_activo_y_resta_cambio() {
            prestamo.agregarAbono(transferencia("60", "REF"));
            prestamo.agregarAbono(efectivo("50")); // total 110, cambio 10
            assertEquals(d("40"), prestamo.obtenerEfectivoNeto());
        }

        @Test
        void efectivo_neto_de_un_prestamo_cancelado_es_cero() {
            prestamo.agregarAbono(efectivo("120"));
            prestamo.registrarCancelacion(null);
            assertEquals(Dinero.CERO, prestamo.obtenerEfectivoNeto());
        }

        @Test
        void pendiente_de_liquidado_o_cancelado_es_cero() {
            Prestamo liq = Prestamo.crear(UUID.randomUUID(), d("10"));
            liq.agregarAbono(efectivo("10"));
            assertEquals(Dinero.CERO, liq.obtenerMontoDeudaPendiente());
        }

        @Test
        void recuperar_abono() {
            Abono a = efectivo("10");
            prestamo.agregarAbono(a);
            assertAll(() -> assertSame(a, prestamo.recuperarAbono(a.getId())),
                      () -> assertViolaRegla("PRES-15", () -> prestamo.recuperarAbono(UUID.randomUUID())));
        }
    }

    @Nested
    @DisplayName("Abono")
    class AbonoTests {
        @Test
        void crear_valores_iniciales() {
            LocalDateTime antes = LocalDateTime.now();
            Abono a = transferencia("50", "REF-1");
            assertAll(
                () -> assertNotNull(a.getId()), () -> assertEquals(USUARIO, a.getIdUsuarioRecibido()), () -> assertEquals(SESION, a.getIdSesionRecibido()),
                () -> assertEquals(d("50"), a.getMontoPagado()), () -> assertEquals(MetodoPagoAbono.TRANSFERENCIA, a.getMetodoPago()),
                () -> assertEquals("REF-1", a.getCodigoTransferencia()), () -> assertEquals(VigenciaAbono.ACTIVO, a.getVigenciaAbono()),
                () -> assertNull(a.getRazonCancelado()), () -> assertEntre(antes, LocalDateTime.now(), a.getFechaPago()));
        }

        @Test
        void crear_con_obligatorios_nulos() {
            assertAll(
                () -> assertRechaza(() -> Abono.crear(null, SESION, d("1"), MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> Abono.crear(USUARIO, null, d("1"), MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> Abono.crear(USUARIO, SESION, null, MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> Abono.crear(USUARIO, SESION, d("1"), null, null)));
        }

        @Test
        void actualizar_codigo_de_transferencia() {
            Abono a = transferencia("50", "OLD");
            a.actualizarCodigoTransferencia("  NEW  ");
            assertEquals("NEW", a.getCodigoTransferencia());
        }

        @ParameterizedTest(name = "codigo [{0}] se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " " })
        void codigo_nulo_o_en_blanco(String codigo) {
            Abono a = transferencia("50", "OLD");
            assertRechaza(() -> a.actualizarCodigoTransferencia(codigo));
            assertEquals("OLD", a.getCodigoTransferencia());
        }

        @Test
        void codigo_de_35_viola_PRES11_y_en_efectivo_viola_PRES20() {
            Abono t = transferencia("50", "OLD");
            Abono e = efectivo("50");
            assertAll(() -> assertViolaRegla("PRES-11", () -> t.actualizarCodigoTransferencia("A".repeat(35))),
                      () -> assertViolaRegla("PRES-20", () -> e.actualizarCodigoTransferencia("X")));
        }

        @Test
        void cancelar_devuelve_el_monto_y_guarda_razon() {
            Abono a = efectivo("50");
            assertEquals(d("50"), a.cancelarAbono("error"));
            assertAll(() -> assertEquals(VigenciaAbono.CANCELADO, a.getVigenciaAbono()), () -> assertEquals("error", a.getRazonCancelado()));
        }

        @Test
        void no_se_cancela_dos_veces_ni_se_edita_cancelado() {
            Abono a = transferencia("50", "REF");
            a.cancelarAbono(null);
            assertAll(() -> assertRechaza(() -> a.cancelarAbono(null)),
                      () -> assertRechaza(() -> a.actualizarCodigoTransferencia("X")));
        }
    }
}

