package com.jmmm.pos_project.shared.exception;

public class ReglaDeNegocioException extends RuntimeException {
private static final long serialVersionUID = 1L;
  private final String reglaNegocio;

  public ReglaDeNegocioException(String mensaje) {
    super(mensaje);
    this.reglaNegocio = null;
  }

  public ReglaDeNegocioException(String reglaNegocio, String mensaje) {
    super(mensaje);
    this.reglaNegocio = reglaNegocio;
  }

  public String getRegla(){
    return reglaNegocio;
  }
  
}
