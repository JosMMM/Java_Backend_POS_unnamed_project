package com.jmmm.pos_project.catalogo.domain.producto;


import static com.jmmm.pos_project.testSupport.ReglaAssert.assertRechaza;
import static com.jmmm.pos_project.testSupport.ReglaAssert.assertViolaRegla;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;



/** "POSIBLE FALLO": pruebas del comportamiento recomendado que el código actual no cumple. */
@DisplayName("Capa de dominio: Catalogo, Imagen (VO)")
public class ImagenTest {

    @Test
    void crea_ConRutaRelativaValida() {
        Imagen imagen = new Imagen("productos/refresco.png");

        assertAll(
            () -> assertEquals("productos/refresco.png", imagen.pathRelativo()),
            () -> assertEquals("productos/refresco.png", imagen.getPathRelativo()));
    }

    @ParameterizedTest(name = "extension .{0} es valida")
    @ValueSource(strings = { "png", "jpg", "jpeg", "webp", "PNG", "Jpg", "WEBP" })
    void extensionesValidas(String extension) {
        assertEquals("productos/foto." + extension, new Imagen("productos/foto." + extension).pathRelativo());
    }

    @Test
    @DisplayName("La capitalizacion del path se conserva: en Linux Fotos/Coca.PNG y fotos/coca.png son archivos distintos")
    void conservaLaCapitalizacion() {
        assertEquals("Fotos/Coca.PNG", new Imagen("Fotos/Coca.PNG").pathRelativo());
    }

    @ParameterizedTest(name = "ruta [{0}] viola CATA-04")
    @ValueSource(strings = { "productos/foto.gif", "productos/foto.bmp", "productos/foto.pdf", "productos/foto.svg",
            "productos/sinextension", "productos/foto.", "productos/foto.png.exe", "productos/foto.pngx" })
    void extensionInvalida_CATA04(String ruta) {
        assertViolaRegla("CATA-04", () -> new Imagen(ruta));
    }

    @ParameterizedTest(name = "ruta [{0}] se rechaza")
    @NullAndEmptySource
    @ValueSource(strings = { " ", "\t" })
    void nulaVaciaOEnBlanco(String ruta) {
        assertRechaza(() -> new Imagen(ruta));
    }

    @Test
    void quitaEspaciosSobrantes() {
        assertEquals("productos/foto.png", new Imagen("  productos/foto.png  ").pathRelativo());
    }

    @ParameterizedTest(name = "ruta [{0}] no es relativa y se rechaza")
    @ValueSource(strings = { "/etc/foto.png", "../foto.png", "productos/../foto.png", "productos\\foto.png" })
    void rutasNoRelativas(String ruta) {
        assertRechaza(() -> new Imagen(ruta));
    }

    @ParameterizedTest(name = "ruta [{0}] no es relativa y se rechaza")
    @ValueSource(strings = { "https://ejemplo.com/foto.png", "C:/fotos/foto.png" })
    void urlsYRutasConUnidad(String ruta) {
        assertRechaza(() -> new Imagen(ruta));
    }

    @Test
    void dosImagenesConLaMismaRutaSonIguales() {
        Imagen a = new Imagen("productos/foto.png");
        Imagen b = new Imagen("  productos/foto.png ");

        assertAll(() -> assertEquals(a, b), () -> assertEquals(a.hashCode(), b.hashCode()));
    }

    @Test
    void rutasDistintasOConDistintaCapitalizacionNoSonIguales() {
        assertAll(
            () -> assertNotEquals(new Imagen("productos/a.png"), new Imagen("productos/b.png")),
            () -> assertNotEquals(new Imagen("productos/A.png"), new Imagen("productos/a.png")));
    }
}
