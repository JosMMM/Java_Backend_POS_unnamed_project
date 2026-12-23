package com.jmmm.pos_project.shared.application;

// Contrato que pueden usar diferentes modulos cuando puede haber una gran cantidad de elementos
// y es necesario agregar una paginacion para consultas
// Declara que pagina y cuantos elementos quiere ver el usuario
public record  SolicitudPagina(
    int pagina, // <-- empieza desde 0
    int tamano // <-- indica cuantos elementos se muestran por pagina, se puede modificar pero debe tener un tope
) {

    public SolicitudPagina{
        if(pagina < 0) throw new IllegalArgumentException("Valor numerico de pagina invalido");
        // NOTA IMPORTANTE: se modificara el tope dependiendo de que tan costoso termina siendo
        // una paginacion con el tamaño maximo, no es defnitivo este valor
        if(tamano < 1 || tamano > 1000) throw new IllegalArgumentException("Tamaño fuera de los limites");
    }

    public long desplazamiento(){
        return (long) pagina * tamano;
    }
}