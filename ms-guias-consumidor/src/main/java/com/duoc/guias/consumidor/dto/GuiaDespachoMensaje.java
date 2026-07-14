package com.duoc.guias.consumidor.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// DTO consumido desde RabbitMQ con los datos de una guia de despacho.
public record GuiaDespachoMensaje(
        String mensajeId,
        Long guiaId,
        String numeroGuia,
        String numeroPedido,
        String transportista,
        LocalDate fechaGuia,
        String origen,
        String destino,
        String destinatario,
        String descripcionCarga,
        LocalDateTime fechaEnvio,
        String origenServicio
) {
}
