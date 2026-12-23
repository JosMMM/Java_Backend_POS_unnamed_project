package com.jmmm.pos_project.shared.exception;

public class BadRequestException extends RuntimeException{
    
    public BadRequestException(String mensaje){
        super(mensaje);
    }
}
