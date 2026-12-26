package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.UUID;

public interface VerificadorPermisos {
    
    public boolean verificarPermiso(UUID idUsuario, PermisosCatalogo permiso);
}
