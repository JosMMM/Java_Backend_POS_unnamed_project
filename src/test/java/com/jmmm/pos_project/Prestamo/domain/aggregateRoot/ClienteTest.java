package com.jmmm.pos_project.Prestamo.domain.aggregateRoot;


import static com.jmmm.pos_project.testSupport.EntidadTestSupport.asignarId;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertActualizaFecha;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertEntre;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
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
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoCliente;
import com.jmmm.pos_project.Prestamo.domain.enumeration.EstadoPrestamo;
import com.jmmm.pos_project.Prestamo.domain.enumeration.MetodoPagoAbono;
import com.jmmm.pos_project.Prestamo.domain.enumeration.VigenciaAbono;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/** "POSIBLE FALLO": comportamiento correcto que el código actual no cumple. */
@DisplayName("Capa de dominio: Prestamos, Cliente (AR) con Prestamo y Abono")
public class ClienteTest {

    private static final UUID USUARIO = UUID.randomUUID();
    private static final UUID SESION = UUID.randomUUID();
    private Cliente cliente;

    private static Dinero d(String v) { return new Dinero(new BigDecimal(v)); }

    @BeforeEach
    void setUp() {
        cliente = Cliente.crear(USUARIO, SESION, "C-001", "Don Pepe", null, null, null, false, null);
    }

    /** Registra un prestamo y devuelve el id de venta que lo identifica. */
    private UUID prestamo(String monto) {
        UUID idVenta = UUID.randomUUID();
        cliente.registrarPrestamo(idVenta, d(monto));
        return idVenta;
    }
    private Dinero efectivo(UUID v, String monto) {
        return cliente.registrarAbono(USUARIO, SESION, v, d(monto), MetodoPagoAbono.EFECTIVO, null);
    }
    private Dinero transferencia(UUID v, String monto, String codigo) {
        return cliente.registrarAbono(USUARIO, SESION, v, d(monto), MetodoPagoAbono.TRANSFERENCIA, codigo);
    }
    private Prestamo prestamoDe(UUID v) {
        return cliente.getPrestamos().stream().filter(p -> p.getIdVenta().equals(v)).findFirst().orElseThrow();
    }
    private UUID idAbono(UUID v, int i) { return prestamoDe(v).getAbonos().get(i).getId(); }

    @Nested
    @DisplayName("crear")
    class Crear {
        @Test
        void valores_por_defecto() {
            LocalDateTime antes = LocalDateTime.now();
            Cliente c = Cliente.crear(USUARIO, SESION, "C-002", "Doña Lupe", null, null, null, false, null);
            LocalDateTime despues = LocalDateTime.now();
            assertAll(
                () -> assertNotNull(c.getId()),
                () -> assertEquals(EstadoCliente.ACTIVO, c.getEstado()),
                () -> assertEquals("Doña Lupe", c.getNombre()),
                () -> assertEquals("C-002", c.getNumeroCliente()),
                () -> assertEquals(USUARIO, c.getIdUsuarioCreado()),
                () -> assertEquals(SESION, c.getIdSesionCreado()),
                () -> assertNull(c.getDescripcion()), () -> assertNull(c.getTelefono()), () -> assertNull(c.getCorreoElectronico()),
                () -> assertFalse(c.isCreditoLimitado()), () -> assertNull(c.getLimiteCredito()),
                () -> assertTrue(c.getPrestamos().isEmpty()),
                () -> assertEntre(antes, despues, c.getFechaCreado()),
                () -> assertEntre(antes, despues, c.getFechaUltimaModificacion()));
        }

        @Test
        void normaliza_espacios_y_en_blanco_queda_null() {
            Cliente c = Cliente.crear(USUARIO, SESION, "C-002", "  Don Pepe  ", "  tienda  ", " 5512345678 ", " a@b.com ", false, null);
            Cliente v = Cliente.crear(USUARIO, SESION, "C-003", "Don Beto", "  ", " ", "  ", false, null);
            assertAll(
                () -> assertEquals("Don Pepe", c.getNombre()), () -> assertEquals("tienda", c.getDescripcion()),
                () -> assertEquals("5512345678", c.getTelefono()), () -> assertEquals("a@b.com", c.getCorreoElectronico()),
                () -> assertNull(v.getDescripcion()), () -> assertNull(v.getTelefono()), () -> assertNull(v.getCorreoElectronico()));
        }

