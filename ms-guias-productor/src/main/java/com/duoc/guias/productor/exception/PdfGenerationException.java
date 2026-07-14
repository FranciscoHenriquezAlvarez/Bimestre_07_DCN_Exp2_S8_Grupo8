package com.duoc.guias.productor.exception;

// Excepcion usada cuando falla la generacion del PDF.
public class PdfGenerationException extends RuntimeException {

    public PdfGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
