package com.jmmm.pos_project.catalogo.application.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.application.port.in.ConsultarCategoriasQuery;
import com.jmmm.pos_project.catalogo.application.port.in.GestionarCategoriasUseCase;
import com.jmmm.pos_project.catalogo.application.port.out.AutenticadorSesion;
import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.application.port.out.PermisosCatalogo;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.application.port.out.VerificadorPermisos;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.domain.exception.CategoriaNoEncontradaException;
import com.jmmm.pos_project.shared.exception.ConflictException;
import com.jmmm.pos_project.shared.exception.ForbiddenException;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;
import com.jmmm.pos_project.shared.exception.UnauthorizedException;

@Service
public class CategoriaService implements GestionarCategoriasUseCase, ConsultarCategoriasQuery {

    private final CategoriaRepository categoriaRepo;
    private final VerificadorPermisos verificador;
    private final ProductoRepository productoRepository;
    private final AutenticadorSesion autenticador;

    public CategoriaService(CategoriaRepository categoriaRepo, VerificadorPermisos verificador,
            ProductoRepository productoRepository, AutenticadorSesion autenticador) {
        this.categoriaRepo = categoriaRepo;
        this.verificador = verificador;
        this.productoRepository = productoRepository;
        this.autenticador = autenticador;
    }

    private void validar(UUID idUsuario, UUID idSesion, PermisosCatalogo permiso, String accion){

        if(!autenticador.autenticarSesion(idUsuario, idSesion))
           throw new UnauthorizedException("No se pudo autenticar el usuario o sesion");

        if(!verificador.verificarPermiso(idUsuario, permiso))
            throw new ForbiddenException("Accion "+accion+" no permitida para el usuario");
    }

    @Override
    public Categoria crearCategoria(UUID idUsuario, UUID idSesion, String nombre, String descripcion) {
       
        validar(idUsuario, idSesion, PermisosCatalogo.GESTIONAR_CATEGORIAS, "crear categorias");
        
        Categoria nuevaCategoria = Categoria.crear(nombre, descripcion);
        if(categoriaRepo.existeNombre(nuevaCategoria.getNombre())) throw new ConflictException("Nombre de la categoria ya existe");

        return categoriaRepo.guardar(nuevaCategoria);
    }

    @Override
    public Categoria actualizarCategoria(UUID idUsuario, UUID idSesion, UUID idCategoria, String nuevoNombre,
            String nuevaDescripcion) {
        
        validar(idUsuario, idSesion, PermisosCatalogo.GESTIONAR_CATEGORIAS, "actualizar categorias");

        Categoria categoria = categoriaRepo.buscarPorId(idCategoria).orElseThrow(() -> new CategoriaNoEncontradaException(idCategoria.toString()));
        Boolean actualizado = false;

        if(!nuevoNombre.strip().equals(categoria.getNombre())){

            if(categoriaRepo.existeOtroPorNombre(nuevoNombre.strip(), idCategoria)) throw new ConflictException("Ya existe una categoria con este nombre");
            categoria.actualizarNombre(nuevoNombre);
            actualizado = true;
        }

        if((nuevaDescripcion != null && categoria.getDescripcion() != null && !nuevaDescripcion.equals(categoria.getDescripcion()))
            || (nuevaDescripcion != null && categoria.getDescripcion() == null) || (nuevaDescripcion == null && categoria.getDescripcion() != null)){
           
            categoria.actualizarDescripcion(nuevaDescripcion);
            actualizado = true;
        }

        return (actualizado) ? categoriaRepo.guardar(categoria) : categoria;
    }

    @Override
    public Categoria desactivarCategoria(UUID idUsuario, UUID idSesion, UUID id) {

        validar(idUsuario, idSesion, PermisosCatalogo.GESTIONAR_CATEGORIAS, "desactivar categorias");
        
        Categoria categoria = categoriaRepo.buscarPorId(id).orElseThrow(() -> new CategoriaNoEncontradaException(id.toString()));
        
        if(productoRepository.existenActivosEnCategoria(id)) throw new ReglaDeNegocioException("La categoria no se puede desactivar porque tiene productos agregados activos");
        categoria.desactivar();

        return categoriaRepo.guardar(categoria);
    }

    @Override
    public Categoria reactivarCategoria(UUID idUsuario, UUID idSesion, UUID id) {

       validar(idUsuario, idSesion, PermisosCatalogo.GESTIONAR_CATEGORIAS, "reactivar categorias");
        
       Categoria categoria = categoriaRepo.buscarPorId(id).orElseThrow(() -> new CategoriaNoEncontradaException(id.toString()));

       if(categoriaRepo.existeOtroPorNombre(categoria.getNombre(), categoria.getId())) throw new ReglaDeNegocioException("La categoria no se puede reactivar porque ya existe otra categoria activa con el mismo nombre");
       categoria.activar();

       return categoriaRepo.guardar(categoria);
    }
    
    @Override
    public Categoria obtenerCategoria(UUID idCategoria) {
        
        return categoriaRepo.buscarPorId(idCategoria)
        .orElseThrow(() -> new CategoriaNoEncontradaException(idCategoria.toString()));
    }

    @Override
    public List<Categoria> listarCategorias(boolean activo) {
       
        return categoriaRepo.buscarPorActivoOrdenadas(activo);
    }

    @Override
    public List<Categoria> listarTodasCategorias() {
        
        return categoriaRepo.buscarTodas();
    }
}