package com.jmmm.pos_project.shared;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

public interface  ApiErrors {
    /**
     * Solicitud invalida Http status code 400
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME) 
    @ApiResponse(responseCode = "400", description = "La solicitud es invalida", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface BadRequest {
    }

    /**
     * Cliente no autenticado Http status code 401
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface Unauthorized {
    }

    /**
     * Usuario autenticado sin el o los permisos necesarios Http status code 403
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "403", description = "Usuario sin permiso para realizar la accion", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface Forbidden {
    }

    /**
     * Recurso no encontrado en el repositorio del sistema Http status code 404
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "404", description = "No se encontro el recurso solicitado", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface NotFound {
    }

    /**
     * Accion denegada en un recurso existente pero que no se puede modificar
     * al momento o como se desea http status code 409
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "409", description = "No se puede realizar la modificacion en el recurso debido a un conflicto", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface Conflict {
    }

    /**
     * Error mas apropiado cuando se rompe una regla de negocio
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "422", description = "Violacion de regla de negocio", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface UnprocessableContent {
    }

    /**
     * Errores no documentados en el sistema
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "500", description = "Ha ocurrido un error inesperado en el sistema", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @interface ServerError {
    }

    /**
     * Para poder agrupar varios errores
     */
    @Target({ ElementType.METHOD, ElementType.TYPE })
    @Retention(RetentionPolicy.RUNTIME)
    @Unauthorized
    @Forbidden
    @ServerError
    @interface GlobalErrorResponses {
    }
}
