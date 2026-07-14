package com.duoc.guias.consumidor.dto;

import java.time.LocalDateTime;

// DTO publicado en la cola de error cuando falla un procesamiento.
public record GuiaDespachoErrorMensaje(
        String mensajeId,
        Long guiaId,
        String colaOrigen,
        String payloadOriginal,
        String motivoError,
        LocalDateTime fechaError
) {
}