        @Test
        void parametros_obligatorios_nulos() {
            assertAll(
                () -> assertRechaza(() -> Cliente.crear(null, SESION, "C", "Don Pepe", null, null, null, false, null)),
                () -> assertRechaza(() -> Cliente.crear(USUARIO, null, "C", "Don Pepe", null, null, null, false, null)),
                () -> assertRechaza(() -> Cliente.crear(USUARIO, SESION, null, "Don Pepe", null, null, null, false, null)),
                () -> assertRechaza(() -> Cliente.crear(USUARIO, SESION, " ", "Don Pepe", null, null, null, false, null)),
                () -> assertRechaza(() -> Cliente.crear(USUARIO, SESION, "C", null, null, null, null, false, null)),
                () -> assertRechaza(() -> Cliente.crear(USUARIO, SESION, "C", "  ", null, null, null, false, null)));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 100 })
        void nombre_en_limites(int n) {
            assertEquals(n, Cliente.crear(USUARIO, SESION, "C", "a".repeat(n), null, null, null, false, null).getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola PRES-01")
        @ValueSource(ints = { 2, 101 })
        void nombre_fuera_de_limites(int n) {
            assertViolaRegla("PRES-01", () -> Cliente.crear(USUARIO, SESION, "C", "a".repeat(n), null, null, null, false, null));
        }

        @Test
        void nombre_corto_tras_quitar_espacios() {
            assertViolaRegla("PRES-01", () -> Cliente.crear(USUARIO, SESION, "C", "  ab  ", null, null, null, false, null));
        }

        @Test
        void descripcion_200_valida_y_201_viola_PRES02() {
            assertEquals(200, Cliente.crear(USUARIO, SESION, "C", "Don Pepe", "a".repeat(200), null, null, false, null).getDescripcion().length());
            assertViolaRegla("PRES-02", () -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", "a".repeat(201), null, null, false, null));
        }

        @ParameterizedTest(name = "telefono de {0} digitos es valido")
        @ValueSource(ints = { 10, 15 })
        void telefono_en_limites(int n) {
            assertEquals(n, Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, "1".repeat(n), null, false, null).getTelefono().length());
        }

        @ParameterizedTest(name = "telefono [{0}] viola PRES-03")
        @ValueSource(strings = { "123456789", "1234567890123456", "55-1234-5678", "55123abc78", "+525512345678" })
        void telefono_invalido(String tel) {
            assertViolaRegla("PRES-03", () -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, tel, null, false, null));
        }

        @ParameterizedTest(name = "correo [{0}] viola PRES-04")
        @ValueSource(strings = { "sin-arroba", "a@b", "a@.com", "@dominio.com", "a b@dominio.com" })
        void correo_invalido(String correo) {
            assertViolaRegla("PRES-04", () -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, correo, false, null));
        }

