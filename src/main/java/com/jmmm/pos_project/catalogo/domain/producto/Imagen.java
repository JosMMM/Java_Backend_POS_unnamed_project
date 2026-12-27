package com.jmmm.pos_project.catalogo.domain.producto;

import java.util.Locale;
import java.util.Set;

import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;

/**
 * 
 * Value object que almacena las imagenes de los productos
 * @param pathRelativo ruta relativa donde se almacena la imagen dentro del directorio del sistema
 */
public record Imagen(String pathRelativo) {
    static final Set<String> EXTENSIONES = Set.of("png", "jpg", "jpeg", "webp");    

    public Imagen{
        if (pathRelativo == null || pathRelativo.isBlank()) throw new ReglaDeNegocioException("Path relativo nulo o vacio");
        pathRelativo = pathRelativo.strip();
        // Extraer de la ruta dada el formato para que de ese si se conviertan las letras en minusculas
        // sin causar problemas con la ruta real del archivo de imagen en otros SO
        // el uso de Locale.ROOT parece que es para estandarizar las minusculas segun el lenguaje
        String ext = pathRelativo.substring(pathRelativo.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSIONES.contains(ext)) throw new ReglaDeNegocioException("CATA-04", "Formato de archivo no soportado");
        if (pathRelativo.startsWith("/") || pathRelativo.contains("..") || pathRelativo.contains("\\") || pathRelativo.contains(":"))
            throw new ReglaDeNegocioException("La ruta de la imagen debe ser relativa");
        
    }

    String getPathRelativo() {
        return pathRelativo;
    }
}