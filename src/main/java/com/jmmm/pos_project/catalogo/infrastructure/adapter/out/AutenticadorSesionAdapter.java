package com.jmmm.pos_project.catalogo.infrastructure.adapter.out;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jmmm.pos_project.catalogo.application.port.out.AutenticadorSesion;

@Component
public class AutenticadorSesionAdapter implements AutenticadorSesion {

    @Override
    public boolean autenticarSesion(UUID idUsuario, UUID idSesion) {
        
        // UTILIZAR USECASE CORRESPONDIENTE PARA DETERMINAR QUE EL USUARIO EXISTE Y ESTA ACTIVO
        // Y QUE LA SESION ESTA ACTIVA CUANDO SE IMPLEMENTE EL BC DE CUENTAS 

        return true;
    }
}