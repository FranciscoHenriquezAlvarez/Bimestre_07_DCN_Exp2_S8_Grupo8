package com.duoc.guias.productor.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// DTO enviado a RabbitMQ con los datos principales de la guia de despacho.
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
