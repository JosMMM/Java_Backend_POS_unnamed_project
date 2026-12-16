package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.UUID;

public interface VerificadorPermisos {
    
    public boolean autenticar(UUID idUsuario, PermisosCatalogo permiso);
}
