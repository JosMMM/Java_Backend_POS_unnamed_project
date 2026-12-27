package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.ArrayList;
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

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.CrearProductoRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoResponse;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence.CategoriaJpaRepository;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence.ProductoJpaRepository;
import com.jmmm.pos_project.shared.application.ResultadoPagina;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

/**
 * Pruebas de integracion de ProductoController: peticion HTTP real -> servicio -> adaptador -> base de datos.
 *
 * Los PATCH necesitan un cliente HTTP que los soporte (JDK HttpClient o Apache httpclient5 en el classpath de pruebas).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class ProductoControllerTest {

    // DEPENDENCIAS -------------------------------------------

    private static final String BASE_URL = "/api/V1/productos";
    private static final ParameterizedTypeReference<ResultadoPagina<ProductoResumen>> TIPO_PAGINA =
        new ParameterizedTypeReference<>() {};

    @Autowired
    private TestRestTemplate restTester;

    // Se utiliza la interface del repoistorio de productos, no el adaptador ni la implementacion jpa
    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ProductoJpaRepository jpa; // Unicamente para utilizar deleteAll() para hacer independiente cada test

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private CategoriaJpaRepository categoriaJpa;

    @BeforeEach
    @AfterEach
    void reiniciar(){
        jpa.deleteAll();
        categoriaJpa.deleteAll();
    }

    // HELPERS ------------------------------------------------
    private <T> HttpEntity<T> construirJson(T body){

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<T>(body, headers);
    }

    private Categoria crearCategoriaEnBD(String nombre, String descripcion){
        Categoria c = Categoria.crear(nombre, descripcion);
        return categoriaRepository.guardar(c);
    }

    private Categoria crearCategoriaDesactivadaEnBD(String nombre){
        Categoria c = Categoria.crear(nombre, null);
        c.desactivar();
        return categoriaRepository.guardar(c);
    }

    private static Dinero dinero(String valor){
        return Dinero.de(new BigDecimal(valor));
    }

    /** Producto activo guardado directamente en la BD (sin pasar por el endpoint). */
    private Producto guardarProducto(UUID idCategoria, String codigo, String nombre, String descripcion,
            String precioPublico, String precioMayoreo){
        Dinero mayoreo = (precioMayoreo == null) ? null : dinero(precioMayoreo);
        return productoRepository.guardar(
            Producto.crear(idCategoria, Dinero.CERO, codigo, nombre, descripcion, dinero(precioPublico), mayoreo));
    }

    private Producto guardarProducto(String codigo, String nombre){
        return guardarProducto(null, codigo, nombre, null, "20", null);
    }

    private Producto guardarDesactivado(UUID idCategoria, String codigo, String nombre, boolean liberarCodigo){
        Producto p = Producto.crear(idCategoria, Dinero.CERO, codigo, nombre, null, dinero("20"), null);
        p.desactivarProducto(liberarCodigo);
        return productoRepository.guardar(p);
    }

    private List<String> guardarActivos(String... nombres){
        List<String> codigos = new ArrayList<>();
        for(String nombre : nombres){ guardarProducto("COD-" + nombre, nombre); codigos.add("COD-" + nombre); }
        return codigos;
    }

    private Producto recargar(UUID id){
        return productoRepository.buscarPorId(id).orElseThrow();
    }

    /** Cuerpo JSON a partir de pares clave, valor (admite null y no depende del orden de los constructores de los DTO). */
    private Map<String, Object> json(Object... pares){
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        for(int i = 0; i < pares.length; i += 2) cuerpo.put((String) pares[i], pares[i + 1]);
        return cuerpo;
    }

    private void assertEstado(HttpStatus esperado, ResponseEntity<?> respuesta){
        assertEquals(esperado.value(), respuesta.getStatusCode().value(), "Cuerpo de la respuesta: " + respuesta.getBody());
    }

    private ResponseEntity<String> postCrear(Object body){
        return restTester.exchange(BASE_URL, HttpMethod.POST, construirJson(body), String.class);
    }

    private <T> ResponseEntity<T> patch(String ruta, Object body, Class<T> tipo){
        return restTester.exchange(BASE_URL + ruta, HttpMethod.PATCH, construirJson(body), tipo);
    }

    private ResponseEntity<ResultadoPagina<ProductoResumen>> getPagina(String rutaConParametros, Object... variables){
        return restTester.exchange(BASE_URL + rutaConParametros, HttpMethod.GET, null, TIPO_PAGINA, variables);
    }

    private List<String> nombres(ResponseEntity<ResultadoPagina<ProductoResumen>> respuesta){
        return respuesta.getBody().elementos().stream().map(ProductoResumen::nombre).toList();
    }

    private Map<String, Object> detalles(String nombre, String codigo, String descripcion, UUID idCategoria, BigDecimal importe){
        return json("nuevoNombre", nombre, "nuevoCodigoBarras", codigo, "nuevaDescripcion", descripcion,
            "nuevaIdCategoria", idCategoria, "nuevoImporteRetornable", importe);
    }

    // TESTS --------------------------------------------------

    //1.- Metodo crear producto:
    @Nested
    @DisplayName("POST /productos")
    class crearProducto{
        // Happy paths (casos de exito)
        @Test
        @DisplayName("Crear un producto sin campos opcionales (categoria, importe retornable, descripcion, precio mayoreo), retorna 201, location y response")
        void crear_sinCategoria_Retorna201(){

            //Construir peticion
            CrearProductoRequest request = new CrearProductoRequest(null,
                BigDecimal.valueOf(0), "111",
                "Refresco generico 600ml", null, 
                BigDecimal.valueOf(20), BigDecimal.valueOf(0));
            
            //Ejecucion de endpoint
            ResponseEntity<ProductoResponse> response = restTester.exchange(BASE_URL, HttpMethod.POST, 
                construirJson(request), ProductoResponse.class);

            //Validar codigo de respuesta y location
            assertEquals(HttpStatus.CREATED, response.getStatusCode()); // Se comprueba que la respuesta es un codigo 201
            String location = response.getHeaders().getFirst("Location"); // Se obtiene la localizacion del requsto a partir del header del response
            assertNotNull(location); assertTrue(location.contains("productos/")); // Se comprueba que la location corresponse a la entidad Producto

            // validar que el producto se creo tal y como deberia
            assertNotNull(response.getBody()); // Existe un cuerpo de respuesta con informacion del producto
            assertNotNull(response.getBody().idProducto()); // Se asigno una id
            assertNull(response.getBody().idCategoria()); // No se asigno una categoria
            assertTrue(response.getBody().activo());
            assertEquals(0, new BigDecimal(0).compareTo(response.getBody().importeRetornable()));
            assertEquals("111", response.getBody().codigoBarras());
            assertEquals("Refresco generico 600ml", response.getBody().nombre());
            assertEquals("", response.getBody().descripcion());
            assertEquals(0, new BigDecimal(20).compareTo(response.getBody().precioPublico())); // Si los BigDecimal son iguales el compareTo dara 0
            assertEquals(0, new BigDecimal(0).compareTo(response.getBody().precioMayoreo()));
            // Por el momento aun no se puede agregar o eliminar imagenes, no se toma en cuenta para estos tests
            assertNotNull(response.getBody().fechaCreado());
            assertNotNull(response.getBody().fechaUltimaModificacion());
            assertEquals(response.getBody().fechaCreado(), response.getBody().fechaUltimaModificacion()); // Al momento de crear un producto la fecha de creado y ultima modificacion son la misma
            // Comprobar que realmente existe en la BD
            assertTrue(productoRepository.buscarPorId(response.getBody().idProducto()).isPresent());
        }

        @Test
        @DisplayName("Crear un producto con todos los campos opcionales llenos, retorna 201, location y response")
        void crear_conTodosLosCampos_Retorna201(){

            // Crear una categoria primero
            UUID categoriaId = crearCategoriaEnBD("Bebidas", "").getId();

            CrearProductoRequest request = new CrearProductoRequest(categoriaId,
                BigDecimal.valueOf(10), "111",
                "Refresco generico 600ml", "Refresco", 
                BigDecimal.valueOf(20), BigDecimal.valueOf(15));
            
            ResponseEntity<ProductoResponse> response = restTester.exchange(BASE_URL, HttpMethod.POST, 
                construirJson(request), ProductoResponse.class);

            assertEquals(HttpStatus.CREATED, response.getStatusCode()); // Se comprueba que la respuesta es un codigo 201
            String location = response.getHeaders().getFirst("Location"); // Se obtiene la localizacion del requsto a partir del header del response
            assertNotNull(location); assertTrue(location.contains("productos/")); // Se comprueba que la location corresponse a la entidad Producto

            assertNotNull(response.getBody());
            assertNotNull(response.getBody().idProducto()); 
            assertEquals(categoriaId, response.getBody().idCategoria());; // Tiene una categoria (id)
            assertTrue(response.getBody().activo());
            assertEquals(0, new BigDecimal(10).compareTo(response.getBody().importeRetornable())); // Tiene importe
            assertEquals("111", response.getBody().codigoBarras());
            assertEquals("Refresco generico 600ml", response.getBody().nombre());
            assertEquals("Refresco", response.getBody().descripcion()); // Tiene descripcion
            assertEquals(0, new BigDecimal(20).compareTo(response.getBody().precioPublico()));
            assertEquals(0, new BigDecimal(15).compareTo(response.getBody().precioMayoreo())); // Tiene precio mayoreo
            assertNotNull(response.getBody().fechaCreado());
            assertNotNull(response.getBody().fechaUltimaModificacion());
            assertEquals(response.getBody().fechaCreado(), response.getBody().fechaUltimaModificacion());

            assertTrue(productoRepository.buscarPorId(response.getBody().idProducto()).isPresent());
        }

        // Errores ----------------------------------------------------------------------------
        private CrearProductoRequest request(String codigo, String nombre){
            return new CrearProductoRequest(null, BigDecimal.ZERO, codigo, nombre, null, BigDecimal.valueOf(20), null);
        }

        @Test
        @DisplayName("Campos obligatorios ausentes, en blanco o precios negativos retornan 400 y no crean nada")
        void crear_camposInvalidos_Retorna400(){
            Map<String, Object> sinNombre = json("importeRetornable", 0, "codigoBarras", "222", "precioPublico", 20);
            Map<String, Object> codigoEnBlanco = json("importeRetornable", 0, "codigoBarras", "   ", "nombre", "Un producto", "precioPublico", 20);
            Map<String, Object> sinPrecio = json("importeRetornable", 0, "codigoBarras", "222", "nombre", "Un producto");
            Map<String, Object> precioNegativo = json("importeRetornable", 0, "codigoBarras", "222", "nombre", "Un producto", "precioPublico", -5);

            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(sinNombre)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(codigoEnBlanco)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(sinPrecio)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(precioNegativo)));
            assertFalse(productoRepository.existeCodigoBarras("222"));
        }

        @Test
        @DisplayName("UUID de categoria mal formado (GENE-01) o JSON invalido retornan 400")
        void crear_formatoInvalido_Retorna400(){
            Map<String, Object> uuidMalo = json("idCategoria", "no-es-un-uuid", "importeRetornable", 0,
                "codigoBarras", "222", "nombre", "Un producto", "precioPublico", 20);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            ResponseEntity<String> jsonRoto = restTester.exchange(BASE_URL, HttpMethod.POST,
                new HttpEntity<>("{ esto no es json", headers), String.class);

            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, postCrear(uuidMalo)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, jsonRoto));
        }

        @Test
        @DisplayName("Una regla de negocio del dominio (nombre de 2 caracteres, CATA-01) retorna 422 y no crea nada")
        void crear_reglaDeNegocio_Retorna422(){
            ResponseEntity<String> response = postCrear(request("333", "ab"));

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertFalse(productoRepository.existeCodigoBarras("333"));
        }

        @Test
        @DisplayName("Nombre o codigo ya registrados (aunque cambien mayusculas o espacios) retornan 409 y no crean nada")
        void crear_duplicados_Retorna409(){
            guardarProducto("111", "Refresco generico 600ml");

            ResponseEntity<String> porNombre = postCrear(request("222", "  REFRESCO GENERICO 600ML  "));
            ResponseEntity<String> porCodigo = postCrear(request("  111  ", "Otro nombre distinto"));

            assertAll(
                () -> assertEstado(HttpStatus.CONFLICT, porNombre),
                () -> assertEstado(HttpStatus.CONFLICT, porCodigo));
            assertFalse(productoRepository.existeCodigoBarras("222"));
            assertFalse(productoRepository.existePorNombre("Otro nombre distinto"));
        }

        @Test
        @DisplayName("Categoria inexistente retorna 404; categoria desactivada retorna 422")
        void crear_categoriaInvalida(){
            UUID desactivada = crearCategoriaDesactivadaEnBD("Descontinuadas").getId();

            ResponseEntity<String> inexistente = postCrear(new CrearProductoRequest(UUID.randomUUID(), BigDecimal.ZERO,
                "222", "Un producto", null, BigDecimal.valueOf(20), null));
            ResponseEntity<String> inactiva = postCrear(new CrearProductoRequest(desactivada, BigDecimal.ZERO,
                "333", "Otro producto", null, BigDecimal.valueOf(20), null));

            assertAll(
                () -> assertEstado(HttpStatus.NOT_FOUND, inexistente),
                () -> assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, inactiva));
            assertFalse(productoRepository.existeCodigoBarras("222"));
            assertFalse(productoRepository.existeCodigoBarras("333"));
        }
    }

    //2.- GET /id/{id}
    @Nested
    @DisplayName("GET /productos/id/{id}")
    class obtenerPorId{

        @Test
        void existente_Retorna200ConTodosLosDatos(){
            UUID categoria = crearCategoriaEnBD("Bebidas", null).getId();
            Producto p = guardarProducto(categoria, "111", "Refresco generico 600ml", "Refresco", "20", "15");

            ResponseEntity<ProductoResponse> response = restTester.getForEntity(BASE_URL + "/id/" + p.getId(), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            ProductoResponse cuerpo = response.getBody();
            assertAll(
                () -> assertEquals(p.getId(), cuerpo.idProducto()),
                () -> assertEquals(categoria, cuerpo.idCategoria()),
                () -> assertTrue(cuerpo.activo()),
                () -> assertEquals("111", cuerpo.codigoBarras()),
                () -> assertEquals("Refresco generico 600ml", cuerpo.nombre()),
                () -> assertEquals("Refresco", cuerpo.descripcion()),
                () -> assertEquals(0, new BigDecimal(20).compareTo(cuerpo.precioPublico())),
                () -> assertEquals(0, new BigDecimal(15).compareTo(cuerpo.precioMayoreo())));
        }

        @Test
        @DisplayName("Un producto desactivado tambien se puede consultar por id (la consulta por codigo de barras si lo oculta)")
        void desactivado_Retorna200(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            ResponseEntity<ProductoResponse> response = restTester.getForEntity(BASE_URL + "/id/" + p.getId(), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertFalse(response.getBody().activo());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/id/" + UUID.randomUUID(), String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/id/no-es-un-uuid", String.class));
        }
    }

    //3.- GET /codigo-de-barras/{codigo}
    @Nested
    @DisplayName("GET /productos/codigo-de-barras/{codigo}")
    class obtenerPorCodigoBarras{

        @Test
        void activo_Retorna200(){
            Producto p = guardarProducto("7501055300075", "Refresco generico");

            ResponseEntity<ProductoResponse> response = restTester.getForEntity(BASE_URL + "/codigo-de-barras/7501055300075", ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertEquals(p.getId(), response.getBody().idProducto());
        }

        @Test
        @DisplayName("El codigo se recorta antes de buscar (el escaner puede agregar espacios)")
        void conEspacios_Retorna200(){
            Producto p = guardarProducto("7501055300075", "Refresco generico");

            ResponseEntity<ProductoResponse> response = restTester.getForEntity(BASE_URL + "/codigo-de-barras/{codigo}",
                ProductoResponse.class, "  7501055300075  ");

            assertEstado(HttpStatus.OK, response);
            assertEquals(p.getId(), response.getBody().idProducto());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/codigo-de-barras/999", String.class));
        }

        @Test
        @DisplayName("Un producto desactivado conserva su codigo pero no se encuentra al escanear (404)")
        void desactivado_Retorna404(){
            guardarDesactivado(null, "111", "Refresco generico", false);

            assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/codigo-de-barras/111", String.class));
        }
    }

    //4.- GET /todos (productos activos, paginado)
    @Nested
    @DisplayName("GET /productos/todos")
    class paginaDeProductos{

        @Test
        @DisplayName("Pagina con los metadatos correctos, ordenada por nombre y solo con productos activos")
        void paginas_MetadatosOrdenYSoloActivos(){
            guardarActivos("Elote", "Agua", "Dulce", "Boing", "Coca");
            guardarDesactivado(null, "COD-Zeta", "Zeta inactivo", false);

            ResponseEntity<ResultadoPagina<ProductoResumen>> primera = getPagina("/todos?page={p}&size={s}", 0, 2);
            ResponseEntity<ResultadoPagina<ProductoResumen>> ultima = getPagina("/todos?page={p}&size={s}", 2, 2);

            assertEstado(HttpStatus.OK, primera);
            assertAll(
                () -> assertEquals(List.of("Agua", "Boing"), nombres(primera)),
                () -> assertEquals(0, primera.getBody().pagina()),
                () -> assertEquals(2, primera.getBody().tamano()),
                () -> assertEquals(5, primera.getBody().totalElementos()),   // los inactivos no cuentan
                () -> assertEquals(3, primera.getBody().totalPaginas()),
                () -> assertEquals(List.of("Elote"), nombres(ultima)));
        }

        @Test
        @DisplayName("Sin parametros usa la pagina 0 y el tamano por defecto del controller (3)")
        void sinParametros_UsaValoresPorDefecto(){
            guardarActivos("Agua", "Boing", "Coca", "Dulce", "Elote");

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos");

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(3, response.getBody().elementos().size()),
                () -> assertEquals(3, response.getBody().tamano()),
                () -> assertEquals(5, response.getBody().totalElementos()));
        }

        @Test
        void sinProductos_Retorna200Vacia(){
            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos");

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertTrue(response.getBody().elementos().isEmpty()),
                () -> assertEquals(0, response.getBody().totalElementos()),
                () -> assertEquals(0, response.getBody().totalPaginas()));
        }

        @Test
        @DisplayName("Una pagina fuera de rango es valida y viene vacia")
        void paginaFueraDeRango_Retorna200Vacia(){
            guardarActivos("Agua", "Boing");

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos?page={p}&size={s}", 9, 2);

            assertEstado(HttpStatus.OK, response);
            assertAll(() -> assertTrue(response.getBody().elementos().isEmpty()), () -> assertEquals(2, response.getBody().totalElementos()));
        }

        @Test
        @DisplayName("page negativa, size 0 o size mayor al maximo (1000) retornan 400")
        void parametrosInvalidos_Retorna400(){
            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/todos?page=-1", String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/todos?size=0", String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/todos?size=1001", String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/todos?page=abc", String.class)));
        }
    }

    //5.- GET /todos-por-categoria/{id}
    @Nested
    @DisplayName("GET /productos/todos-por-categoria/{id}")
    class paginaPorCategoria{

        @Test
        @DisplayName("Solo productos activos de esa categoria")
        void soloActivosDeLaCategoria(){
            UUID bebidas = crearCategoriaEnBD("Bebidas", null).getId();
            UUID botanas = crearCategoriaEnBD("Botanas", null).getId();
            guardarProducto(bebidas, "1", "Agua", null, "10", null);
            guardarProducto(bebidas, "2", "Boing", null, "12", null);
            guardarDesactivado(bebidas, "3", "Coca inactiva", false);
            guardarProducto(botanas, "4", "Papas", null, "15", null);

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-categoria/" + bebidas);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(List.of("Agua", "Boing"), nombres(response)),
                () -> assertEquals(2, response.getBody().totalElementos()));
        }

        @Test
        void paginacion(){
            UUID bebidas = crearCategoriaEnBD("Bebidas", null).getId();
            for(String n : List.of("Agua", "Boing", "Coca")) guardarProducto(bebidas, "COD-" + n, n, null, "10", null);

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-categoria/" + bebidas + "?page=1&size=2");

            assertEstado(HttpStatus.OK, response);
            assertAll(() -> assertEquals(List.of("Coca"), nombres(response)), () -> assertEquals(2, response.getBody().totalPaginas()));
        }

        @Test
        void categoriaSinProductos_Retorna200Vacia(){
            UUID vacia = crearCategoriaEnBD("Vacia", null).getId();

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-categoria/" + vacia);

            assertEstado(HttpStatus.OK, response);
            assertTrue(response.getBody().elementos().isEmpty());
        }

        @Test
        void categoriaInexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/todos-por-categoria/" + UUID.randomUUID(), String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, restTester.getForEntity(BASE_URL + "/todos-por-categoria/abc", String.class));
        }
    }

    //6.- GET /todos-por-nombre/{nombre}
    @Nested
    @DisplayName("GET /productos/todos-por-nombre/{nombre}")
    class paginaPorNombre{

        @Test
        @DisplayName("Busca por texto contenido sin distinguir mayusculas y solo entre activos")
        void contieneTexto_SinDistinguirMayusculas_SoloActivos(){
            guardarProducto("1", "Refresco generico 600ml");
            guardarProducto("2", "Super REFRESCO cola");
            guardarProducto("3", "Agua natural");
            guardarDesactivado(null, "4", "Refresco viejo", false);

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-nombre/refresco");

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(List.of("Refresco generico 600ml", "Super REFRESCO cola"), nombres(response)),
                () -> assertEquals(2, response.getBody().totalElementos()));
        }

        @Test
        void sinCoincidencias_Retorna200Vacia(){
            guardarProducto("1", "Agua natural");

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-nombre/zzzz");

            assertEstado(HttpStatus.OK, response);
            assertAll(() -> assertTrue(response.getBody().elementos().isEmpty()), () -> assertEquals(0, response.getBody().totalElementos()));
        }

        @Test
        void paginacion(){
            guardarActivos("Refresco A", "Refresco B", "Refresco C");

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-nombre/refresco?page=1&size=2");

            assertEstado(HttpStatus.OK, response);
            assertAll(() -> assertEquals(List.of("Refresco C"), nombres(response)), () -> assertEquals(3, response.getBody().totalElementos()));
        }

        @Test
        @DisplayName("Un texto en blanco no filtra: devuelve una pagina de productos activos")
        void textoEnBlanco_DevuelveActivos(){
            guardarProducto("1", "Agua natural");
            guardarDesactivado(null, "2", "Inactivo", false);

            ResponseEntity<ResultadoPagina<ProductoResumen>> response = getPagina("/todos-por-nombre/{nombre}", " ");

            assertEstado(HttpStatus.OK, response);
            assertEquals(List.of("Agua natural"), nombres(response));
        }
    }

    //7.- PATCH /{id}  (actualizar detalles)
    @Nested
    @DisplayName("PATCH /productos/{id}")
    class actualizarDetalles{

        @Test
        @DisplayName("Cambiar el nombre retorna 200 con el producto YA actualizado, persiste y avanza la fecha de modificacion")
        void cambiaNombre_RespondeConLoGuardado(){
            Producto p = guardarProducto(null, "111", "Refresco generico", "Original", "20", null);
            var fechaAntes = recargar(p.getId()).getFechaUltimaModificacion();

            ResponseEntity<ProductoResponse> response = patch("/" + p.getId(),
                detalles("Refresco de naranja", "111", "Original", null, null), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals("Refresco de naranja", response.getBody().nombre()),   // regresion: antes devolvia el nombre viejo
                () -> assertEquals("Refresco de naranja", recargar(p.getId()).getNombre()),
                () -> assertTrue(response.getBody().fechaUltimaModificacion().isAfter(fechaAntes)),
                () -> assertEquals("111", response.getBody().codigoBarras()),
                () -> assertEquals("Original", response.getBody().descripcion()));
        }

        @Test
        void cambiaTodosLosCampos(){
            UUID cat1 = crearCategoriaEnBD("Bebidas", null).getId();
            UUID cat2 = crearCategoriaEnBD("Botanas", null).getId();
            Producto p = guardarProducto(cat1, "111", "Refresco generico", "Original", "20", null);

            ResponseEntity<ProductoResponse> response = patch("/" + p.getId(),
                detalles("  Papas fritas  ", "  222  ", "  Con sal  ", cat2, new BigDecimal("5.00")), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            Producto guardado = recargar(p.getId());
            assertAll(
                () -> assertEquals("Papas fritas", response.getBody().nombre()),
                () -> assertEquals("222", response.getBody().codigoBarras()),
                () -> assertEquals("Con sal", response.getBody().descripcion()),
                () -> assertEquals(cat2, response.getBody().idCategoria()),
                () -> assertEquals(0, new BigDecimal("5").compareTo(response.getBody().importeRetornable())),
                () -> assertEquals("Papas fritas", guardado.getNombre()),
                () -> assertEquals("222", guardado.getCodigoBarras()),
                () -> assertEquals(cat2, guardado.getIdCategoria()));
        }

        @Test
        @DisplayName("Enviar los mismos valores retorna 200 sin guardar: la fecha de modificacion no cambia")
        void sinCambios_NoModificaNada(){
            Producto p = guardarProducto(null, "111", "Refresco generico", "Original", "20", null);
            var fechaAntes = recargar(p.getId()).getFechaUltimaModificacion();

            ResponseEntity<ProductoResponse> response = patch("/" + p.getId(),
                detalles("Refresco generico", "111", "Original", null, null), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(fechaAntes, response.getBody().fechaUltimaModificacion()),
                () -> assertEquals(fechaAntes, recargar(p.getId()).getFechaUltimaModificacion()));
        }

        @Test
        @DisplayName("Descripcion nula la borra (queda vacia) y categoria nula la quita")
        void nulos_BorranDescripcionYCategoria(){
            UUID cat = crearCategoriaEnBD("Bebidas", null).getId();
            Producto p = guardarProducto(cat, "111", "Refresco generico", "Original", "20", null);

            ResponseEntity<ProductoResponse> response = patch("/" + p.getId(),
                detalles("Refresco generico", "111", null, null, null), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals("", response.getBody().descripcion()),
                () -> assertNull(response.getBody().idCategoria()),
                () -> assertNull(recargar(p.getId()).getIdCategoria()));
        }

        @Test
        @DisplayName("Renombrar cambiando solo mayusculas no es conflicto con el propio producto")
        void soloMayusculas_Retorna200(){
            Producto p = guardarProducto(null, "111", "Refresco generico", null, "20", null);

            ResponseEntity<ProductoResponse> response = patch("/" + p.getId(),
                detalles("REFRESCO GENERICO", "111", null, null, null), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertEquals("REFRESCO GENERICO", recargar(p.getId()).getNombre());
        }

        @Test
        @DisplayName("Nombre o codigo de OTRO producto retornan 409 y el producto no cambia")
        void duplicadosDeOtro_Retorna409(){
            guardarProducto("111", "Refresco A");
            Producto b = guardarProducto("222", "Refresco B");

            ResponseEntity<String> porNombre = patch("/" + b.getId(), detalles("refresco a", "222", null, null, null), String.class);
            ResponseEntity<String> porCodigo = patch("/" + b.getId(), detalles("Refresco B", "111", null, null, null), String.class);

            assertAll(
                () -> assertEstado(HttpStatus.CONFLICT, porNombre),
                () -> assertEstado(HttpStatus.CONFLICT, porCodigo),
                () -> assertEquals("Refresco B", recargar(b.getId()).getNombre()),
                () -> assertEquals("222", recargar(b.getId()).getCodigoBarras()));
        }

        @Test
        void regla_NombreMuyCorto_Retorna422_NoCambiaNada(){
            Producto p = guardarProducto("111", "Refresco generico");

            ResponseEntity<String> response = patch("/" + p.getId(), detalles("ab", "111", null, null, null), String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertEquals("Refresco generico", recargar(p.getId()).getNombre());
        }

        @Test
        void categoria_Inexistente404_Desactivada422(){
            Producto p = guardarProducto("111", "Refresco generico");
            UUID desactivada = crearCategoriaDesactivadaEnBD("Descontinuadas").getId();

            ResponseEntity<String> inexistente = patch("/" + p.getId(),
                detalles("Refresco generico", "111", null, UUID.randomUUID(), null), String.class);
            ResponseEntity<String> inactiva = patch("/" + p.getId(),
                detalles("Refresco generico", "111", null, desactivada, null), String.class);

            assertAll(
                () -> assertEstado(HttpStatus.NOT_FOUND, inexistente),
                () -> assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, inactiva),
                () -> assertNull(recargar(p.getId()).getIdCategoria()));
        }

        @Test
        void productoInexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, patch("/" + UUID.randomUUID(),
                detalles("Refresco generico", "111", null, null, null), String.class));
        }

        @Test
        @DisplayName("Un producto desactivado no se edita: 409")
        void productoDesactivado_Retorna409(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            assertEstado(HttpStatus.CONFLICT, patch("/" + p.getId(),
                detalles("Otro nombre", "111", null, null, null), String.class));
        }

        @Test
        void idMalFormado_Retorna400(){
            assertEstado(HttpStatus.BAD_REQUEST, patch("/no-es-un-uuid",
                detalles("Refresco generico", "111", null, null, null), String.class));
        }

        @Test
        void nombreOCodigoEnBlanco_Retorna400(){
            Producto p = guardarProducto("111", "Refresco generico");

            assertAll(
                () -> assertEstado(HttpStatus.BAD_REQUEST, patch("/" + p.getId(), detalles(null, "111", null, null, null), String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, patch("/" + p.getId(), detalles("   ", "111", null, null, null), String.class)),
                () -> assertEstado(HttpStatus.BAD_REQUEST, patch("/" + p.getId(), detalles("Refresco generico", null, null, null, null), String.class)));
        }
    }

    //8.- PATCH actualizar-precios/{id}
    @Nested
    @DisplayName("PATCH /productos/actualizar-precios/{id}")
    class actualizarPrecios{

        private ResponseEntity<ProductoResponse> precios(UUID id, Object publico, Object mayoreo){
            return patch("/actualizar-precios/" + id, json("precioPublico", publico, "precioMayoreo", mayoreo), ProductoResponse.class);
        }

        @Test
        void cambiaAmbosPrecios(){
            Producto p = guardarProducto(null, "111", "Refresco generico", null, "20", "15");

            ResponseEntity<ProductoResponse> response = precios(p.getId(), new BigDecimal("30.50"), new BigDecimal("25"));

            assertEstado(HttpStatus.OK, response);
            Producto guardado = recargar(p.getId());
            assertAll(
                () -> assertEquals(0, new BigDecimal("30.50").compareTo(response.getBody().precioPublico())),
                () -> assertEquals(0, new BigDecimal("25").compareTo(response.getBody().precioMayoreo())),
                () -> assertEquals(dinero("30.50"), guardado.getPrecioPublico()),
                () -> assertEquals(dinero("25"), guardado.getPrecioMayoreo()));
        }

        @Test
        @DisplayName("Mayoreo nulo lo quita (queda en 0) sin tocar el precio publico")
        void mayoreoNulo_LoQuita(){
            Producto p = guardarProducto(null, "111", "Refresco generico", null, "20", "15");

            ResponseEntity<ProductoResponse> response = precios(p.getId(), new BigDecimal("20"), null);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertEquals(0, BigDecimal.ZERO.compareTo(response.getBody().precioMayoreo())),
                () -> assertEquals(Dinero.CERO, recargar(p.getId()).getPrecioMayoreo()),
                () -> assertEquals(dinero("20"), recargar(p.getId()).getPrecioPublico()));
        }

        @Test
        @DisplayName("Los mismos precios retornan 200 sin guardar: la fecha no cambia")
        void sinCambios_NoModificaNada(){
            Producto p = guardarProducto(null, "111", "Refresco generico", null, "20", "15");
            var fechaAntes = recargar(p.getId()).getFechaUltimaModificacion();

            ResponseEntity<ProductoResponse> response = precios(p.getId(), new BigDecimal("20"), new BigDecimal("15"));

            assertEstado(HttpStatus.OK, response);
            assertEquals(fechaAntes, response.getBody().fechaUltimaModificacion());
            assertEquals(fechaAntes, recargar(p.getId()).getFechaUltimaModificacion());
        }

        @Test
        @DisplayName("Precios invalidos retornan error de cliente (400 por validacion o 422 por CATA-03) y no cambian nada")
        void preciosInvalidos_NoCambianNada(){
            Producto p = guardarProducto(null, "111", "Refresco generico", null, "20", "15");

            ResponseEntity<String> publicoCero = patch("/actualizar-precios/" + p.getId(), json("precioPublico", 0, "precioMayoreo", 15), String.class);
            ResponseEntity<String> publicoNegativo = patch("/actualizar-precios/" + p.getId(), json("precioPublico", -5, "precioMayoreo", 15), String.class);
            ResponseEntity<String> mayoreoNegativo = patch("/actualizar-precios/" + p.getId(), json("precioPublico", 20, "precioMayoreo", -1), String.class);

            assertAll(
                () -> assertTrue(publicoCero.getStatusCode().is4xxClientError(), "0 -> " + publicoCero.getStatusCode()),
                () -> assertTrue(publicoNegativo.getStatusCode().is4xxClientError(), "-5 -> " + publicoNegativo.getStatusCode()),
                () -> assertTrue(mayoreoNegativo.getStatusCode().is4xxClientError(), "mayoreo -1 -> " + mayoreoNegativo.getStatusCode()),
                () -> assertEquals(dinero("20"), recargar(p.getId()).getPrecioPublico()),
                () -> assertEquals(dinero("15"), recargar(p.getId()).getPrecioMayoreo()));
        }

        @Test
        void sinPrecioPublico_Retorna400(){
            Producto p = guardarProducto("111", "Refresco generico");

            assertEstado(HttpStatus.BAD_REQUEST, patch("/actualizar-precios/" + p.getId(), json("precioMayoreo", 15), String.class));
        }

        @Test
        void productoInexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, patch("/actualizar-precios/" + UUID.randomUUID(),
                json("precioPublico", 20, "precioMayoreo", 15), String.class));
        }
    }

    //9.- PATCH desactivar/{id}
    @Nested
    @DisplayName("PATCH /productos/desactivar/{id}")
    class desactivar{

        private <T> ResponseEntity<T> desactivar(UUID id, boolean liberar, Class<T> tipo){
            return patch("/desactivar/" + id, json("liberarCodigoBarras", liberar), tipo);
        }

        @Test
        @DisplayName("Desactiva conservando el codigo: 200, deja de aparecer al escanear y en los listados activos")
        void conservandoCodigo(){
            Producto p = guardarProducto("111", "Refresco generico");

            ResponseEntity<ProductoResponse> response = desactivar(p.getId(), false, ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertFalse(response.getBody().activo()),
                () -> assertEquals("111", response.getBody().codigoBarras()),
                () -> assertFalse(recargar(p.getId()).isActivo()),
                () -> assertEstado(HttpStatus.NOT_FOUND, restTester.getForEntity(BASE_URL + "/codigo-de-barras/111", String.class)),
                () -> assertTrue(getPagina("/todos").getBody().elementos().isEmpty()));
        }

        @Test
        @DisplayName("Desactivar producto con codigo de barras liberado permite que se pueda reutilizar en un producto nuevo")
        void liberandoCodigo_YElCodigoSePuedeReutilizar(){
            Producto p = guardarProducto("111", "Refresco generico");

            ResponseEntity<ProductoResponse> response = desactivar(p.getId(), true, ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertFalse(response.getBody().activo()),
                () -> assertNull(response.getBody().codigoBarras()),
                () -> assertNull(recargar(p.getId()).getCodigoBarras()));

            // El codigo liberado ya lo puede usar otro producto
            ResponseEntity<String> nuevo = postCrear(new CrearProductoRequest(null, BigDecimal.ZERO, "111", "Producto nuevo", null, BigDecimal.valueOf(20), null));
            assertEstado(HttpStatus.CREATED, nuevo);
        }

        @Test
        void yaDesactivado_Retorna409(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            assertEstado(HttpStatus.CONFLICT, desactivar(p.getId(), false, String.class));
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, desactivar(UUID.randomUUID(), false, String.class));
        }
    }

    //10.- PATCH reactivar/{id}
    @Nested
    @DisplayName("PATCH /productos/reactivar/{id}")
    class reactivar{

        private <T> ResponseEntity<T> reactivar(UUID id, String nuevoCodigo, Class<T> tipo){
            return patch("/reactivar/" + id, json("nuevoCodigoBarras", nuevoCodigo), tipo);
        }

        @Test
        void conservandoSuCodigo_Retorna200(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            ResponseEntity<ProductoResponse> response = reactivar(p.getId(), null, ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertTrue(response.getBody().activo()),
                () -> assertEquals("111", response.getBody().codigoBarras()),
                () -> assertTrue(recargar(p.getId()).isActivo()));
        }

        @Test
        @DisplayName("Cuando se libera el codigo de barras este queda como null, el servicio al comprobar si no existe otro producto" +
        "con el mismo codigo no lanza una exception por los productos que tienen codigo de barras = null")
        void conservandoSuCodigo_ConOtroProductoConCodigoLiberado_Retorna200(){
            guardarDesactivado(null, "999", "Otro producto", true); 
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            ResponseEntity<ProductoResponse> response = reactivar(p.getId(), null, ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
        }

        @Test
        @DisplayName("Con el codigo liberado se asigna uno nuevo (sin espacios sobrantes)")
        void conCodigoLiberado_AsignaElNuevo(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", true);

            ResponseEntity<ProductoResponse> response = reactivar(p.getId(), "  222  ", ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertTrue(response.getBody().activo()),
                () -> assertEquals("222", response.getBody().codigoBarras()),
                () -> assertEquals("222", recargar(p.getId()).getCodigoBarras()));
        }

        @Test
        @DisplayName("Con el codigo liberado y sin nuevo codigo: 422 (CATA-08) y sigue desactivado")
        void conCodigoLiberado_SinNuevoCodigo_Retorna422(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", true);

            ResponseEntity<String> response = reactivar(p.getId(), null, String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertFalse(recargar(p.getId()).isActivo());
        }

        @Test
        void nuevoCodigoYaUsadoPorOtro_Retorna409_SigueDesactivado(){
            guardarProducto("222", "Otro producto");
            Producto p = guardarDesactivado(null, "111", "Refresco generico", true);

            ResponseEntity<String> response = reactivar(p.getId(), "222", String.class);

            assertEstado(HttpStatus.CONFLICT, response);
            assertFalse(recargar(p.getId()).isActivo());
        }

        @Test
        void nuevoCodigoDuplicadoConEspacios_Retorna409(){
            guardarProducto("222", "Otro producto");
            Producto p = guardarDesactivado(null, "111", "Refresco generico", true);

            assertEstado(HttpStatus.CONFLICT, reactivar(p.getId(), "  222  ", String.class));
        }

        @Test
        @DisplayName("No se reactiva un producto cuya categoria esta desactivada: 422 y sigue desactivado")
        void categoriaDesactivada_Retorna422(){
            Categoria cat = crearCategoriaEnBD("Bebidas", null);
            Producto p = guardarDesactivado(cat.getId(), "111", "Refresco generico", false);
            cat.desactivar();
            categoriaRepository.guardar(cat);

            ResponseEntity<String> response = reactivar(p.getId(), null, String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertFalse(recargar(p.getId()).isActivo());
        }

        @Test
        void yaActivo_Retorna409(){
            Producto p = guardarProducto("111", "Refresco generico");

            assertEstado(HttpStatus.CONFLICT, reactivar(p.getId(), null, String.class));
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, reactivar(UUID.randomUUID(), null, String.class));
        }
    }

    //11.- POST /liberar-codigo-de-barras/{id}
    @Nested
    @DisplayName("POST /productos/liberar-codigo-de-barras/{id}")
    class liberarCodigoBarras{

        private <T> ResponseEntity<T> liberar(UUID id, Class<T> tipo){
            return restTester.postForEntity(BASE_URL + "/liberar-codigo-de-barras/" + id, null, tipo);
        }

        @Test
        void productoDesactivado_LiberaElCodigo(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", false);

            ResponseEntity<ProductoResponse> response = liberar(p.getId(), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertAll(
                () -> assertNull(response.getBody().codigoBarras()),
                () -> assertNull(recargar(p.getId()).getCodigoBarras()),
                () -> assertFalse(productoRepository.existeCodigoBarras("111")));
        }

        @Test
        @DisplayName("Si el codigo ya estaba liberado no hay nada que hacer: 200 sin cambios")
        void yaLiberado_Retorna200SinCambios(){
            Producto p = guardarDesactivado(null, "111", "Refresco generico", true);
            var fechaAntes = recargar(p.getId()).getFechaUltimaModificacion();

            ResponseEntity<ProductoResponse> response = liberar(p.getId(), ProductoResponse.class);

            assertEstado(HttpStatus.OK, response);
            assertEquals(fechaAntes, recargar(p.getId()).getFechaUltimaModificacion());
        }

        @Test
        @DisplayName("No se libera el codigo de un producto activo: 422 y conserva su codigo")
        void productoActivo_Retorna422(){
            Producto p = guardarProducto("111", "Refresco generico");

            ResponseEntity<String> response = liberar(p.getId(), String.class);

            assertEstado(HttpStatus.UNPROCESSABLE_CONTENT, response);
            assertEquals("111", recargar(p.getId()).getCodigoBarras());
        }

        @Test
        void inexistente_Retorna404(){
            assertEstado(HttpStatus.NOT_FOUND, liberar(UUID.randomUUID(), String.class));
        }
    }

    // No hay pruebas de 401/403 por ahora: el controller envia un usuario y sesion temporales y los adaptadores de
    // autenticacion y permisos son permisivos. Se agregan cuando exista el BC de cuentas.
}
