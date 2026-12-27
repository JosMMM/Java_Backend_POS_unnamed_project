package com.jmmm.pos_project;

import org.apache.coyote.BadRequestException;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.jmmm.pos_project.shared.ApiError;
import com.jmmm.pos_project.shared.exception.ConflictException;
import com.jmmm.pos_project.shared.exception.ForbiddenException;
import com.jmmm.pos_project.shared.exception.RecursoNoEncontradoException;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;
import com.jmmm.pos_project.shared.exception.UnauthorizedException;

import static com.jmmm.pos_project.shared.util.LogColor.ROJO;
import static com.jmmm.pos_project.shared.util.LogColor.AMARILLO;
import static com.jmmm.pos_project.shared.util.LogColor.RESET;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    
   /**
   * 404 - Recurso no encontrado
   */
  @ExceptionHandler({ RecursoNoEncontradoException.class, EntityNotFoundException.class })
  public ResponseEntity<ApiError> handleResourceNotFoundException(
      Exception ex, WebRequest request) {

    log.warn(ROJO + "Recurso no encontrado: {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.NOT_FOUND.value(),
        "Not Found",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.NOT_FOUND);
  }

  /**
   * Maneja reglas de negocio violadas.
   * 422 - Unprocessable Content
   */
  @ExceptionHandler(ReglaDeNegocioException.class)
  public ResponseEntity<ApiError> handleBusinessRuleException(
      ReglaDeNegocioException ex, WebRequest request) {

    log.warn(ROJO + "Regla de negocio violada: {}, {}", ex.getMessage(), ex.getRegla() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.UNPROCESSABLE_CONTENT.value(),
        "Unprocessable Content",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.UNPROCESSABLE_CONTENT);
  }

  /**
   * 400 - Errores de validación (@Valid) y peticiones mal formadas.
   */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
    MethodArgumentNotValidException ex,
    @NonNull HttpHeaders headers,
    @NonNull HttpStatusCode status,
    @NonNull WebRequest request) {

    String defaultMessage = ex.getBindingResult().getFieldErrors().stream()
        .findFirst()
        .map(error -> error.getField() + ": " + error.getDefaultMessage())
        .orElse("Solicitud inválida");

    log.warn(ROJO + "Error de validación: {}", defaultMessage + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.BAD_REQUEST.value(),
        "Bad Request",
        defaultMessage,
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
  }

  /**
   * 422 - Argumentos inválidos lanzados por el dominio
   */
  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleIllegalArgumentException(
      IllegalArgumentException ex, WebRequest request) {

    log.warn(ROJO + "Argumento inválido (regla de dominio): {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.UNPROCESSABLE_CONTENT.value(),
        "Unprocessable Content",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.UNPROCESSABLE_CONTENT);
  }

  /**
   * 400 - Petición inválida
   */
  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ApiError> handleBadRequestException(
      BadRequestException ex, WebRequest request) {

    log.warn(ROJO + "Petición inválida: {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.BAD_REQUEST.value(),
        "Bad Request",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
  }

  /**
   * 401 - No autorizado
   */
  @ExceptionHandler(UnauthorizedException.class)
  public ResponseEntity<ApiError> handleUnauthorizedException(
      UnauthorizedException ex, WebRequest request) {

    log.warn(ROJO + "No autorizado: {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.UNAUTHORIZED.value(),
        "Unauthorized",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.UNAUTHORIZED);
  }

  /**
   * 403 - Prohibido
   */
  @ExceptionHandler(ForbiddenException.class)
  public ResponseEntity<ApiError> handleForbiddenException(
      ForbiddenException ex, WebRequest request) {

    log.warn(ROJO + "Acceso prohibido: {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.FORBIDDEN.value(),
        "Forbidden",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.FORBIDDEN);
  }

  /**
   * 409 - Conflictos de estado (por ejemplo, intentos de cambiar a un estado
   * inválido).
   */
  @ExceptionHandler({ IllegalStateException.class, ConflictException.class })
  public ResponseEntity<ApiError> handleIllegalStateException(
      Exception ex, WebRequest request) {

    log.warn(ROJO + "Conflicto de estado: {}", ex.getMessage() + RESET);

    ApiError apiError = new ApiError(
        HttpStatus.CONFLICT.value(),
        "Conflict",
        ex.getMessage(),
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.CONFLICT);
  }

  /**
   * 500 - Cualquier otra excepción no controlada explícitamente.
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleGenericException(
      Exception ex, WebRequest request) {

    log.error(AMARILLO + "Error inesperado" + RESET, ex);

    ApiError apiError = new ApiError(
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        "Internal Server Error",
        "Ha ocurrido un error inesperado. Inténtalo más tarde.",
        getPath(request));

    return new ResponseEntity<>(apiError, HttpStatus.INTERNAL_SERVER_ERROR);
  }

  /**
   * Extrae el path de la petición del WebRequest.
   */
  private String getPath(WebRequest request) {
    if (request instanceof ServletWebRequest swr) {
      return swr.getRequest().getRequestURI();
    }
    return null;
  }
}
