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
 * "POSIBLE FALLO" marca pruebas que describen el comportamiento correcto pero que el código
 * actual podría no cumplir: si fallan, es lo que falta corregir.
 */
@DisplayName("Capa de dominio: Catalogo, producto (AR)")
public class ProductoTest {

    private Dinero precio, precio2;
    private UUID idCategoria;
    private Producto producto;

    private static Dinero d(String valor) {
        return new Dinero(new BigDecimal(valor)); // siempre con String: new BigDecimal(0.01) arrastra error de double
    }

    private static Imagen img(int n) {
        return new Imagen("productos/imagen" + n + ".png");
    }

    @BeforeEach
    void setUp() {
        idCategoria = UUID.randomUUID(); // ya no depende de Categoria: un bug allá no rompe estas pruebas
        precio = d("100.00");
        precio2 = d("55.00");
        producto = Producto.crear(idCategoria, false, "A123B", "Refresco generico 600ml",
                "Producto de prueba", precio, precio2);
    
    }

    @Nested
    @DisplayName("Pruebas de creacion")
    class MetodoCrear {

        @Test
        @DisplayName("Creacion valida sin categoria, no retornable, sin descripcion y sin precio mayoreo")
        void creacion_Exitosa_SinCategoria_NoRetornable_SinPrecioMayoreo() {
            LocalDateTime antes = LocalDateTime.now();
            Producto p = Producto.crear(null, false, "A123B", "Refresco generico 600ml", null, precio, null);
            LocalDateTime despues = LocalDateTime.now();

            assertAll(
                () -> assertNotNull(p.getId()),
                () -> assertNull(p.getIdCategoria()),
                () -> assertTrue(p.isActivo()),
                () -> assertFalse(p.isRetornable()),
                () -> assertEquals("A123B", p.getCodigoBarras()),
                () -> assertEquals("Refresco generico 600ml", p.getNombre()),
                () -> assertNull(p.getDescripcion()),
                () -> assertEquals(precio, p.getPrecioPublico()),
                () -> assertNull(p.getPrecioMayoreo()),
                () -> assertTrue(p.getImagenes().isEmpty()),
                () -> assertEntre(antes, despues, p.getFechaCreado()),
                () -> assertEntre(antes, despues, p.getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Creacion valida con categoria, retornable, con descripcion y con precio mayoreo")
        void creacion_Exitosa_ConCategoria_Retornable_ConDescripcion_ConPrecioMayoreo() {
            Producto p = Producto.crear(idCategoria, true, "A123B", "Refresco generico 600ml",
                    "Un producto de prueba", precio, precio2);

            assertAll(
                () -> assertEquals(idCategoria, p.getIdCategoria()),
                () -> assertTrue(p.isRetornable()),
                () -> assertEquals("Un producto de prueba", p.getDescripcion()),
                () -> assertEquals(precio2, p.getPrecioMayoreo()));
        }

        @Test
        @DisplayName("Cada producto recibe un id distinto")
        void creacion_IdDistinto() {
            Producto otro = Producto.crear(null, false, "B1", "Otro producto", null, precio, null);

            assertNotEquals(producto.getId(), otro.getId());
        }

        @Test
        @DisplayName("Codigo, nombre y descripcion se guardan sin espacios sobrantes (incluye U+2003)")
        void creacion_NormalizaEspacios() {
            Producto p = Producto.crear(null, false, "  A123B  ", "\u2003 Leche entera  ", "  1 litro ", precio, null);

            assertAll(
                () -> assertEquals("A123B", p.getCodigoBarras()),
                () -> assertEquals("Leche entera", p.getNombre()),
                () -> assertEquals("1 litro", p.getDescripcion()));
        }

        @ParameterizedTest(name = "codigo [{0}] se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t", "\u2003" })
        void creacion_Exception_CodigoNuloVacioOEnBlanco(String codigo) {
            assertRechaza(() -> Producto.crear(null, false, codigo, "Un producto", null, precio, null));
        }

        @Test
        void creacion_CodigoDe50CaracteresEsValido() {
            Producto p = Producto.crear(null, false, "a".repeat(50), "Un producto", null, precio, null);

            assertEquals(50, p.getCodigoBarras().length());
        }

        @Test
        void creacion_Exception_CodigoDe51Caracteres_CATA11() {
            assertViolaRegla("CATA-11", () -> Producto.crear(null, false, "a".repeat(51), "Un producto", null, precio, null));
        }

        @ParameterizedTest(name = "nombre [{0}] se rechaza")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "   ", "\t" })
        void creacion_Exception_NombreNuloVacioOEnBlanco(String nombre) {
            assertRechaza(() -> Producto.crear(null, false, "12345", nombre, null, precio, null));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 200 })
        void creacion_NombreEnLosLimites(int largo) {
            Producto p = Producto.crear(null, false, "12345", "a".repeat(largo), null, precio, null);

            assertEquals(largo, p.getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola CATA-01")
        @ValueSource(ints = { 2, 201 })
        void creacion_Exception_NombreFueraDeLimites_CATA01(int largo) {
            assertViolaRegla("CATA-01", () -> Producto.crear(null, false, "12345", "a".repeat(largo), null, precio, null));
        }

        @Test
        void creacion_Exception_NombreCortoTrasQuitarEspacios_CATA01() {
            assertViolaRegla("CATA-01", () -> Producto.crear(null, false, "12345", "  ab  ", null, precio, null));
        }

        @Test
        void creacion_Exception_PrecioPublicoNulo() {
            assertRechaza(() -> Producto.crear(null, false, "12345", "Un producto", null, null, null));
        }

        @ParameterizedTest(name = "precio publico {0} viola CATA-02")
        @ValueSource(strings = { "0", "-0.01", "0.004" }) // 0.004 se redondea a 0.00
        void creacion_Exception_PrecioPublicoNoPositivo_CATA02(String valor) {
            assertViolaRegla("CATA-02", () -> Producto.crear(null, false, "12345", "Un producto", null, d(valor), null));
        }

        @ParameterizedTest(name = "precio de mayoreo {0} viola CATA-02")
        @ValueSource(strings = { "0", "-0.01", "0.004" }) // antes no se probaba: el negativo iba como precio publico
        void creacion_Exception_PrecioMayoreoNoPositivo_CATA02(String valor) {
            assertViolaRegla("CATA-02", () -> Producto.crear(null, false, "12345", "Un producto", null, precio, d(valor)));
        }

        @Test
        void creacion_DescripcionNulaQuedaNula() {
            assertNull(Producto.crear(null, false, "12345", "Un producto", null, precio, null).getDescripcion());
        }

        @ParameterizedTest(name = "descripcion [{0}] queda en null")
        @ValueSource(strings = { "", "   ", "\t" })
        void creacion_DescripcionEnBlancoQuedaNula(String descripcion) {
            assertNull(Producto.crear(null, false, "12345", "Un producto", descripcion, precio, null).getDescripcion());
        }

        @Test
        void creacion_DescripcionDe300CaracteresEsValida() {
            Producto p = Producto.crear(null, false, "12345", "Un producto", "a".repeat(300), precio, null);

            assertEquals(300, p.getDescripcion().length());
        }

        @Test
        void creacion_Exception_DescripcionDe301Caracteres_CATA07() {
            assertViolaRegla("CATA-07", () -> Producto.crear(null, false, "12345", "Un producto", "a".repeat(301), precio, null));
        }
    }

    @Nested
    @DisplayName("Pruebas de actualizacion del nombre")
    class MetodoActualizarNombre {

        @Test
        void actualizarNombre_Correctamente() {
            producto.actualizarNombre("Refresco de naranja 600ml");

            assertEquals("Refresco de naranja 600ml", producto.getNombre());
        }

        @Test
        void actualizarNombre_ActualizaFechaUltimaModificacion() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarNombre("Otro nombre"));
        }