        @Test
        void correo_de_mas_de_200_caracteres_viola_PRES04() {
            String largo = "a".repeat(200) + "@x.com";
            assertViolaRegla("PRES-04", () -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, largo, false, null));
        }

        @Test
        void credito_limitado() {
            Cliente c = Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, null, true, d("1000"));
            assertAll(() -> assertTrue(c.isCreditoLimitado()), () -> assertEquals(d("1000"), c.getLimiteCredito()));
        }

        @Test
        void credito_limitado_sin_limite_se_rechaza() {
            assertRechaza(() -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, null, true, null));
        }

        @ParameterizedTest(name = "limite {0} viola PRES-05")
        @ValueSource(strings = { "0", "-1" })
        void limite_no_positivo(String v) {
            assertViolaRegla("PRES-05", () -> Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, null, true, d(v)));
        }

        @Test
        void sin_credito_limitado_el_limite_se_ignora() {
            assertNull(Cliente.crear(USUARIO, SESION, "C", "Don Pepe", null, null, null, false, d("500")).getLimiteCredito());
        }
    }

    @Nested
    @DisplayName("actualizar datos del cliente")
    class ActualizarDatos {
        @Test
        void nombre_ok_y_actualiza_fecha() {
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarNombre("  Don Beto  "));
            assertEquals("Don Beto", cliente.getNombre());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola PRES-01")
        @ValueSource(ints = { 0, 2, 101 })
        void nombre_fuera_de_limites(int n) {
            assertViolaRegla("PRES-01", () -> cliente.actualizarNombre("a".repeat(n)));
            assertEquals("Don Pepe", cliente.getNombre());
        }

        @Test
        void nombre_nulo_o_en_blanco() {
            assertAll(() -> assertViolaRegla("PRES-01", () -> cliente.actualizarNombre(null)),
                      () -> assertViolaRegla("PRES-01", () -> cliente.actualizarNombre("   ")));
        }

        @Test
        void descripcion() {
            cliente.actualizarDescripcion("  tienda de la esquina ");
            assertEquals("tienda de la esquina", cliente.getDescripcion());
            cliente.actualizarDescripcion(null);
            assertNull(cliente.getDescripcion());
            cliente.actualizarDescripcion("  ");
            assertNull(cliente.getDescripcion());
            assertViolaRegla("PRES-02", () -> cliente.actualizarDescripcion("a".repeat(201)));
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarDescripcion("x"));
        }

        @Test
        void telefono() {
            cliente.actualizarTelefono(" 5512345678 ");
            assertEquals("5512345678", cliente.getTelefono());
            cliente.actualizarTelefono(null);
            assertNull(cliente.getTelefono());
            assertViolaRegla("PRES-03", () -> cliente.actualizarTelefono("123"));
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarTelefono("5512345678"));
        }

        @Test
        void correo() {
            cliente.actualizarCorreoElectronico(" pepe@tienda.com ");
            assertEquals("pepe@tienda.com", cliente.getCorreoElectronico());
            cliente.actualizarCorreoElectronico(null);
            assertNull(cliente.getCorreoElectronico());
            assertViolaRegla("PRES-04", () -> cliente.actualizarCorreoElectronico("malo"));
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarCorreoElectronico("a@b.com"));
        }

        @Test
        void un_cliente_inactivo_no_se_modifica_PRES21() {
            cliente.desactivarCliente();
            assertAll(
                () -> assertViolaRegla("PRES-21", () -> cliente.actualizarNombre("Otro nombre")),
                () -> assertViolaRegla("PRES-21", () -> cliente.actualizarDescripcion("x")),
                () -> assertViolaRegla("PRES-21", () -> cliente.actualizarTelefono("5512345678")),
                () -> assertViolaRegla("PRES-21", () -> cliente.actualizarCorreoElectronico("a@b.com")),
                () -> assertViolaRegla("PRES-21", () -> cliente.actualizarLimiteCredito(true, d("100"))));
        }
    }

    @Nested
    @DisplayName("actualizarLimiteCredito")
    class Limite {
        @Test
        void fija_y_quita_el_limite() {
            cliente.actualizarLimiteCredito(true, d("1000"));
            assertAll(() -> assertTrue(cliente.isCreditoLimitado()), () -> assertEquals(d("1000"), cliente.getLimiteCredito()));
            cliente.actualizarLimiteCredito(false, null);
            assertAll(() -> assertFalse(cliente.isCreditoLimitado()), () -> assertNull(cliente.getLimiteCredito()));
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarLimiteCredito(true, d("100")));
        }

        @Test
        void combinaciones_incoherentes() {
            assertAll(() -> assertRechaza(() -> cliente.actualizarLimiteCredito(true, null)),
                      () -> assertRechaza(() -> cliente.actualizarLimiteCredito(false, d("100"))));
        }

        @ParameterizedTest(name = "limite {0} viola PRES-05")
        @ValueSource(strings = { "0", "-5" })
        void limite_no_positivo(String v) {
            assertViolaRegla("PRES-05", () -> cliente.actualizarLimiteCredito(true, d(v)));
        }

        @Test
        void no_puede_ser_menor_a_la_deuda_activa_PRES06() {
            UUID v = prestamo("500");
            efectivo(v, "100"); // pendiente 400
            assertViolaRegla("PRES-06", () -> cliente.actualizarLimiteCredito(true, d("399")));
            cliente.actualizarLimiteCredito(true, d("400"));
            assertEquals(d("400"), cliente.getLimiteCredito());
        }
    }

    @Nested
    @DisplayName("registrarPrestamo")
    class RegistrarPrestamo {
        @Test
        void registra_un_prestamo_activo() {
            UUID v = UUID.randomUUID();
            Prestamo p = cliente.registrarPrestamo(v, d("300"));
            assertAll(
                () -> assertEquals(EstadoPrestamo.ACTIVO, p.getEstadoPrestamo()), () -> assertEquals(v, p.getIdVenta()),
                () -> assertEquals(d("300"), p.getMontoDeuda()), () -> assertEquals(1, cliente.getPrestamos().size()),
                () -> assertEquals(d("300"), cliente.obtenerTotalDeuda()));
        }

        @Test
        void actualiza_fecha() {
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.registrarPrestamo(UUID.randomUUID(), d("10")));
        }

        @Test
        void parametros_nulos() {
            assertAll(() -> assertRechaza(() -> cliente.registrarPrestamo(null, d("10"))),
                      () -> assertRechaza(() -> cliente.registrarPrestamo(UUID.randomUUID(), null)));
        }

        @ParameterizedTest(name = "monto {0} viola PRES-07")
        @ValueSource(strings = { "0", "-1" })
        void monto_no_positivo(String m) {
            assertViolaRegla("PRES-07", () -> cliente.registrarPrestamo(UUID.randomUUID(), d(m)));
        }

        @Test
        void misma_venta_dos_veces_PRES30() {
            UUID v = prestamo("100");
            assertViolaRegla("PRES-30", () -> cliente.registrarPrestamo(v, d("100")));
            assertEquals(1, cliente.getPrestamos().size());
        }

        @Test
        void limite_de_credito_PRES22() {
            cliente.actualizarLimiteCredito(true, d("1000"));
            prestamo("600");
            assertViolaRegla("PRES-22", () -> cliente.registrarPrestamo(UUID.randomUUID(), d("401")));
            cliente.registrarPrestamo(UUID.randomUUID(), d("400"));
            assertEquals(d("1000"), cliente.obtenerTotalDeuda());
        }

        @Test
        void la_deuda_liquidada_no_cuenta_para_el_limite() {
            cliente.actualizarLimiteCredito(true, d("1000"));
            UUID v = prestamo("600");
            efectivo(v, "600");
            cliente.registrarPrestamo(UUID.randomUUID(), d("900"));
            assertEquals(2, cliente.getPrestamos().size());
        }

        @Test
        void cliente_inactivo_PRES21() {
            cliente.desactivarCliente();
            assertViolaRegla("PRES-21", () -> cliente.registrarPrestamo(UUID.randomUUID(), d("10")));
        }
    }

    @Nested
    @DisplayName("registrarAbono")
    class RegistrarAbono {
        @Test
        void abono_parcial_en_efectivo() {
            UUID v = prestamo("100");
            Dinero cambio = efectivo(v, "30");
            Abono a = prestamoDe(v).getAbonos().get(0);
            assertAll(
                () -> assertEquals(Dinero.CERO, cambio), () -> assertEquals(EstadoPrestamo.ACTIVO, prestamoDe(v).getEstadoPrestamo()),
                () -> assertEquals(d("70"), cliente.obtenerMontoPendienteDePrestamo(v)),
                () -> assertEquals(USUARIO, a.getIdUsuarioRecibido()), () -> assertEquals(SESION, a.getIdSesionRecibido()),
                () -> assertEquals(MetodoPagoAbono.EFECTIVO, a.getMetodoPago()), () -> assertNull(a.getCodigoTransferencia()),
                () -> assertEquals(VigenciaAbono.ACTIVO, a.getVigenciaAbono()));
        }

        @Test
        void abonos_que_cubren_la_deuda_liquidan() {
            UUID v = prestamo("100");
            efectivo(v, "40");
            LocalDateTime antes = LocalDateTime.now();
            Dinero cambio = efectivo(v, "60");
            assertAll(
                () -> assertEquals(Dinero.CERO, cambio), () -> assertEquals(EstadoPrestamo.LIQUIDADO, prestamoDe(v).getEstadoPrestamo()),
                () -> assertEntre(antes, LocalDateTime.now(), prestamoDe(v).getFechaLiquidado()),
                () -> assertEquals(Dinero.CERO, cliente.obtenerMontoPendienteDePrestamo(v)));
        }

        @Test
        void excedente_en_el_ultimo_abono_es_cambio() {
            UUID v = prestamo("100");
            efectivo(v, "40");
            Dinero cambio = efectivo(v, "80"); // abonado 120
            assertAll(() -> assertEquals(d("20"), cambio), () -> assertEquals(d("20"), prestamoDe(v).getMontoCambio()),
                      () -> assertEquals(d("100"), cliente.obtenerEfectivoNetoDePrestamo(v)));
        }

        @Test
        void transferencia_con_codigo_sin_espacios() {
            UUID v = prestamo("100");
            transferencia(v, "50", "  REF-1  ");
            assertEquals("REF-1", prestamoDe(v).getAbonos().get(0).getCodigoTransferencia());
        }

        @ParameterizedTest(name = "codigo [{0}] en transferencia se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " " })
        void transferencia_sin_codigo(String codigo) {
            UUID v = prestamo("100");
            assertRechaza(() -> transferencia(v, "50", codigo));
        }

        @Test
        void efectivo_con_codigo_se_rechaza() {
            UUID v = prestamo("100");
            assertRechaza(() -> cliente.registrarAbono(USUARIO, SESION, v, d("50"), MetodoPagoAbono.EFECTIVO, "REF"));
        }

        @Test
        void codigo_34_valido_y_35_viola_PRES11() {
            UUID v = prestamo("100");
            transferencia(v, "10", "A".repeat(34));
            assertViolaRegla("PRES-11", () -> transferencia(v, "10", "A".repeat(35)));
            assertEquals(1, prestamoDe(v).getAbonos().size());
        }

        @Test
        void transferencia_no_puede_exceder_el_pendiente_PRES12() {
            UUID v = prestamo("100");
            efectivo(v, "40"); // pendiente 60
            assertViolaRegla("PRES-12", () -> transferencia(v, "60.01", "REF"));
            transferencia(v, "60", "REF");
            assertEquals(EstadoPrestamo.LIQUIDADO, prestamoDe(v).getEstadoPrestamo());
        }

        @ParameterizedTest(name = "monto {0} viola PRES-13")
        @ValueSource(strings = { "0", "-5" })
        void monto_no_positivo(String m) {
            UUID v = prestamo("100");
            assertViolaRegla("PRES-13", () -> efectivo(v, m));
        }

        @Test
        void prestamo_inexistente_PRES08() {
            assertViolaRegla("PRES-08", () -> efectivo(UUID.randomUUID(), "10"));
        }

        @Test
        void prestamo_liquidado_o_cancelado_PRES19() {
            UUID liquidado = prestamo("100");
            efectivo(liquidado, "100");
            UUID cancelado = prestamo("100");
            cliente.cancelarPrestamo(cancelado, null);
            assertAll(() -> assertViolaRegla("PRES-19", () -> efectivo(liquidado, "10")),
                      () -> assertViolaRegla("PRES-19", () -> efectivo(cancelado, "10")));
        }

        @Test
        void cliente_inactivo_PRES21() {
            UUID v = prestamo("100");
            efectivo(v, "100");
            cliente.desactivarCliente();
            assertViolaRegla("PRES-21", () -> efectivo(v, "10"));
        }

        @Test
        void parametros_nulos() {
            UUID v = prestamo("100");
            assertAll(
                () -> assertRechaza(() -> cliente.registrarAbono(null, SESION, v, d("1"), MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> cliente.registrarAbono(USUARIO, null, v, d("1"), MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> cliente.registrarAbono(USUARIO, SESION, null, d("1"), MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> cliente.registrarAbono(USUARIO, SESION, v, null, MetodoPagoAbono.EFECTIVO, null)),
                () -> assertRechaza(() -> cliente.registrarAbono(USUARIO, SESION, v, d("1"), null, null)));
        }

        @Test
        void actualiza_fecha() {
            UUID v = prestamo("100");
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> efectivo(v, "10"));
        }
    }

    @Nested
    @DisplayName("actualizarMontoDePrestamo")
    class ActualizarMonto {
        @Test
        void bajar_sin_abonos() {
            UUID v = prestamo("100");
            assertEquals(Dinero.CERO, cliente.actualizarMontoDePrestamo(v, d("60")));
            assertAll(() -> assertEquals(d("60"), prestamoDe(v).getMontoDeuda()), () -> assertEquals(EstadoPrestamo.ACTIVO, prestamoDe(v).getEstadoPrestamo()));
        }

        @Test
        void con_abonos_que_aun_no_cubren_el_nuevo_monto() {
            UUID v = prestamo("100");
            efectivo(v, "30");
            assertEquals(Dinero.CERO, cliente.actualizarMontoDePrestamo(v, d("50")));
            assertEquals(d("20"), cliente.obtenerMontoPendienteDePrestamo(v));
        }

        @Test
        void nuevo_monto_igual_a_lo_abonado_liquida_sin_cambio() {
            UUID v = prestamo("100");
            efectivo(v, "40");
            assertEquals(Dinero.CERO, cliente.actualizarMontoDePrestamo(v, d("40")));
            assertEquals(EstadoPrestamo.LIQUIDADO, prestamoDe(v).getEstadoPrestamo());
        }

        @Test
        void nuevo_monto_menor_a_lo_abonado_liquida_con_cambio_PRES18() {
            UUID v = prestamo("100");
            efectivo(v, "70");
            assertEquals(d("30"), cliente.actualizarMontoDePrestamo(v, d("40")));
            assertAll(() -> assertEquals(EstadoPrestamo.LIQUIDADO, prestamoDe(v).getEstadoPrestamo()),
                      () -> assertEquals(d("30"), prestamoDe(v).getMontoCambio()),
                      () -> assertNotNull(prestamoDe(v).getFechaLiquidado()));
        }

        @Test
        void solo_puede_disminuir_PRES09() {
            UUID v = prestamo("100");
            assertAll(() -> assertViolaRegla("PRES-09", () -> cliente.actualizarMontoDePrestamo(v, d("100"))),
                      () -> assertViolaRegla("PRES-09", () -> cliente.actualizarMontoDePrestamo(v, d("150"))));
        }

        @ParameterizedTest(name = "monto {0} viola PRES-07")
        @ValueSource(strings = { "0", "-1" })
        void monto_no_positivo(String m) {
            UUID v = prestamo("100");
            assertViolaRegla("PRES-07", () -> cliente.actualizarMontoDePrestamo(v, d(m)));
        }

        @Test
        void nulos_inexistente_y_estado() {
            UUID v = prestamo("100");
            UUID liq = prestamo("100");
            efectivo(liq, "100");
            assertAll(
                () -> assertRechaza(() -> cliente.actualizarMontoDePrestamo(null, d("10"))),
                () -> assertRechaza(() -> cliente.actualizarMontoDePrestamo(v, null)),
                () -> assertViolaRegla("PRES-08", () -> cliente.actualizarMontoDePrestamo(UUID.randomUUID(), d("10"))),
                () -> assertViolaRegla("PRES-19", () -> cliente.actualizarMontoDePrestamo(liq, d("50"))));
        }

        @Test
        void cliente_inactivo_PRES21() {
            UUID v = prestamo("100");
            efectivo(v, "100");
            cliente.desactivarCliente();
            assertViolaRegla("PRES-21", () -> cliente.actualizarMontoDePrestamo(v, d("50")));
        }
    }

    @Nested
    @DisplayName("actualizarCodigoTransferenciaDeAbono")
    class CodigoTransferencia {
        @Test
        void actualiza_sin_espacios_y_fecha() {
            UUID v = prestamo("100");
            transferencia(v, "10", "OLD");
            UUID a = idAbono(v, 0);
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.actualizarCodigoTransferenciaDeAbono(v, a, "  NEW-1 "));
            assertEquals("NEW-1", prestamoDe(v).getAbonos().get(0).getCodigoTransferencia());
        }

        @Test
        void validaciones() {
            UUID v = prestamo("100");
            efectivo(v, "10");
            transferencia(v, "10", "OLD");
            UUID ef = idAbono(v, 0), tr = idAbono(v, 1);
            assertAll(
                () -> assertViolaRegla("PRES-20", () -> cliente.actualizarCodigoTransferenciaDeAbono(v, ef, "X")),
                () -> assertViolaRegla("PRES-11", () -> cliente.actualizarCodigoTransferenciaDeAbono(v, tr, "A".repeat(35))),
                () -> assertRechaza(() -> cliente.actualizarCodigoTransferenciaDeAbono(v, tr, " ")),
                () -> assertRechaza(() -> cliente.actualizarCodigoTransferenciaDeAbono(v, tr, null)),
                () -> assertViolaRegla("PRES-15", () -> cliente.actualizarCodigoTransferenciaDeAbono(v, UUID.randomUUID(), "X")),
                () -> assertViolaRegla("PRES-08", () -> cliente.actualizarCodigoTransferenciaDeAbono(UUID.randomUUID(), tr, "X")));
            assertEquals("OLD", prestamoDe(v).getAbonos().get(1).getCodigoTransferencia());
        }

        @Test
        void abono_cancelado_o_prestamo_liquidado() {
            UUID v = prestamo("100");
            transferencia(v, "10", "OLD");
            UUID a = idAbono(v, 0);
            cliente.cancelarAbono(v, a, null);
            assertRechaza(() -> cliente.actualizarCodigoTransferenciaDeAbono(v, a, "X"));
            UUID liq = prestamo("50");
            transferencia(liq, "50", "REF");
            UUID b = idAbono(liq, 0);
            assertViolaRegla("PRES-19", () -> cliente.actualizarCodigoTransferenciaDeAbono(liq, b, "X"));
        }
    }

    @Nested
    @DisplayName("cancelarAbono")
    class CancelarAbono {
        @Test
        void cancela_reembolsa_el_monto_y_reabre_la_deuda() {
            UUID v = prestamo("100");
            efectivo(v, "30");
            efectivo(v, "20");
            Dinero reembolso = cliente.cancelarAbono(v, idAbono(v, 0), "  error de captura ");
            Abono a = prestamoDe(v).getAbonos().get(0);
            assertAll(
                () -> assertEquals(d("30"), reembolso), () -> assertEquals(VigenciaAbono.CANCELADO, a.getVigenciaAbono()),
                () -> assertEquals("error de captura", a.getRazonCancelado()),
                () -> assertEquals(d("20"), cliente.obtenerTotalAbonadoDePrestamo(v)),
                () -> assertEquals(d("80"), cliente.obtenerMontoPendienteDePrestamo(v)),
                () -> assertEquals(EstadoPrestamo.ACTIVO, prestamoDe(v).getEstadoPrestamo()));
        }

        @Test
        @DisplayName("Un abono ya cancelado no se puede cancelar ni reembolsar de nuevo (regla sin ID: propuesta PRES-31)")
        void no_se_cancela_dos_veces() {
            UUID v = prestamo("100");
            efectivo(v, "30");
            UUID a = idAbono(v, 0);
            cliente.cancelarAbono(v, a, null);
            assertRechaza(() -> cliente.cancelarAbono(v, a, null));
        }

        @Test
        void razon_opcional_y_maximo_200() {
            UUID v = prestamo("100");
            efectivo(v, "10"); efectivo(v, "10"); efectivo(v, "10");
            cliente.cancelarAbono(v, idAbono(v, 0), null);
            cliente.cancelarAbono(v, idAbono(v, 1), "   ");
            assertAll(() -> assertNull(prestamoDe(v).getAbonos().get(0).getRazonCancelado()),
                      () -> assertNull(prestamoDe(v).getAbonos().get(1).getRazonCancelado()),
                      () -> assertViolaRegla("PRES-14", () -> cliente.cancelarAbono(v, idAbono(v, 2), "r".repeat(201))),
                      () -> assertEquals(VigenciaAbono.ACTIVO, prestamoDe(v).getAbonos().get(2).getVigenciaAbono()));
        }

        @Test
        void inexistentes_prestamo_liquidado_y_cliente_inactivo() {
            UUID v = prestamo("100");
            efectivo(v, "10");
            UUID liq = prestamo("50");
            efectivo(liq, "50");
            UUID a = idAbono(v, 0), b = idAbono(liq, 0);
            assertAll(
                () -> assertViolaRegla("PRES-15", () -> cliente.cancelarAbono(v, UUID.randomUUID(), null)),
                () -> assertViolaRegla("PRES-08", () -> cliente.cancelarAbono(UUID.randomUUID(), a, null)),
                () -> assertViolaRegla("PRES-19", () -> cliente.cancelarAbono(liq, b, null)),
                () -> assertRechaza(() -> cliente.cancelarAbono(null, a, null)),
                () -> assertRechaza(() -> cliente.cancelarAbono(v, null, null)));
            cliente.cancelarPrestamo(v, null);
            cliente.desactivarCliente();
            assertViolaRegla("PRES-21", () -> cliente.cancelarAbono(liq, b, null));
        }
    }

    @Nested
    @DisplayName("cancelarPrestamo")
    class CancelarPrestamo {
        @Test
        void sin_abonos() {
            UUID v = prestamo("100");
            assertEquals(Dinero.CERO, cliente.cancelarPrestamo(v, "  se cancelo la venta "));
            assertAll(() -> assertEquals(EstadoPrestamo.CANCELADO, prestamoDe(v).getEstadoPrestamo()),
                      () -> assertEquals("se cancelo la venta", prestamoDe(v).getRazonCancelado()),
                      () -> assertEquals(Dinero.CERO, cliente.obtenerTotalDeuda()));
        }

        @Test
        void con_abonos_cancela_todos_y_reembolsa_la_suma_PRES16() {
            UUID v = prestamo("100");
            efectivo(v, "30");
            transferencia(v, "20", "REF");
            assertEquals(d("50"), cliente.cancelarPrestamo(v, null));
            assertAll(() -> assertTrue(prestamoDe(v).getAbonos().stream().allMatch(a -> a.getVigenciaAbono() == VigenciaAbono.CANCELADO)),
                      () -> assertEquals(Dinero.CERO, cliente.obtenerTotalAbonadoDePrestamo(v)));
        }

        @Test
        void prestamo_liquidado_con_cambio_reembolsa_lo_cobrado_sin_el_cambio() {
            UUID v = prestamo("100");
            efectivo(v, "120"); // cambio 20
            assertEquals(d("100"), cliente.cancelarPrestamo(v, null));
        }

        @Test
        void solo_reembolsa_los_abonos_activos() {
            UUID v = prestamo("100");
            efectivo(v, "30"); efectivo(v, "20");
            cliente.cancelarAbono(v, idAbono(v, 0), null);
            assertEquals(d("20"), cliente.cancelarPrestamo(v, null));
        }

        @Test
        void razon_larga_viola_PRES14_y_no_cambia_el_estado() {
            UUID v = prestamo("100");
            assertViolaRegla("PRES-14", () -> cliente.cancelarPrestamo(v, "r".repeat(201)));
            assertEquals(EstadoPrestamo.ACTIVO, prestamoDe(v).getEstadoPrestamo());
        }

        @Test
        void ya_cancelado_inexistente_y_nulo() {
            UUID v = prestamo("100");
            cliente.cancelarPrestamo(v, null);
            assertAll(() -> assertRechaza(() -> cliente.cancelarPrestamo(v, null)),
                      () -> assertViolaRegla("PRES-08", () -> cliente.cancelarPrestamo(UUID.randomUUID(), null)),
                      () -> assertRechaza(() -> cliente.cancelarPrestamo(null, null)));
        }

        @Test
        void un_cliente_inactivo_puede_cancelar_un_prestamo_liquidado() {
            UUID v = prestamo("100");
            efectivo(v, "100");
            cliente.desactivarCliente();
            assertEquals(d("100"), cliente.cancelarPrestamo(v, "venta cancelada"));
            assertEquals(EstadoPrestamo.CANCELADO, prestamoDe(v).getEstadoPrestamo());
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {
        @Test
        void total_abonado_pendiente_y_efectivo_neto() {
            UUID v = prestamo("100");
            efectivo(v, "30");
            transferencia(v, "20", "REF");
            assertAll(
                () -> assertEquals(d("50"), cliente.obtenerTotalAbonadoDePrestamo(v)),
                () -> assertEquals(d("50"), cliente.obtenerMontoPendienteDePrestamo(v)),
                () -> assertEquals(d("30"), cliente.obtenerEfectivoNetoDePrestamo(v)));
        }

        @Test
        void efectivo_neto_resta_el_cambio() {
            UUID v = prestamo("100");
            transferencia(v, "60", "REF");
            efectivo(v, "50"); // abonado 110, cambio 10
            assertEquals(d("40"), cliente.obtenerEfectivoNetoDePrestamo(v));
        }

        @Test
        void prestamo_liquidado_o_cancelado_no_tiene_pendiente() {
            UUID liq = prestamo("100"); efectivo(liq, "100");
            UUID can = prestamo("100"); efectivo(can, "10"); cliente.cancelarPrestamo(can, null);
            assertAll(
                () -> assertEquals(Dinero.CERO, cliente.obtenerMontoPendienteDePrestamo(liq)),
                () -> assertEquals(Dinero.CERO, cliente.obtenerMontoPendienteDePrestamo(can)),
                () -> assertEquals(Dinero.CERO, cliente.obtenerTotalAbonadoDePrestamo(can)),
                () -> assertEquals(Dinero.CERO, cliente.obtenerEfectivoNetoDePrestamo(can)));
        }

        @Test
        void total_deuda_suma_solo_los_activos() {
            UUID a = prestamo("100");
            prestamo("200");
            UUID liq = prestamo("50"); efectivo(liq, "50");
            efectivo(a, "30");
            assertEquals(d("270"), cliente.obtenerTotalDeuda());
        }

        @Test
        void inexistente_o_nulo() {
            assertAll(
                () -> assertViolaRegla("PRES-08", () -> cliente.obtenerTotalAbonadoDePrestamo(UUID.randomUUID())),
                () -> assertViolaRegla("PRES-08", () -> cliente.obtenerMontoPendienteDePrestamo(UUID.randomUUID())),
                () -> assertViolaRegla("PRES-08", () -> cliente.obtenerEfectivoNetoDePrestamo(UUID.randomUUID())),
                () -> assertRechaza(() -> cliente.obtenerTotalAbonadoDePrestamo(null)));
        }
    }

    @Nested
    @DisplayName("desactivar y reactivar")
    class Activacion {
        @Test
        void desactiva_sin_prestamos_activos_y_con_liquidados() {
            UUID v = prestamo("100"); efectivo(v, "100");
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.desactivarCliente());
            assertEquals(EstadoCliente.INACTIVO, cliente.getEstado());
        }

        @Test
        void con_prestamos_activos_PRES17() {
            prestamo("100");
            assertViolaRegla("PRES-17", () -> cliente.desactivarCliente());
            assertEquals(EstadoCliente.ACTIVO, cliente.getEstado());
        }

        @Test
        void ya_inactivo_se_rechaza() {
            cliente.desactivarCliente();
            assertRechaza(() -> cliente.desactivarCliente());
        }

        @Test
        void reactiva_con_nombre_y_descripcion_opcionales() {
            cliente.desactivarCliente();
            assertActualizaFecha(cliente, cliente::getFechaUltimaModificacion, () -> cliente.reactivarCliente(" Don Pepe Jr ", " el hijo "));
            assertAll(() -> assertEquals(EstadoCliente.ACTIVO, cliente.getEstado()), () -> assertEquals("Don Pepe Jr", cliente.getNombre()),
                      () -> assertEquals("el hijo", cliente.getDescripcion()));
        }

        @Test
        void reactiva_conservando_datos_si_no_se_envian() {
            cliente.actualizarDescripcion("original");
            cliente.desactivarCliente();
            cliente.reactivarCliente(null, " ");
            assertAll(() -> assertEquals("Don Pepe", cliente.getNombre()), () -> assertEquals("original", cliente.getDescripcion()));
        }

        @Test
        void validaciones_y_estado() {
            cliente.desactivarCliente();
            assertAll(
                () -> assertViolaRegla("PRES-01", () -> cliente.reactivarCliente("ab", null)),
                () -> assertViolaRegla("PRES-02", () -> cliente.reactivarCliente(null, "a".repeat(201))));
            assertEquals(EstadoCliente.INACTIVO, cliente.getEstado());
            cliente.reactivarCliente(null, null);
            assertRechaza(() -> cliente.reactivarCliente(null, null));
        }
    }

    @Nested
    @DisplayName("encapsulacion e identidad")
    class Encapsulacion {
        @Test
        void listas_inmutables() {
            UUID v = prestamo("100");
            efectivo(v, "10");
            assertAll(
                () -> assertThrows(UnsupportedOperationException.class, () -> cliente.getPrestamos().clear()),
                () -> assertThrows(UnsupportedOperationException.class, () -> prestamoDe(v).getAbonos().clear()));
        }

        @Test
        @DisplayName("POSIBLE FALLO: los mutadores de Prestamo y Abono son publicos y se saltan las reglas del Cliente")
        void mutadores_no_publicos() {
            assertAll(
                () -> sinPublicos(Prestamo.class, "crear", "actualizarMontoDeuda", "agregarAbono", "registrarLiquidacion", "registrarCancelacion", "recuperarAbono"),
                () -> sinPublicos(Abono.class, "crear", "actualizarCodigoTransferencia", "cancelarAbono"));
        }

        private void sinPublicos(Class<?> c, String... nombres) {
            Set<String> buscados = Set.of(nombres);
            for (Method m : c.getDeclaredMethods())
                if (buscados.contains(m.getName()))
                    assertFalse(Modifier.isPublic(m.getModifiers()), c.getSimpleName() + "." + m.getName() + " no debe ser publico");
        }

        @Test
        @DisplayName("POSIBLE FALLO: Cliente no define equals/hashCode por id")
        void mismo_id_es_el_mismo_cliente() {
            Cliente otro = Cliente.crear(USUARIO, SESION, "C-999", "Otra persona", null, null, null, false, null);
            asignarId(otro, cliente.getId());
            assertAll(() -> assertEquals(cliente, otro), () -> assertEquals(cliente.hashCode(), otro.hashCode()));
        }
    }
}

