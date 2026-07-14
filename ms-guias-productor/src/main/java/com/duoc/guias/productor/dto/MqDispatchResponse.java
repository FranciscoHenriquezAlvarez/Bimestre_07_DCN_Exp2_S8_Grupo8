package com.duoc.guias.productor.dto;

// DTO que resume el resultado del envio de una guia hacia RabbitMQ.
public record MqDispatchResponse(
        String estadoMq,
        String colaDestino,
        String mensajeId
) {
}
