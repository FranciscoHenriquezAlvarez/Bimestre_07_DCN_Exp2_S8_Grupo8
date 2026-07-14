package com.duoc.guias.productor.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@RestControllerAdvice
// Manejador global que centraliza las respuestas de error del productor.
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatusException(ResponseStatusException exception,
                                                                          HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        String message = exception.getReason() != null ? exception.getReason() : "Ocurrio un error en la solicitud";
        return ResponseEntity.status(status)
                .body(crearError(status, message, request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception,
                                                             HttpServletRequest request) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Error de validacion en los datos enviados");

        return ResponseEntity.badRequest().body(crearError(HttpStatus.BAD_REQUEST, message, request.getRequestURI()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException exception,
                                                                     HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(crearError(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es valido", request.getRequestURI()));
    }

    @ExceptionHandler(GuiaNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGuiaNotFound(GuiaNotFoundException exception,
                                                               HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(crearError(HttpStatus.NOT_FOUND, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<ApiErrorResponse> handleForbiddenOperation(ForbiddenOperationException exception,
                                                                     HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(crearError(HttpStatus.FORBIDDEN, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(PdfGenerationException.class)
    public ResponseEntity<ApiErrorResponse> handlePdfGeneration(PdfGenerationException exception,
                                                                HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(crearError(HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(S3StorageException.class)
    public ResponseEntity<ApiErrorResponse> handleS3Storage(S3StorageException exception,
                                                            HttpServletRequest request) {
        return ResponseEntity.status(exception.getStatus())
                .body(crearError(exception.getStatus(), exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException exception,
                                                               HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(crearError(HttpStatus.FORBIDDEN, "No tienes permisos para acceder a este recurso", request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGenericException(Exception exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(crearError(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrio un error interno en el servidor", request.getRequestURI()));
    }

    private ApiErrorResponse crearError(HttpStatus status, String message, String path) {
        return new ApiErrorResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, path);
    }
}
