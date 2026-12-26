package com.jmmm.pos_project.catalogo.domain.producto;

import static com.jmmm.pos_project.testSupport.EntidadTestSupport.PASADO;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.asignarId;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertActualizaFecha;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertEntre;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.retrocederFechaUltimaModificacion;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/**
 * Convenciones de Producto:
 *  - idCategoria: null = sin categoria (unico opcional que admite null).
 *  - descripcion: "" = sin descripcion.   precioMayoreo: Dinero.CERO = no se vende por mayoreo.
 *  - importeRetornable: Dinero.CERO = no es retornable (ya no existe el campo "retornable").
 *  - Los metodos actualizar* no hacen nada (ni tocan la fecha) si el valor nuevo es igual al actual.
 *
 * "POSIBLE FALLO": comportamiento correcto que el codigo actual no cumple.
 */
@DisplayName("Capa de dominio: Catalogo, producto (AR)")
public class ProductoTest {

    private Dinero precio, precio2;
    private UUID idCategoria;
    private Producto producto;

    private static Dinero d(String valor) {
        return new Dinero(new BigDecimal(valor));
    }

    private static Imagen img(int n) {
        return new Imagen("productos/imagen" + n + ".png");
    }

    private static Producto simple() {
        return Producto.crear(null, Dinero.CERO, "X1", "Un producto", null, d("10.00"), null);
    }

    @BeforeEach
    void setUp() {
        idCategoria = UUID.randomUUID();
        precio = d("100.00");
        precio2 = d("55.00");
        producto = Producto.crear(idCategoria, Dinero.CERO, "A123B", "Refresco generico 600ml",
                "Producto de prueba", precio, precio2);
    }

    /** La operacion no debe tocar fechaUltimaModificacion (no hubo cambio real). */
    private void assertNoCambiaFecha(Producto p, Runnable accion) {
        retrocederFechaUltimaModificacion(p);
        accion.run();
        assertEquals(PASADO, p.getFechaUltimaModificacion(), "La fecha no debia cambiar: el valor era el mismo");
    }

    // ================================================================== crear
    @Nested
    @DisplayName("Pruebas de creacion")
    class MetodoCrear {

