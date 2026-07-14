package com.duoc.guias.consumidor.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// DTO que expone la evidencia almacenada del procesamiento de mensajes MQ.
public record GuiaDespachoMqResponse(
        Long id,
        String mensajeId,
        Long guiaId,
        String numeroGuia,
        String numeroPedido,
        String transportista,
        LocalDate fechaGuia,
        String payloadJson,
        String colaOrigen,
        String estadoProcesamiento,
        String detalleError,
        LocalDateTime fechaProcesamiento
) {
}
