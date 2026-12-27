package com.jmmm.pos_project.shared.util;

public final class LogColor {
    
  /*
  * Para indicar que se realiza una accion 
  */
  public static final String AZUL = "\u001B[34m";

    public static final String VERDE = "\u001B[32m"; // Accion completada
    public static final String ROJO = "\u001B[31m"; // Error documentado
    public static final String AMARILLO = "\u001B[33m"; // No documentado
    public static final String MAGENTA = "\u001B[35m"; // Cambios en la BD
    public static final String CYAN = "\u001B[36m"; // Informacion extra
    public static final String RESET = "\u001B[0m"; // Obligatorio poner al final de cada string

  private LogColor() {
  }
}