        @Test
        void actualizarNombre_EliminaEspacios() {
            producto.actualizarNombre("  Bebidas  ");

            assertEquals("Bebidas", producto.getNombre());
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

    @Nested
    @DisplayName("Pruebas de actualizacion del codigo de barras")
    class MetodoActualizarCodigoBarras {

        @Test
        void actualizarCodigoBarras_Correctamente() {
            producto.actualizarCodigoBarras("B456C");

            assertEquals("B456C", producto.getCodigoBarras());
        }

        @Test
        void actualizarCodigoBarras_ActualizaFechaUltimaModificacion() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarCodigoBarras("B456C"));
        }

        @Test
        void actualizarCodigoBarras_EliminaEspacios() {
            producto.actualizarCodigoBarras("  B456C  ");

            assertEquals("B456C", producto.getCodigoBarras());
        }

        @ParameterizedTest(name = "codigo [{0}] se rechaza y conserva el anterior")
        @NullAndEmptySource
        @ValueSource(strings = { " ", "\t" })
        void actualizarCodigoBarras_NuloVacioOEnBlanco(String codigo) {
            assertRechaza(() -> producto.actualizarCodigoBarras(codigo));

            assertEquals("A123B", producto.getCodigoBarras());
        }

        @Test
        void actualizarCodigoBarras_De50Caracteres_EsValido() {
            producto.actualizarCodigoBarras("a".repeat(50));

            assertEquals(50, producto.getCodigoBarras().length());
        }

