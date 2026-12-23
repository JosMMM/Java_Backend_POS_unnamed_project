package com.jmmm.pos_project.shared.exception;

public class ConflictException extends RuntimeException {
    
    public ConflictException(String mensaje){
        super(mensaje);
    }
}
