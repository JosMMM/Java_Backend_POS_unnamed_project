package com.jmmm.pos_project.shared.exception;

public class UnauthorizedException extends RuntimeException {
    
    public UnauthorizedException(String mensaje){
        super(mensaje);
    }
}