        @Test
        void actualizarCodigoBarras_De51Caracteres_CATA11() {
            assertViolaRegla("CATA-11", () -> producto.actualizarCodigoBarras("a".repeat(51)));
        }

        @Test
        void actualizarCodigoBarras_MuyLargo_ConCodigoLiberado_CATA11() {
            producto.desactivarProducto(true);

            assertViolaRegla("CATA-11", () -> producto.actualizarCodigoBarras("a".repeat(51)));
        }
    }

    @Nested
    @DisplayName("Pruebas de actualizacion de la descripcion")
    class MetodoActualizarDescripcion {

        @Test
        void actualizarDescripcion_Correctamente() {
            producto.actualizarDescripcion("Refresco sabor naranja");

            assertEquals("Refresco sabor naranja", producto.getDescripcion());
        }

        @Test
        void actualizarDescripcion_ActualizaFechaUltimaModificacion() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarDescripcion("Nueva"));
        }

        @Test
        void actualizarDescripcion_EliminaEspacios() {
            producto.actualizarDescripcion("  Bebida refrescante  ");

            assertEquals("Bebida refrescante", producto.getDescripcion());
        }

        @Test
        void actualizarDescripcion_NulaLaBorra() {
            producto.actualizarDescripcion(null);

            assertNull(producto.getDescripcion());
        }

        @ParameterizedTest(name = "descripcion [{0}] queda en null")
        @ValueSource(strings = { "", "   " })
        void actualizarDescripcion_EnBlancoQuedaNula(String descripcion) {
            producto.actualizarDescripcion(descripcion);

            assertNull(producto.getDescripcion());
        }

        @Test
        void actualizarDescripcion_De300Caracteres_EsValida() {
            producto.actualizarDescripcion("A".repeat(300));

            assertEquals(300, producto.getDescripcion().length());
        }

        @Test
        void actualizarDescripcion_De301Caracteres_CATA07_NoCambiaNada() {
            assertViolaRegla("CATA-07", () -> producto.actualizarDescripcion("A".repeat(301)));

            assertEquals("Producto de prueba", producto.getDescripcion());
        }
    }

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

        @Test
        void precioMayoreo_NuloLoQuita() {
            producto.actualizarPrecioMayoreo(null);

            assertNull(producto.getPrecioMayoreo());
        }

        @ParameterizedTest(name = "precio mayoreo {0} viola CATA-03 y no cambia")
        @ValueSource(strings = { "0", "-10.00", "0.004" })
        void precioMayoreo_NoPositivo_CATA03(String valor) {
            assertViolaRegla("CATA-03", () -> producto.actualizarPrecioMayoreo(d(valor)));

            assertEquals(precio2, producto.getPrecioMayoreo());
        }
    }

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
        @DisplayName("La categoria es opcional (decision pendiente): null se acepta y la quita")
        void actualizarCategoria_NulaLaQuita() {
            producto.actualizarCategoria(null);

            assertNull(producto.getIdCategoria());
        }
    }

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

    @Nested
    @DisplayName("Pruebas de producto retornable")
    class MetodoActualizarEsRetornable {

        @Test
        void actualizarEsRetornable_EnAmbosSentidos() {
            producto.actualizarEsRetornable(true);
            assertTrue(producto.isRetornable());

            producto.actualizarEsRetornable(false);
            assertFalse(producto.isRetornable());
        }

        @Test
        void actualizarEsRetornable_ActualizaFecha() {
            assertActualizaFecha(producto, producto::getFechaUltimaModificacion, () -> producto.actualizarEsRetornable(true));
        }
    }

    @Nested
    @DisplayName("Pruebas de equals y hashCode (identidad = id)")
    class MetodoEqualsYHashCode {

        @Test
        @DisplayName("Mismo id con datos distintos: son iguales y con el mismo hashCode")
        void mismoId_DatosDistintos_SonIguales() {
            Producto otro = Producto.crear(null, true, "ZZZ99", "Otro producto distinto", null, precio2, null);
            asignarId(otro, producto.getId());

            assertAll(
                () -> assertEquals(producto, otro),
                () -> assertEquals(otro, producto),
                () -> assertEquals(producto.hashCode(), otro.hashCode()));
        }

        @Test
        @DisplayName("Mismos datos y mismo codigo de barras pero distinto id: no son iguales")
        void mismosDatos_DistintoId_NoSonIguales() {
            Producto otro = Producto.crear(idCategoria, false, "A123B", "Refresco generico 600ml",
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