        @Test
        @DisplayName("Sin categoria, no retornable, sin descripcion y sin mayoreo: opcionales normalizados")
        void creacion_Exitosa_ValoresOpcionalesNormalizados() {
            LocalDateTime antes = LocalDateTime.now();
            Producto p = Producto.crear(null, Dinero.CERO, "A123B", "Refresco generico 600ml", null, precio, null);
            LocalDateTime despues = LocalDateTime.now();

            assertAll(
                () -> assertNotNull(p.getId()),
                () -> assertNull(p.getIdCategoria()),
                () -> assertTrue(p.isActivo()),
                () -> assertEquals(Dinero.CERO, p.getImporteRetornable()),
                () -> assertEquals("A123B", p.getCodigoBarras()),
                () -> assertEquals("Refresco generico 600ml", p.getNombre()),
                () -> assertEquals("", p.getDescripcion()),
                () -> assertEquals(precio, p.getPrecioPublico()),
                () -> assertEquals(Dinero.CERO, p.getPrecioMayoreo()),
                () -> assertTrue(p.getImagenes().isEmpty()),
                () -> assertEntre(antes, despues, p.getFechaCreado()),
                () -> assertEntre(antes, despues, p.getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Con categoria, importe retornable, descripcion y mayoreo")
        void creacion_Exitosa_ConTodosLosDatos() {
            Producto p = Producto.crear(idCategoria, d("5.00"), "A123B", "Refresco generico 600ml",
                    "Un producto de prueba", precio, precio2);

            assertAll(
                () -> assertEquals(idCategoria, p.getIdCategoria()),
                () -> assertEquals(d("5.00"), p.getImporteRetornable()),
                () -> assertEquals("Un producto de prueba", p.getDescripcion()),
                () -> assertEquals(precio2, p.getPrecioMayoreo()));
        }

        @Test
        void creacion_IdDistinto() {
            assertNotEquals(producto.getId(), simple().getId());
        }

        @Test
        @DisplayName("Codigo, nombre y descripcion se guardan sin espacios sobrantes (incluye U+2003)")
        void creacion_NormalizaEspacios() {
            Producto p = Producto.crear(null, Dinero.CERO, "  A123B  ", "\u2003 Leche entera  ", "  1 litro ", precio, null);

            assertAll(
                () -> assertEquals("A123B", p.getCodigoBarras()),
                () -> assertEquals("Leche entera", p.getNombre()),
                () -> assertEquals("1 litro", p.getDescripcion()));
        }

        @ParameterizedTest(name = "codigo [{0}] se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t", "\u2003" })
        void creacion_Exception_CodigoNuloVacioOEnBlanco(String codigo) {
            assertRechaza(() -> Producto.crear(null, Dinero.CERO, codigo, "Un producto", null, precio, null));
        }

        @Test
        void creacion_Codigo_50Valido_51ViolaCATA11() {
            assertEquals(50, Producto.crear(null, Dinero.CERO, "a".repeat(50), "Un producto", null, precio, null).getCodigoBarras().length());
            assertViolaRegla("CATA-11", () -> Producto.crear(null, Dinero.CERO, "a".repeat(51), "Un producto", null, precio, null));
        }

        @ParameterizedTest(name = "nombre [{0}] se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "   ", "\t" })
        void creacion_Exception_NombreNuloVacioOEnBlanco(String nombre) {
            assertRechaza(() -> Producto.crear(null, Dinero.CERO, "12345", nombre, null, precio, null));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 200 })
        void creacion_NombreEnLosLimites(int largo) {
            assertEquals(largo, Producto.crear(null, Dinero.CERO, "12345", "a".repeat(largo), null, precio, null).getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola CATA-01")
        @ValueSource(ints = { 2, 201 })
        void creacion_Exception_NombreFueraDeLimites_CATA01(int largo) {
            assertViolaRegla("CATA-01", () -> Producto.crear(null, Dinero.CERO, "12345", "a".repeat(largo), null, precio, null));
        }

        @Test
        void creacion_Exception_NombreCortoTrasQuitarEspacios_CATA01() {
            assertViolaRegla("CATA-01", () -> Producto.crear(null, Dinero.CERO, "12345", "  ab  ", null, precio, null));
        }

        @Test
        void creacion_Exception_PrecioPublicoNulo() {
            assertRechaza(() -> Producto.crear(null, Dinero.CERO, "12345", "Un producto", null, null, null));
        }

        @ParameterizedTest(name = "precio publico {0} viola CATA-02")
        @ValueSource(strings = { "0", "-0.01", "0.004" })
        void creacion_Exception_PrecioPublicoNoPositivo_CATA02(String valor) {
            assertViolaRegla("CATA-02", () -> Producto.crear(null, Dinero.CERO, "12345", "Un producto", null, d(valor), null));
        }

        @Test
        @DisplayName("Mayoreo opcional: null, 0 y lo que se redondea a 0 quedan como Dinero.CERO")
        void creacion_Mayoreo_OpcionalQuedaCero() {
            assertAll(
                () -> assertEquals(Dinero.CERO, Producto.crear(null, Dinero.CERO, "1", "Un producto", null, precio, null).getPrecioMayoreo()),
                () -> assertEquals(Dinero.CERO, Producto.crear(null, Dinero.CERO, "1", "Un producto", null, precio, d("0")).getPrecioMayoreo()),
                () -> assertEquals(Dinero.CERO, Producto.crear(null, Dinero.CERO, "1", "Un producto", null, precio, d("0.004")).getPrecioMayoreo()));
        }

        @Test
        void creacion_Exception_PrecioMayoreoNegativo_CATA02() {
            assertViolaRegla("CATA-02", () -> Producto.crear(null, Dinero.CERO, "12345", "Un producto", null, precio, d("-0.01")));
        }

        @Test
        @DisplayName("Importe retornable obligatorio: null se rechaza (se usa 0.00 para 'no retornable')")
        void creacion_Exception_ImporteNulo() {
            assertRechaza(() -> Producto.crear(null, null, "12345", "Un producto", null, precio, null));
        }

        @Test
        void creacion_Exception_ImporteNegativo() {
            assertRechaza(() -> Producto.crear(null, d("-0.01"), "12345", "Un producto", null, precio, null));
        }

        @Test
        void creacion_ImporteRetornable_CeroYRedondeadoAZeroQuedanCero() {
            assertAll(
                () -> assertEquals(Dinero.CERO, Producto.crear(null, d("0"), "1", "Un producto", null, precio, null).getImporteRetornable()),
                () -> assertEquals(Dinero.CERO, Producto.crear(null, d("0.004"), "1", "Un producto", null, precio, null).getImporteRetornable()));
        }

        @ParameterizedTest(name = "descripcion [{0}] queda como cadena vacia")
        @NullAndEmptySource
        @ValueSource(strings = { "   ", "\t" })
        void creacion_DescripcionOpcionalQuedaVacia(String descripcion) {
            assertEquals("", Producto.crear(null, Dinero.CERO, "12345", "Un producto", descripcion, precio, null).getDescripcion());
        }

        @Test
        void creacion_Descripcion_300Valida_301ViolaCATA07() {
            assertEquals(300, Producto.crear(null, Dinero.CERO, "1", "Un producto", "a".repeat(300), precio, null).getDescripcion().length());
            assertViolaRegla("CATA-07", () -> Producto.crear(null, Dinero.CERO, "1", "Un producto", "a".repeat(301), precio, null));
        }
    }

    // ================================================================== nombre
    @Nested
    @DisplayName("Pruebas de actualizacion del nombre")
    class MetodoActualizarNombre {

        @Test
        void actualizarNombre_Correctamente() {
            producto.actualizarNombre("Refresco de naranja 600ml");
            assertEquals("Refresco de naranja 600ml", producto.getNombre());
        }

        @Test
        void actualizarNombre_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarNombre("Otro nombre"));
        }

        @Test
        void actualizarNombre_EliminaEspacios() {
            producto.actualizarNombre("  Bebidas  ");
            assertEquals("Bebidas", producto.getNombre());
        }

        @Test
        @DisplayName("El mismo nombre (aunque llegue con espacios) no es un cambio: no toca la fecha")
        void actualizarNombre_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarNombre("Refresco generico 600ml"));
            assertNoCambiaFecha(producto, () -> producto.actualizarNombre("  Refresco generico 600ml  "));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 200 })
        void actualizarNombre_EnLosLimites(int largo) {
            producto.actualizarNombre("A".repeat(largo));
            assertEquals(largo, producto.getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola CATA-01")
        @ValueSource(ints = { 0, 2, 201 })
        void actualizarNombre_FueraDeLimites_CATA01(int largo) {
            assertViolaRegla("CATA-01", () -> producto.actualizarNombre("A".repeat(largo)));
        }

        @ParameterizedTest(name = "nombre [{0}] viola CATA-01")
        @ValueSource(strings = { " ", "   ", "\t" })
        void actualizarNombre_EnBlanco_CATA01(String nombre) {
            assertViolaRegla("CATA-01", () -> producto.actualizarNombre(nombre));
        }

        @Test
        void actualizarNombre_Nulo() {
            assertRechaza(() -> producto.actualizarNombre(null));
        }

        @Test
        @DisplayName("Si la validacion falla, no cambian ni el nombre ni la fecha")
        void actualizarNombre_Falla_NoCambiaNada() {
            retrocederFechaUltimaModificacion(producto);
            assertViolaRegla("CATA-01", () -> producto.actualizarNombre("ab"));
            assertAll(
                () -> assertEquals("Refresco generico 600ml", producto.getNombre()),
                () -> assertEquals(PASADO, producto.getFechaUltimaModificacion()));
        }
    }

    // ================================================================== codigo de barras
    @Nested
    @DisplayName("Pruebas de actualizacion del codigo de barras")
    class MetodoActualizarCodigoBarras {

        @Test
        void actualizarCodigoBarras_Correctamente() {
            producto.actualizarCodigoBarras("B456C");
            assertEquals("B456C", producto.getCodigoBarras());
        }

        @Test
        void actualizarCodigoBarras_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarCodigoBarras("B456C"));
        }

