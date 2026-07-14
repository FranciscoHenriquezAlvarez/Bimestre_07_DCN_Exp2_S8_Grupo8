package com.duoc.guias.productor.exception;

// Excepcion usada cuando no existe la guia solicitada.
public class GuiaNotFoundException extends RuntimeException {

    public GuiaNotFoundException(Long id) {
        super("No existe la guia de despacho con id " + id);
    }
}
