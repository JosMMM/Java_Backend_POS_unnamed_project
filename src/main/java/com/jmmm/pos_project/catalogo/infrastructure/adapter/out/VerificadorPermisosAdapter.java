package com.jmmm.pos_project.catalogo.infrastructure.adapter.out;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jmmm.pos_project.catalogo.application.port.out.PermisosCatalogo;
import com.jmmm.pos_project.catalogo.application.port.out.VerificadorPermisos;

@Component
public class VerificadorPermisosAdapter implements VerificadorPermisos {
    // private final ConsultarPermisosUseCase cuentas;      
    @Override
    public boolean autenticar(UUID idUsuario, PermisosCatalogo permiso) {
        // Implementacion que tendra una vez exista BC cuentas
        /* 
        if (!cuentas.tienePermiso(idUsuario, aCodigoCuentas(permiso)))
            throw new PermisoDenegadoException(permiso.name());
        */
       return true;
    }
    
}