        @Test
        void actualizarCodigoBarras_EliminaEspacios() {
            producto.actualizarCodigoBarras("  B456C  ");
            assertEquals("B456C", producto.getCodigoBarras());
        }

        @Test
        void actualizarCodigoBarras_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarCodigoBarras("A123B"));
        }

        @Test
        void actualizarCodigoBarras_IgualConEspacios_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarCodigoBarras("  A123B  "));
        }

        @ParameterizedTest(name = "codigo [{0}] se rechaza y conserva el anterior")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void actualizarCodigoBarras_NuloVacioOEnBlanco(String codigo) {
            assertRechaza(() -> producto.actualizarCodigoBarras(codigo));
            assertEquals("A123B", producto.getCodigoBarras());
        }

        @Test
        void actualizarCodigoBarras_50Valido_51ViolaCATA11() {
            producto.actualizarCodigoBarras("a".repeat(50));
            assertEquals(50, producto.getCodigoBarras().length());
            assertViolaRegla("CATA-11", () -> producto.actualizarCodigoBarras("a".repeat(51)));
        }

        @Test
        void actualizarCodigoBarras_MuyLargo_ConCodigoLiberado_CATA11() {
            producto.desactivarProducto(true);
            assertViolaRegla("CATA-11", () -> producto.actualizarCodigoBarras("a".repeat(51)));
        }

        @Test
        @DisplayName("POSIBLE FALLO: con el codigo liberado (null) compareTo lanza NullPointerException")
        void actualizarCodigoBarras_ConCodigoLiberado_AsignaElNuevo() {
            producto.desactivarProducto(true);

            producto.actualizarCodigoBarras("NUEVO-1");

            assertEquals("NUEVO-1", producto.getCodigoBarras());
        }
    }

    // ================================================================== descripcion
    @Nested
    @DisplayName("Pruebas de actualizacion de la descripcion")
    class MetodoActualizarDescripcion {

        @Test
        void actualizarDescripcion_Correctamente() {
            producto.actualizarDescripcion("Refresco sabor naranja");
            assertEquals("Refresco sabor naranja", producto.getDescripcion());
        }

        @Test
        void actualizarDescripcion_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarDescripcion("Nueva"));
        }

        @Test
        void actualizarDescripcion_EliminaEspacios() {
            producto.actualizarDescripcion("  Bebida refrescante  ");
            assertEquals("Bebida refrescante", producto.getDescripcion());
        }

        @ParameterizedTest(name = "descripcion [{0}] la deja como cadena vacia")
        @NullAndEmptySource
        @ValueSource(strings = { "   ", "\t" })
        void actualizarDescripcion_NulaOEnBlancoLaVacia(String descripcion) {
            producto.actualizarDescripcion(descripcion);
            assertEquals("", producto.getDescripcion());
        }

        @Test
        void actualizarDescripcion_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarDescripcion("Producto de prueba"));
            assertNoCambiaFecha(producto, () -> producto.actualizarDescripcion("  Producto de prueba  "));
        }

        @Test
        @DisplayName("Vaciar una descripcion que ya esta vacia no es un cambio (\"\", blanco y null)")
        void actualizarDescripcion_VaciaSobreVacia_NoCambiaFecha() {
            Producto sinDescripcion = simple();
            assertAll(
                () -> assertNoCambiaFecha(sinDescripcion, () -> sinDescripcion.actualizarDescripcion("")),
                () -> assertNoCambiaFecha(sinDescripcion, () -> sinDescripcion.actualizarDescripcion("   ")));
        }

        @Test
        @DisplayName("POSIBLE FALLO: null se compara contra \"\" sin normalizar y cuenta como cambio")
        void actualizarDescripcion_NullSobreVacia_NoCambiaFecha() {
            Producto sinDescripcion = simple();
            assertNoCambiaFecha(sinDescripcion, () -> sinDescripcion.actualizarDescripcion(null));
        }

        @Test
        void actualizarDescripcion_300Valida_301ViolaCATA07_NoCambiaNada() {
            producto.actualizarDescripcion("A".repeat(300));
            assertEquals(300, producto.getDescripcion().length());

            producto.actualizarDescripcion("Producto de prueba");
            assertViolaRegla("CATA-07", () -> producto.actualizarDescripcion("A".repeat(301)));
            assertEquals("Producto de prueba", producto.getDescripcion());
        }
    }

    // ================================================================== precios
    @Nested
    @DisplayName("Pruebas de actualizacion de precios")
    class MetodoActualizarPrecios {

        @Test
        void precioPublico_Correctamente() {
            producto.actualizarPrecioPublico(d("120.50"));
            assertEquals(d("120.50"), producto.getPrecioPublico());
        }

        @Test
        void precioPublico_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarPrecioPublico(d("120.50")));
        }

        @Test
        void precioPublico_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarPrecioPublico(d("100")));
        }

        @Test
        void precioPublico_Nulo() {
            assertRechaza(() -> producto.actualizarPrecioPublico(null));
        }

        @ParameterizedTest(name = "precio publico {0} viola CATA-03 y no cambia")
        @ValueSource(strings = { "0", "-10.00", "0.004" })
        void precioPublico_NoPositivo_CATA03(String valor) {
            assertViolaRegla("CATA-03", () -> producto.actualizarPrecioPublico(d(valor)));
            assertEquals(precio, producto.getPrecioPublico());
        }

        @Test
        void precioMayoreo_Correctamente() {
            producto.actualizarPrecioMayoreo(d("40.00"));
            assertEquals(d("40.00"), producto.getPrecioMayoreo());
        }

        @Test
        void precioMayoreo_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarPrecioMayoreo(d("40.00")));
        }

        @ParameterizedTest(name = "mayoreo {0} lo quita (queda Dinero.CERO)")
        @ValueSource(strings = { "0", "0.004" })
        void precioMayoreo_CeroLoQuita(String valor) {
            producto.actualizarPrecioMayoreo(d(valor));
            assertEquals(Dinero.CERO, producto.getPrecioMayoreo());
        }

        @Test
        void precioMayoreo_NuloLoQuita_YActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarPrecioMayoreo(null));
            assertEquals(Dinero.CERO, producto.getPrecioMayoreo());
        }

        @Test
        void precioMayoreo_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarPrecioMayoreo(d("55")));
        }

        @Test
        @DisplayName("Quitar un mayoreo que no existe (null o 0 sobre Dinero.CERO) no es un cambio")
        void precioMayoreo_QuitarLoQueNoExiste_NoCambiaFecha() {
            Producto sinMayoreo = simple();
            assertAll(
                () -> assertNoCambiaFecha(sinMayoreo, () -> sinMayoreo.actualizarPrecioMayoreo(null)),
                () -> assertNoCambiaFecha(sinMayoreo, () -> sinMayoreo.actualizarPrecioMayoreo(d("0"))));
        }

        @ParameterizedTest(name = "mayoreo {0} viola CATA-03 y no cambia")
        @ValueSource(strings = { "-0.01", "-10.00" })
        void precioMayoreo_Negativo_CATA03(String valor) {
            assertViolaRegla("CATA-03", () -> producto.actualizarPrecioMayoreo(d(valor)));
            assertEquals(precio2, producto.getPrecioMayoreo());
        }
    }

    // ================================================================== importe retornable
    @Nested
    @DisplayName("Pruebas del importe retornable (reemplaza al campo retornable)")
    class MetodoActualizarImporteRetornable {

        @Test
        void importe_Correctamente_YActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarImporteRetornable(d("5.00")));
            assertEquals(d("5.00"), producto.getImporteRetornable());
        }

        @ParameterizedTest(name = "importe [{0}] deja de ser retornable (Dinero.CERO)")
        @NullAndEmptySource
        @ValueSource(strings = { "0", "0.004" })
        void importe_CeroNuloORedondeadoAZeroLoQuita(String valor) {
            producto.actualizarImporteRetornable(d("5.00"));
            Dinero nuevo = (valor == null || valor.isEmpty()) ? null : d(valor);

            producto.actualizarImporteRetornable(nuevo);

            assertEquals(Dinero.CERO, producto.getImporteRetornable());
        }

        @Test
        void importe_Igual_NoCambiaFecha() {
            producto.actualizarImporteRetornable(d("5.00"));
            assertNoCambiaFecha(producto, () -> producto.actualizarImporteRetornable(d("5")));
        }

        @Test
        @DisplayName("Quitar el importe a un producto que no es retornable no es un cambio")
        void importe_QuitarLoQueNoExiste_NoCambiaFecha() {
            assertAll(
                () -> assertNoCambiaFecha(producto, () -> producto.actualizarImporteRetornable(null)),
                () -> assertNoCambiaFecha(producto, () -> producto.actualizarImporteRetornable(d("0"))));
        }

        @Test
        @DisplayName("Importe negativo se rechaza y no cambia nada (la regla aun no tiene ID: hoy es el literal \"CATA-\")")
        void importe_Negativo_Rechaza() {
            producto.actualizarImporteRetornable(d("5.00"));
            retrocederFechaUltimaModificacion(producto);

            assertRechaza(() -> producto.actualizarImporteRetornable(d("-1.00")));

            assertAll(
                () -> assertEquals(d("5.00"), producto.getImporteRetornable()),
                () -> assertEquals(PASADO, producto.getFechaUltimaModificacion()));
        }
    }

    // ================================================================== categoria
    @Nested
    @DisplayName("Pruebas de actualizacion de categoria")
    class MetodoActualizarCategoria {

        @Test
        void actualizarCategoria_Correctamente() {
            UUID nueva = UUID.randomUUID();
            producto.actualizarCategoria(nueva);
            assertEquals(nueva, producto.getIdCategoria());
        }

        @Test
        void actualizarCategoria_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarCategoria(UUID.randomUUID()));
        }

        @Test
        @DisplayName("La categoria es opcional: null se acepta y la quita")
        void actualizarCategoria_NulaLaQuita() {
            producto.actualizarCategoria(null);
            assertNull(producto.getIdCategoria());
        }

        @Test
        void actualizarCategoria_Igual_NoCambiaFecha() {
            assertNoCambiaFecha(producto, () -> producto.actualizarCategoria(idCategoria));
        }

        @Test
        void actualizarCategoria_NullSobreNull_NoCambiaFecha() {
            Producto sinCategoria = simple();
            assertNoCambiaFecha(sinCategoria, () -> sinCategoria.actualizarCategoria(null));
        }
    }

    // ================================================================== imagenes
    @Nested
    @DisplayName("Pruebas de imagenes")
    class MetodoImagenes {

        @Test
        void agregarImagen_Correctamente() {
            producto.agregarImagen(img(1));
            assertEquals(List.of(img(1)), producto.getImagenes());
        }

        @Test
        void agregarImagen_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.agregarImagen(img(1)));
        }

        @Test
        void agregarImagen_ConservaElOrdenDeInsercion() {
            producto.agregarImagen(img(1));
            producto.agregarImagen(img(2));
            producto.agregarImagen(img(3));
            assertEquals(List.of(img(1), img(2), img(3)), producto.getImagenes());
        }

        @Test
        void agregarImagen_Nula() {
            assertRechaza(() -> producto.agregarImagen(null));
        }

        @Test
        void agregarImagen_Duplicada() {
            producto.agregarImagen(img(1));
            assertRechaza(() -> producto.agregarImagen(img(1)));
            assertEquals(1, producto.getImagenes().size());
        }

        @Test
        void agregarImagen_MaximoDe9() {
            for (int i = 1; i <= 9; i++) producto.agregarImagen(img(i));
            assertEquals(9, producto.getImagenes().size());
        }

        @Test
        void agregarImagen_Decima_CATA05_NoCambiaNada() {
            for (int i = 1; i <= 9; i++) producto.agregarImagen(img(i));
            assertViolaRegla("CATA-05", () -> producto.agregarImagen(img(10)));
            assertEquals(9, producto.getImagenes().size());
        }

        @Test
        void getImagenes_DevuelveUnaCopiaInmutable() {
            producto.agregarImagen(img(1));
            assertThrows(UnsupportedOperationException.class, () -> producto.getImagenes().add(img(2)));
            assertEquals(1, producto.getImagenes().size());
        }

        @Test
        void removerImagen_Correctamente() {
            producto.agregarImagen(img(1));
            producto.removerImagen(0);
            assertTrue(producto.getImagenes().isEmpty());
        }

        @Test
        @DisplayName("Al quitar una imagen las demas recorren su posicion (sin huecos)")
        void removerImagen_RecorreLasPosiciones() {
            for (int i = 1; i <= 4; i++) producto.agregarImagen(img(i));
            producto.removerImagen(1);
            assertEquals(List.of(img(1), img(3), img(4)), producto.getImagenes());
        }

        @Test
        void removerImagen_LaPrimeraYLaUltima() {
            for (int i = 1; i <= 3; i++) producto.agregarImagen(img(i));
            producto.removerImagen(0);
            producto.removerImagen(1);
            assertEquals(List.of(img(2)), producto.getImagenes());
        }

        @Test
        void removerImagen_ActualizaFecha() {
            producto.agregarImagen(img(1));
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.removerImagen(0));
        }

        @ParameterizedTest(name = "posicion {0} viola CATA-06")
        @ValueSource(ints = { -1, 3, 8 })
        void removerImagen_FueraDeRango_CATA06(int posicion) {
            for (int i = 1; i <= 3; i++) producto.agregarImagen(img(i));
            assertViolaRegla("CATA-06", () -> producto.removerImagen(posicion));
            assertEquals(3, producto.getImagenes().size());
        }

        @Test
        void removerImagen_SinImagenes_CATA06() {
            assertViolaRegla("CATA-06", () -> producto.removerImagen(0));
        }
    }

    // ================================================================== activacion
    @Nested
    @DisplayName("Pruebas de desactivacion y activacion")
    class MetodoActivacion {

        @Test
        void desactivar_ConservandoElCodigo() {
            producto.desactivarProducto(false);
            assertAll(() -> assertFalse(producto.isActivo()), () -> assertEquals("A123B", producto.getCodigoBarras()));
        }

        @Test
        void desactivar_LiberandoElCodigo() {
            producto.desactivarProducto(true);
            assertAll(() -> assertFalse(producto.isActivo()), () -> assertNull(producto.getCodigoBarras()));
        }

        @Test
        void desactivar_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.desactivarProducto(false));
        }

        @Test
        @DisplayName("Desactivar un producto ya inactivo no falla (comportamiento actual)")
        void desactivar_DosVeces_NoFalla() {
            producto.desactivarProducto(false);
            assertDoesNotThrow(() -> producto.desactivarProducto(false));
            assertFalse(producto.isActivo());
        }

        @Test
        void activar_ConservandoElCodigoExistente() {
            producto.desactivarProducto(false);
            producto.activarProducto(null);
            assertAll(() -> assertTrue(producto.isActivo()), () -> assertEquals("A123B", producto.getCodigoBarras()));
        }

        @Test
        void activar_ConCodigoLiberado_AsignaElNuevoSinEspacios() {
            producto.desactivarProducto(true);
            producto.activarProducto("  C789D  ");
            assertAll(() -> assertTrue(producto.isActivo()), () -> assertEquals("C789D", producto.getCodigoBarras()));
        }

        @Test
        void activar_ActualizaFecha() {
            producto.desactivarProducto(false);
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.activarProducto(null));
        }

        @ParameterizedTest(name = "activar con codigo [{0}] viola CATA-08")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void activar_ConCodigoLiberadoSinNuevoCodigo_CATA08(String codigo) {
            producto.desactivarProducto(true);
            assertViolaRegla("CATA-08", () -> producto.activarProducto(codigo));
            assertAll(() -> assertFalse(producto.isActivo()), () -> assertNull(producto.getCodigoBarras()));
        }

        @Test
        void activar_ConCodigoDe51Caracteres_CATA11_SigueInactivo() {
            producto.desactivarProducto(true);
            assertViolaRegla("CATA-11", () -> producto.activarProducto("a".repeat(51)));
            assertFalse(producto.isActivo());
        }
    }

    // ================================================================== reconstruir
    @Nested
    @DisplayName("Pruebas de reconstruir (solo para el mapper de persistencia)")
    class MetodoReconstruir {

        @Test
        void restauraTodosLosCamposSinTocarFechasNiNormalizar() {
            UUID id = UUID.randomUUID();
            LocalDateTime creado = LocalDateTime.of(2026, 1, 10, 9, 0);
            LocalDateTime modificado = LocalDateTime.of(2026, 2, 20, 18, 30);

            Producto r = Producto.reconstruir(id, idCategoria, false, d("5.00"), "COD-1", "Un nombre",
                    "Una descripcion", d("10.00"), d("8.00"), new ArrayList<>(List.of(img(1), img(2))), creado, modificado);

            assertAll(
                () -> assertEquals(id, r.getId()), () -> assertEquals(idCategoria, r.getIdCategoria()),
                () -> assertFalse(r.isActivo()), () -> assertEquals(d("5.00"), r.getImporteRetornable()),
                () -> assertEquals("COD-1", r.getCodigoBarras()), () -> assertEquals("Un nombre", r.getNombre()),
                () -> assertEquals("Una descripcion", r.getDescripcion()), () -> assertEquals(d("10.00"), r.getPrecioPublico()),
                () -> assertEquals(d("8.00"), r.getPrecioMayoreo()), () -> assertEquals(List.of(img(1), img(2)), r.getImagenes()),
                () -> assertEquals(creado, r.getFechaCreado()), () -> assertEquals(modificado, r.getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Admite un producto con el codigo liberado (null), que es un estado valido en base de datos")
        void admiteCodigoLiberado() {
            Producto r = Producto.reconstruir(UUID.randomUUID(), null, false, Dinero.CERO, null, "Un nombre", "",
                    d("10.00"), Dinero.CERO, new ArrayList<>(), LocalDateTime.now(), LocalDateTime.now());
            assertAll(() -> assertNull(r.getCodigoBarras()), () -> assertFalse(r.isActivo()));
        }

        @Test
        @DisplayName("Copia la lista de imagenes: cambiarla despues no afecta al producto")
        void copiaLaListaDeImagenes() {
            List<Imagen> origen = new ArrayList<>(List.of(img(1)));
            Producto r = Producto.reconstruir(UUID.randomUUID(), null, true, Dinero.CERO, "C1", "Un nombre", "",
                    d("10.00"), Dinero.CERO, origen, LocalDateTime.now(), LocalDateTime.now());

            origen.add(img(2));

            assertEquals(List.of(img(1)), r.getImagenes());
        }

        @Test
        @DisplayName("Un producto reconstruido se puede modificar con las reglas normales")
        void seComportaComoUnProductoNormal() {
            Producto r = Producto.reconstruir(UUID.randomUUID(), null, true, Dinero.CERO, "C1", "Un nombre", "",
                    d("10.00"), Dinero.CERO, new ArrayList<>(), LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0));
            assertActualizaFecha(r, r::getFechaUltimaModificacion, () -> r.actualizarNombre("Otro nombre"));
            r.agregarImagen(img(1));
            assertEquals(1, r.getImagenes().size());
        }
    }

    // ================================================================== equals / hashCode
    @Nested
    @DisplayName("Pruebas de equals y hashCode (identidad = id)")
    class MetodoEqualsYHashCode {

        @Test
        @DisplayName("Mismo id con datos distintos: son iguales y con el mismo hashCode")
        void mismoId_DatosDistintos_SonIguales() {
            Producto otro = Producto.crear(null, d("5.00"), "ZZZ99", "Otro producto distinto", null, precio2, null);
            asignarId(otro, producto.getId());

            assertAll(
                () -> assertEquals(producto, otro),
                () -> assertEquals(otro, producto),
                () -> assertEquals(producto.hashCode(), otro.hashCode()));
        }

        @Test
        @DisplayName("Mismos datos y mismo codigo de barras pero distinto id: no son iguales")
        void mismosDatos_DistintoId_NoSonIguales() {
            Producto otro = Producto.crear(idCategoria, Dinero.CERO, "A123B", "Refresco generico 600ml",
                    "Producto de prueba", precio, precio2);
            assertNotEquals(producto, otro);
        }

        @Test
        void igualAsiMismo_NoIgualANuloNiAOtroTipo() {
            assertAll(
                () -> assertEquals(producto, producto),
                () -> assertNotEquals(producto, null),
                () -> assertNotEquals(producto, "texto"));
        }

        @Test
        @DisplayName("El hashCode no cambia aunque cambien nombre, codigo o estado")
        void hashCode_NoCambiaAlModificar() {
            int antes = producto.hashCode();

            producto.actualizarNombre("Otro nombre");
            producto.actualizarCodigoBarras("ZZ999");
            producto.desactivarProducto(true);

            assertEquals(antes, producto.hashCode());
        }

        @Test
        void sigueEncontrandoseEnUnHashSetDespuesDeModificarse() {
            Set<Producto> conjunto = new HashSet<>(Set.of(producto));
            producto.actualizarNombre("Otro nombre");
            assertTrue(conjunto.contains(producto));
        }
    }
}
