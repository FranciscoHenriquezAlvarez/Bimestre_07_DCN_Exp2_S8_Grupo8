package com.duoc.guias.productor.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// DTO que devuelve la informacion consolidada de una guia de despacho.
public record GuiaDespachoResponse(
        Long id,
        String numeroPedido,
        String numeroGuia,
        String transportista,
        LocalDate fechaGuia,
        String origen,
        String destino,
        String destinatario,
        String descripcionCarga,
        String codigoPermisoDescarga,
        String estado,
        String rutaTemporalEfs,
        String bucketS3,
        String keyS3,
        String nombreArchivo,
        boolean subidaS3,
        String estadoS3,
        String detalleS3,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion,
        String estadoMq,
        String colaDestino,
        String mensajeId
) {
}
