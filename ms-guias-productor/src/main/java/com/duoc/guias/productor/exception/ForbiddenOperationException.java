package com.duoc.guias.productor.exception;

// Excepcion usada cuando la operacion solicitada no esta permitida.
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
