package com.jmmm.pos_project.catalogo.domain.categoria;

import static com.jmmm.pos_project.testSupport.EntidadTestSupport.PASADO;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.asignarId;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertActualizaFecha;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.assertEntre;
import static com.jmmm.pos_project.testSupport.EntidadTestSupport.retrocederFechaUltimaModificacion;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * "POSIBLE FALLO" marca pruebas que describen el comportamiento correcto pero que el código
 * actual no cumple: si fallan, es lo que falta corregir.
 */
@DisplayName("Capa de dominio: Categoria, AR")
public class CategoriaTest {

    Categoria categoria;

    @BeforeEach
    void setUp() {
        categoria = Categoria.crear("Refrescos", "Bebidas refrescantes");
    }

    @Nested
    @DisplayName("Pruebas de creacion de categoria")
    class MetodoCrear {

        @Test
        @DisplayName("Creacion correcta sin descripcion")
        void crear_SinDescripcion() {
            LocalDateTime antes = LocalDateTime.now();
            Categoria c = Categoria.crear("Refrescos", null);
            LocalDateTime despues = LocalDateTime.now();

            assertAll(
                () -> assertNotNull(c.getId()),
                () -> assertEquals("Refrescos", c.getNombre()),
                () -> assertTrue(c.isActivo()),
                () -> assertNull(c.getDescripcion()),
                () -> assertEntre(antes, despues, c.getFechaCreado()),
                () -> assertEntre(antes, despues, c.getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Creacion correcta con descripcion")
        void crear_ConDescripcion() {
            Categoria c = Categoria.crear("Refrescos", "Productos gaseosos como cocacola, pepsi, etc");

            assertAll(
                () -> assertEquals("Refrescos", c.getNombre()),
                () -> assertEquals("Productos gaseosos como cocacola, pepsi, etc", c.getDescripcion()),
                () -> assertTrue(c.isActivo()));
        }

        @Test
        void crear_IdDistinto() {
            assertNotEquals(categoria.getId(), Categoria.crear("Lacteos", null).getId());
        }

        @Test
        @DisplayName("Nombre y descripcion se guardan sin espacios sobrantes")
        void crear_NormalizaEspacios() {
            Categoria c = Categoria.crear("  Bebidas  ", "  Refrescos y jugos  ");

            assertAll(
                () -> assertEquals("Bebidas", c.getNombre()),
                () -> assertEquals("Refrescos y jugos", c.getDescripcion()));
        }

        @Test
        void crear_Exception_NombreNulo() {
            assertRechaza(() -> Categoria.crear(null, null));
        }

        @ParameterizedTest(name = "nombre [{0}] viola CATA-09")
        @ValueSource(strings = { "", " ", "   ", "\t" })
        void crear_Exception_NombreVacioOEnBlanco_CATA09(String nombre) {
            assertViolaRegla("CATA-09", () -> Categoria.crear(nombre, null));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 200 })
        void crear_NombreEnLosLimites(int largo) {
            assertEquals(largo, Categoria.crear("a".repeat(largo), null).getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola CATA-09")
        @ValueSource(ints = { 2, 201 })
        void crear_Exception_NombreFueraDeLimites_CATA09(int largo) {
            assertViolaRegla("CATA-09", () -> Categoria.crear("a".repeat(largo), null));
        }

        @Test
        void crear_Exception_NombreCortoTrasQuitarEspacios_CATA09() {
            assertViolaRegla("CATA-09", () -> Categoria.crear("  ab  ", null));
        }

        @Test
        void crear_DescripcionDe300CaracteresEsValida() {
            assertEquals(300, Categoria.crear("Refrescos", "a".repeat(300)).getDescripcion().length());
        }

        @Test
        void crear_Exception_DescripcionDe301Caracteres_CATA10() {
            assertViolaRegla("CATA-10", () -> Categoria.crear("Refrescos", "a".repeat(301)));
        }

        @ParameterizedTest(name = "descripcion [{0}] queda en null")
        @ValueSource(strings = { "", "   " })
        void crear_DescripcionEnBlancoQuedaNula(String descripcion) {
            assertNull(Categoria.crear("Refrescos", descripcion).getDescripcion());
        }
    }

    @Nested
    @DisplayName("Pruebas de actualizacion del nombre")
    class MetodoActualizarNombre {

        @Test
        void actualizarNombre_Correctamente() {
            categoria.actualizarNombre("Bebidas");

            assertEquals("Bebidas", categoria.getNombre());
        }

        @Test
        void actualizarNombre_ActualizaFecha() {
            assertActualizaFecha(categoria, categoria::getFechaUltimaModificacion, () -> categoria.actualizarNombre("Bebidas"));
        }

        @Test
        void actualizarNombre_EliminaEspacios() {
            categoria.actualizarNombre("  Bebidas  ");

            assertEquals("Bebidas", categoria.getNombre());
        }

        @Test
        void actualizarNombre_Nulo() {
            assertRechaza(() -> categoria.actualizarNombre(null));
        }

        @ParameterizedTest(name = "nombre de {0} caracteres es valido")
        @ValueSource(ints = { 3, 200 })
        void actualizarNombre_EnLosLimites(int largo) {
            categoria.actualizarNombre("A".repeat(largo));

            assertEquals(largo, categoria.getNombre().length());
        }

        @ParameterizedTest(name = "nombre de {0} caracteres viola CATA-09")
        @ValueSource(ints = { 0, 2, 201 })
        void actualizarNombre_FueraDeLimites_CATA09(int largo) {
            assertViolaRegla("CATA-09", () -> categoria.actualizarNombre("A".repeat(largo)));
        }

        @Test
        void actualizarNombre_EnBlanco_CATA09() {
            assertViolaRegla("CATA-09", () -> categoria.actualizarNombre("   "));
        }

        @Test
        @DisplayName("Si la validacion falla, no cambian ni el nombre ni la fecha")
        void actualizarNombre_Falla_NoCambiaNada() {
            retrocederFechaUltimaModificacion(categoria);

            assertViolaRegla("CATA-09", () -> categoria.actualizarNombre("AB"));

            assertAll(
                () -> assertEquals("Refrescos", categoria.getNombre()),
                () -> assertEquals(PASADO, categoria.getFechaUltimaModificacion()));
        }
    }

    @Nested
    @DisplayName("Pruebas de actualizacion de la descripcion")
    class MetodoActualizarDescripcion {

        @Test
        void actualizarDescripcion_Correctamente() {
            categoria.actualizarDescripcion("Bebidas naturales");

            assertEquals("Bebidas naturales", categoria.getDescripcion());
        }

        @Test
        void actualizarDescripcion_CategoriaSinDescripcionPrevia() {
            Categoria sin = Categoria.crear("Lacteos", null);

            sin.actualizarDescripcion("Leche y quesos");

            assertEquals("Leche y quesos", sin.getDescripcion());
        }

        @Test
        void actualizarDescripcion_ActualizaFecha() {
            assertActualizaFecha(categoria, categoria::getFechaUltimaModificacion, () -> categoria.actualizarDescripcion("Nueva"));
        }

        @Test
        void actualizarDescripcion_Nula_LaBorraYActualizaFecha() {
            assertActualizaFecha(categoria, categoria::getFechaUltimaModificacion, () -> categoria.actualizarDescripcion(null));

            assertNull(categoria.getDescripcion());
        }

        @Test
        void actualizarDescripcion_EliminaEspacios() {
            categoria.actualizarDescripcion("  Bebida refrescante  ");

            assertEquals("Bebida refrescante", categoria.getDescripcion());
        }

        @ParameterizedTest(name = "descripcion [{0}] queda en null")
        @ValueSource(strings = { "", "   " })
        void actualizarDescripcion_EnBlancoQuedaNula(String descripcion) {
            categoria.actualizarDescripcion(descripcion);

            assertNull(categoria.getDescripcion());
        }

        @Test
        void actualizarDescripcion_De300Caracteres_EsValida() {
            categoria.actualizarDescripcion("A".repeat(300));

            assertEquals(300, categoria.getDescripcion().length());
        }

        @Test
        void actualizarDescripcion_De301Caracteres_CATA10_NoCambiaNada() {
            retrocederFechaUltimaModificacion(categoria);

            assertViolaRegla("CATA-10", () -> categoria.actualizarDescripcion("A".repeat(301)));

            assertAll(
                () -> assertEquals("Bebidas refrescantes", categoria.getDescripcion()),
                () -> assertEquals(PASADO, categoria.getFechaUltimaModificacion()));
        }
    }

    @Nested
    @DisplayName("Pruebas de desactivacion y activacion")
    class MetodoActivacion {

        @Test
        void desactivar_Correctamente() {
            categoria.desactivar();

            assertFalse(categoria.isActivo());
        }

        @Test
        void desactivar_ActualizaFecha() {
            assertActualizaFecha(categoria, categoria::getFechaUltimaModificacion, () -> categoria.desactivar());
        }

        @Test
        void desactivar_DosVeces_NoFalla() {
            categoria.desactivar();

            assertDoesNotThrow(() -> categoria.desactivar());
            assertFalse(categoria.isActivo());
        }

        @Test
        void activar_Correctamente() {
            categoria.desactivar();

            categoria.activar();

            assertTrue(categoria.isActivo());
        }

        @Test
        void activar_ActualizaFecha() {
            categoria.desactivar();

            assertActualizaFecha(categoria, categoria::getFechaUltimaModificacion, () -> categoria.activar());
        }
    }

    @Nested
    @DisplayName("Pruebas de equals y hashCode (identidad = id)")
    class MetodoEqualsYHashCode {

        @Test
        @DisplayName("Mismo id con datos distintos: son iguales y con el mismo hashCode")
        void mismoId_DatosDistintos_SonIguales() {
            Categoria otra = Categoria.crear("Lacteos", "Productos lacteos");
            asignarId(otra, categoria.getId());

            assertAll(
                () -> assertEquals(categoria, otra),
                () -> assertEquals(otra, categoria),
                () -> assertEquals(categoria.hashCode(), otra.hashCode()));
        }

        @Test
        @DisplayName("Mismos datos pero distinto id: no son iguales")
        void mismosDatos_DistintoId_NoSonIguales() {
            assertNotEquals(categoria, Categoria.crear("Refrescos", "Bebidas refrescantes"));
        }

        @Test
        void igualAsiMismo_NoIgualANuloNiAOtroTipo() {
            assertAll(
                () -> assertEquals(categoria, categoria),
                () -> assertNotEquals(categoria, null),
                () -> assertNotEquals(categoria, "texto"));
        }

        @Test
        void hashCode_NoCambiaAlModificar() {
            int antes = categoria.hashCode();

            categoria.actualizarNombre("Otro nombre");
            categoria.desactivar();

            assertEquals(antes, categoria.hashCode());
        }

        @Test
        void sigueEncontrandoseEnUnHashSetDespuesDeModificarse() {
            Set<Categoria> conjunto = new HashSet<>(Set.of(categoria));

            categoria.actualizarNombre("Otro nombre");

            assertTrue(conjunto.contains(categoria));
        }
    }
}
