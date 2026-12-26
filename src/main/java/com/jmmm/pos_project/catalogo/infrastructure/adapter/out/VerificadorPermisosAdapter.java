package com.jmmm.pos_project.catalogo.infrastructure.adapter.out;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jmmm.pos_project.catalogo.application.port.out.PermisosCatalogo;
import com.jmmm.pos_project.catalogo.application.port.out.VerificadorPermisos;

@Component
public class VerificadorPermisosAdapter implements VerificadorPermisos {
    // private final ConsultarPermisosUseCase cuentas;      
    @Override
    public boolean verificarPermiso(UUID idUsuario, PermisosCatalogo permiso) {
        // Implementacion que tendra una vez exista BC cuentas
        // usuario ya se habria validado pero haria falta comprobar
        // que tiene el o los permisos requeridos (si se necesita comprobar varios permisos
        // habra que utilizar el "..." en los argumentos del metodo y toList en el cuerpo)
        /* 
        if (!cuentas.tienePermiso(idUsuario, aCodigoCuentas(permiso)))
            throw new PermisoDenegadoException(permiso.name());
        */
       return true;
    }
}