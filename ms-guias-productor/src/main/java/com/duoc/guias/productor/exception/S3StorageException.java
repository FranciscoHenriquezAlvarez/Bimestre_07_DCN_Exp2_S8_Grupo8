package com.duoc.guias.productor.exception;

import org.springframework.http.HttpStatus;

// Excepcion usada para errores en la integracion con S3.
public class S3StorageException extends RuntimeException {

    private final HttpStatus status;

    public S3StorageException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public S3StorageException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
