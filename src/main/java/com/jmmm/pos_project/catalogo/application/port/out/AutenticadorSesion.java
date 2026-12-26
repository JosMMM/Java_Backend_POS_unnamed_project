package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.UUID;

public interface  AutenticadorSesion {
    
    public boolean autenticarSesion(UUID idUsuario, UUID idSesion);
}
