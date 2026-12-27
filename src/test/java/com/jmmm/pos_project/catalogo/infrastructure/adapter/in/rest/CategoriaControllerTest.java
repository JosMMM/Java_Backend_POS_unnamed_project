package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.CategoriaResponse;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence.CategoriaJpaRepository;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence.ProductoJpaRepository;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/**
 * Pruebas de integracion de CategoriaController: peticion HTTP real -> servicio -> adaptador -> base de datos.
 *
 * Los PATCH necesitan un cliente HTTP que los soporte (JDK HttpClient o Apache httpclient5 en el classpath de pruebas).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class CategoriaControllerTest {

    // DEPENDENCIAS -------------------------------------------

    private static final String BASE_URL = "/api/V1/categorias";
    private static final ParameterizedTypeReference<List<CategoriaResponse>> TIPO_LISTA = new ParameterizedTypeReference<>() {};

    @Autowired
    private TestRestTemplate restTester;

    // Se usan las interfaces (puertos), no los adaptadores
    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaJpaRepository categoriaJpa; // Unicamente para deleteAll() y count()

    @Autowired
    private ProductoJpaRepository productoJpa;   // Los productos se borran primero: referencian a la categoria

    @BeforeEach
    @AfterEach
    void reiniciar(){
        productoJpa.deleteAll();
        categoriaJpa.deleteAll();
    }

    // HELPERS ------------------------------------------------
    private <T> HttpEntity<T> construirJson(T body){
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<T>(body, headers);
    }

    /** Cuerpo JSON a partir de pares clave, valor (admite null y no depende del constructor de los DTO). */
    private Map<String, Object> json(Object... pares){
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        for(int i = 0; i < pares.length; i += 2) cuerpo.put((String) pares[i], pares[i + 1]);
        return cuerpo;
    }

    private void assertEstado(HttpStatus esperado, ResponseEntity<?> respuesta){
        assertEquals(esperado.value(), respuesta.getStatusCode().value(), "Cuerpo de la respuesta: " + respuesta.getBody());
    }

    private Categoria guardar(String nombre, String descripcion){
        return categoriaRepository.guardar(Categoria.crear(nombre, descripcion));
    }

    private Categoria guardarDesactivada(String nombre){
        Categoria c = Categoria.crear(nombre, null);
        c.desactivar();
        return categoriaRepository.guardar(c);
    }

    private Producto guardarProducto(UUID idCategoria, String codigo, boolean activo){
        Producto p = Producto.crear(idCategoria, Dinero.CERO, codigo, "Producto " + codigo, null, Dinero.de(new BigDecimal("20")), null);
        if(!activo) p.desactivarProducto(false);
        return productoRepository.guardar(p);
    }

    private Categoria recargar(UUID id){
        return categoriaRepository.buscarPorId(id).orElseThrow();
    }

    private ResponseEntity<String> postCrear(Object body){
        return restTester.exchange(BASE_URL, HttpMethod.POST, construirJson(body), String.class);
    }

    private <T> ResponseEntity<T> patch(String ruta, Object body, Class<T> tipo){
        return restTester.exchange(BASE_URL + ruta, HttpMethod.PATCH, (body == null) ? null : construirJson(body), tipo);
    }

    /**
     * El controller lee el filtro del CUERPO de un GET. Algunos clientes HTTP (HttpURLConnection) descartan el cuerpo de
     * un GET y el endpoint respondera 400. Si pasa, la correccion es @RequestParam(required = false) Boolean activas en
     * el controller y aqui: restTester.exchange(BASE_URL + (activas == null ? "" : "?activas={a}"), GET, null, TIPO_LISTA, activas)
     */
    private ResponseEntity<List<CategoriaResponse>> listar(Boolean activas){
        return restTester.exchange(BASE_URL, HttpMethod.GET, construirJson(json("activas", activas)), TIPO_LISTA);
    }

    private List<String> nombres(ResponseEntity<List<CategoriaResponse>> respuesta){
        return respuesta.getBody().stream().map(CategoriaResponse::nombre).toList();
    }

    // TESTS --------------------------------------------------

    //1.- Metodo crear categoria
    @Nested
    @DisplayName("POST /categorias")
    class crearCategoria{

        @Test
        @DisplayName("Crear una categoria con descripcion retorna 201, location y response, y queda guardada")
        void crear_conDescripcion_Retorna201(){

            ResponseEntity<CategoriaResponse> response = restTester.exchange(BASE_URL, HttpMethod.POST,
                construirJson(json("nombre", "Bebidas", "descripcion", "Refrescos y aguas")), CategoriaResponse.class);

            assertEstado(HttpStatus.CREATED, response);
            CategoriaResponse cuerpo = response.getBody();
            assertNotNull(cuerpo);
            String location = response.getHeaders().getFirst("Location");
            assertNotNull(location);
            assertTrue(location.endsWith("/categorias/" + cuerpo.id()), "Location: " + location);

            assertAll(
                () -> assertNotNull(cuerpo.id()),
                () -> assertEquals("Bebidas", cuerpo.nombre()),
                () -> assertEquals("Refrescos y aguas", cuerpo.descripcion()),
                () -> assertTrue(cuerpo.activo()),
                () -> assertNotNull(cuerpo.fechaCreado()),
                () -> assertEquals(cuerpo.fechaCreado(), cuerpo.fechaUltimaModificacion()), // al crear son la misma
                () -> assertTrue(categoriaRepository.buscarPorId(cuerpo.id()).isPresent()));
        }

        @Test
        @DisplayName("La descripcion es opcional: sin ella (o en blanco) queda sin descripcion")
        void crear_sinDescripcion_Retorna201(){
            ResponseEntity<CategoriaResponse> sinCampo = restTester.exchange(BASE_URL, HttpMethod.POST,
                construirJson(json("nombre", "Bebidas")), CategoriaResponse.class);
            ResponseEntity<CategoriaResponse> enBlanco = restTester.exchange(BASE_URL, HttpMethod.POST,
                construirJson(json("nombre", "Botanas", "descripcion", "   ")), CategoriaResponse.class);

            assertEstado(HttpStatus.CREATED, sinCampo);
            assertEstado(HttpStatus.CREATED, enBlanco);
            assertAll(
                () -> assertNull(sinCampo.getBody().descripcion()),
                () -> assertNull(enBlanco.getBody().descripcion()));
        }

        @Test
        @DisplayName("Nombre y descripcion se guardan sin espacios sobrantes")
        void crear_normalizaEspacios(){
            ResponseEntity<CategoriaResponse> response = restTester.exchange(BASE_URL, HttpMethod.POST,
                construirJson(json("nombre", "  Bebidas  ", "descripcion", "  Refrescos  ")), CategoriaResponse.class);

            assertEstado(HttpStatus.CREATED, response);
            assertAll(
                () -> assertEquals("Bebidas", response.getBody().nombre()),
                () -> assertEquals("Refrescos", response.getBody().descripcion()));
        }

        @Test
        @DisplayName("Nombre ausente, nulo o en blanco retorna 400 y no crea nada")
        void crear_sinNombre_Retorna400(){
            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(json("descripcion", "Sin nombre"))),
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(json("nombre", null))),
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(json("nombre", "   "))));
            assertEquals(0, categoriaJpa.count());
        }

        @Test
        @DisplayName("JSON invalido retorna 400")
        void crear_jsonInvalido_Retorna400(){
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            ResponseEntity<String> response = restTester.exchange(BASE_URL, HttpMethod.POST,
                new HttpEntity<>("{ esto no es json", headers), String.class);

            assertEstado(HttpStatus.BAD_REQUEST, response);
        }

        @Test
        @DisplayName("Reglas del dominio (nombre de 2 caracteres CATA-09, descripcion de 301 CATA-10) retornan 422 y no crean nada")
        void crear_reglaDeNegocio_Retorna422(){
            assertAll(
                () -> assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, postCrear(json("nombre", "ab"))),
                () -> assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, postCrear(json("nombre", "Bebidas", "descripcion", "a".repeat(301)))));
            assertEquals(0, categoriaJpa.count());
        }

        @Test
        @DisplayName("Nombre repetido (sin distinguir mayusculas ni espacios, incluso de una categoria desactivada) retorna 409")
        void crear_duplicada_Retorna409(){
            guardar("Bebidas", null);
            guardarDesactivada("Botanas");

            ResponseEntity<String> activa = postCrear(json("nombre", "  BEBIDAS  "));
            ResponseEntity<String> inactiva = postCrear(json("nombre", "botanas"));

            assertAll(
                () -> assertEstado(HttpStatus.CONFLICT, activa),
                () -> assertEstado(HttpStatus.CONFLICT, inactiva),
                () -> assertEquals(2, categoriaJpa.count()));
        }
    }

    //2.- GET /{id}
    @Nested
    @DisplayName("GET /categorias/{id}")
    class obtenerCategoria{

        @Test
        void existente_Retorna200(){
            Categoria c = guardar("Bebidas", "Refrescos y aguas");

            ResponseEntity<CategoriaResponse> response = restTester.getForEntity(BASE_URL + "/" + c.getId(), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(c.getId(), response.getBody().id()),
                () -> assertEquals("Bebidas", response.getBody().nombre()),
                () -> assertEquals("Refrescos y aguas", response.getBody().descripcion()),
                () -> assertTrue(response.getBody().activo()));
        }

        @Test
        @DisplayName("Una categoria desactivada tambien se puede consultar")
        void desactivada_Retorna200(){
            Categoria c = guardarDesactivada("Descontinuadas");

            ResponseEntity<CategoriaResponse> response = restTester.getForEntity(BASE_URL + "/" + c.getId(), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertFalse(response.getBody().activo());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/" + UUID.randomUUID(), String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/no-es-un-uuid", String.class));
        }
    }

    //3.- GET (listar)
    @Nested
    @DisplayName("GET /categorias")
    class listarCategorias{

        @Test
        @DisplayName("activas = true: solo las activas, ordenadas por nombre")
        void soloActivas_Ordenadas(){
            guardar("Lacteos", null);
            guardar("Bebidas", null);
            guardar("Botanas", null);
            guardarDesactivada("Descontinuadas");

            ResponseEntity<List<CategoriaResponse>> response = listar(true);

            assertEstado(HttpStatus.OK, response);
            assertEquals(List.of("Bebidas", "Botanas", "Lacteos"), nombres(response));
        }

        @Test
        @DisplayName("activas = false: solo las desactivadas")
        void soloInactivas(){
            guardar("Bebidas", null);
            guardarDesactivada("Descontinuadas");
            guardarDesactivada("Antiguas");

            ResponseEntity<List<CategoriaResponse>> response = listar(false);

            assertEstado(HttpStatus.OK, response);
            assertEquals(List.of("Antiguas", "Descontinuadas"), nombres(response));
        }

        @Test
        @DisplayName("activas = null: todas, activas e inactivas")
        void todas(){
            guardar("Bebidas", null);
            guardarDesactivada("Descontinuadas");

            ResponseEntity<List<CategoriaResponse>> response = listar(null);

            assertEstado(HttpStatus.OK, response);
            assertEquals(List.of("Bebidas", "Descontinuadas"), nombres(response).stream().sorted().toList());
        }

        @Test
        void sinCategorias_Retorna200ListaVacia(){
            ResponseEntity<List<CategoriaResponse>> response = listar(true);

            assertEstado(HttpStatus.OK, response);
            assertTrue(response.getBody().isEmpty());
        }
    }

    //4.- PATCH /{id} (actualizar)
    @Nested
    @DisplayName("PATCH /categorias/{id}")
    class actualizarCategoria{

        @Test
        @DisplayName("Cambiar el nombre retorna 200 con la categoria YA actualizada, persiste y avanza la fecha de modificacion")
        void cambiaNombre_RespondeConLoGuardado(){
            Categoria c = guardar("Bebidas", "Original");
            var fechaAntes = recargar(c.getId()).getFechaUltimaModificacion();

            ResponseEntity<CategoriaResponse> response = patch("/" + c.getId(),
                json("nombre", "  Refrescos  ", "descripcion", "Original"), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals("Refrescos", response.getBody().nombre()),
                () -> assertEquals("Refrescos", recargar(c.getId()).getNombre()),
                () -> assertEquals("Original", response.getBody().descripcion()),
                () -> assertTrue(response.getBody().fechaUltimaModificacion().isAfter(fechaAntes)));
        }

        @Test
        void cambiaDescripcion_Y_LaQuitaConNull(){
            Categoria c = guardar("Bebidas", "Original");

            ResponseEntity<CategoriaResponse> nueva = patch("/" + c.getId(),
                json("nombre", "Bebidas", "descripcion", "  Nueva descripcion  "), CategoriaResponse.class);
            ResponseEntity<CategoriaResponse> sin = patch("/" + c.getId(),
                json("nombre", "Bebidas", "descripcion", null), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, nueva);
            assertEstado(HttpStatus.OK, sin);
            assertAll(
                () -> assertEquals("Nueva descripcion", nueva.getBody().descripcion()),
                () -> assertNull(sin.getBody().descripcion()),
                () -> assertNull(recargar(c.getId()).getDescripcion()));
        }

        @Test
        @DisplayName("Enviar los mismos valores retorna 200 sin guardar: la fecha de modificacion no cambia")
        void sinCambios_NoModificaNada(){
            Categoria c = guardar("Bebidas", "Original");
            var fechaAntes = recargar(c.getId()).getFechaUltimaModificacion();

            ResponseEntity<CategoriaResponse> response = patch("/" + c.getId(),
                json("nombre", "Bebidas", "descripcion", "Original"), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(fechaAntes, response.getBody().fechaUltimaModificacion()),
                () -> assertEquals(fechaAntes, recargar(c.getId()).getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Renombrar cambiando solo las mayusculas no es conflicto con la propia categoria")
        void soloMayusculas_Retorna200(){
            Categoria c = guardar("Bebidas", null);

            ResponseEntity<CategoriaResponse> response = patch("/" + c.getId(), json("nombre", "BEBIDAS"), CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertEquals("BEBIDAS", recargar(c.getId()).getNombre());
        }

        @Test
        @DisplayName("El nombre de OTRA categoria (activa o desactivada) retorna 409 y no cambia nada")
        void nombreDeOtra_Retorna409(){
            guardar("Bebidas", null);
            guardarDesactivada("Descontinuadas");
            Categoria botanas = guardar("Botanas", null);

            ResponseEntity<String> deActiva = patch("/" + botanas.getId(), json("nombre", "bebidas"), String.class);
            ResponseEntity<String> deInactiva = patch("/" + botanas.getId(), json("nombre", " Descontinuadas "), String.class);

            assertAll(
                () -> assertEstado(HttpStatus.CONFLICT, deActiva),
                () -> assertEstado(HttpStatus.CONFLICT, deInactiva),
                () -> assertEquals("Botanas", recargar(botanas.getId()).getNombre()));
        }

        @Test
        void reglaDeNegocio_NombreCorto_Retorna422_NoCambiaNada(){
            Categoria c = guardar("Bebidas", null);

            ResponseEntity<String> response = patch("/" + c.getId(), json("nombre", "ab"), String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertEquals("Bebidas", recargar(c.getId()).getNombre());
        }

        @Test
        void descripcionDe301Caracteres_Retorna422(){
            Categoria c = guardar("Bebidas", "Original");

            ResponseEntity<String> response = patch("/" + c.getId(), json("nombre", "Bebidas", "descripcion", "a".repeat(301)), String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertEquals("Original", recargar(c.getId()).getDescripcion());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, patch("/" + UUID.randomUUID(), json("nombre", "Bebidas"), String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, patch("/no-es-un-uuid", json("nombre", "Bebidas"), String.class));
        }

        @Test
        void nombreNuloOEnBlanco_Retorna400(){
            Categoria c = guardar("Bebidas", null);

            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, patch("/" + c.getId(), json("descripcion", "Sin nombre"), String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, patch("/" + c.getId(), json("nombre", "   "), String.class)),
                () -> assertEquals("Bebidas", recargar(c.getId()).getNombre()));
        }
    }

    //5.- PATCH /desactivar/{id}
    @Nested
    @DisplayName("PATCH /categorias/desactivar/{id}")
    class desactivarCategoria{

        @Test
        void sinProductos_Retorna200_YQuedaDesactivada(){
            Categoria c = guardar("Bebidas", null);

            ResponseEntity<CategoriaResponse> response = patch("/desactivar/" + c.getId(), null, CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertFalse(response.getBody().activo()),
                () -> assertFalse(recargar(c.getId()).isActivo()),
                () -> assertTrue(nombres(listar(true)).isEmpty()));
        }

        @Test
        @DisplayName("Con productos activos no se puede desactivar: 422 y sigue activa")
        void conProductosActivos_Retorna422(){
            Categoria c = guardar("Bebidas", null);
            guardarProducto(c.getId(), "111", true);

            ResponseEntity<String> response = patch("/desactivar/" + c.getId(), null, String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertTrue(recargar(c.getId()).isActivo());
        }

        @Test
        @DisplayName("Si todos sus productos estan desactivados si se puede desactivar")
        void soloConProductosDesactivados_Retorna200(){
            Categoria c = guardar("Bebidas", null);
            guardarProducto(c.getId(), "111", false);

            ResponseEntity<CategoriaResponse> response = patch("/desactivar/" + c.getId(), null, CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertFalse(recargar(c.getId()).isActivo());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, patch("/desactivar/" + UUID.randomUUID(), null, String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, patch("/desactivar/no-es-un-uuid", null, String.class));
        }
    }

    //6.- PATCH /reactivar/{id}
    @Nested
    @DisplayName("PATCH /categorias/reactivar/{id}")
    class reactivarCategoria{

        @Test
        void desactivada_Retorna200_YQuedaActiva(){
            Categoria c = guardarDesactivada("Descontinuadas");

            ResponseEntity<CategoriaResponse> response = patch("/reactivar/" + c.getId(), null, CategoriaResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertTrue(response.getBody().activo()),
                () -> assertTrue(recargar(c.getId()).isActivo()),
                () -> assertEquals(List.of("Descontinuadas"), nombres(listar(true))));
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, patch("/reactivar/" + UUID.randomUUID(), null, String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, patch("/reactivar/no-es-un-uuid", null, String.class));
        }
    }

    // No hay pruebas de 401/403 por ahora: el controller envia un usuario y sesion temporales y los adaptadores de
    // autenticacion y permisos son permisivos. Se agregan cuando exista el BC de cuentas.
}
