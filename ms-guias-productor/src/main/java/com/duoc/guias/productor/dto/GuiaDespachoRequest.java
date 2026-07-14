package com.duoc.guias.productor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// DTO utilizado para recibir la informacion de una guia desde la API del productor.
public record GuiaDespachoRequest(
        @NotBlank(message = "numeroPedido es obligatorio")
        @Size(max = 80, message = "numeroPedido soporta maximo 80 caracteres")
        String numeroPedido,

        @Size(max = 80, message = "numeroGuia soporta maximo 80 caracteres")
        String numeroGuia,

        @NotBlank(message = "transportista es obligatorio")
        @Size(max = 150, message = "transportista soporta maximo 150 caracteres")
        String transportista,

        @NotNull(message = "fechaGuia es obligatoria")
        LocalDate fechaGuia,

        @NotBlank(message = "origen es obligatorio")
        @Size(max = 250, message = "origen soporta maximo 250 caracteres")
        String origen,

        @NotBlank(message = "destino es obligatorio")
        @Size(max = 250, message = "destino soporta maximo 250 caracteres")
        String destino,

        @NotBlank(message = "destinatario es obligatorio")
        @Size(max = 150, message = "destinatario soporta maximo 150 caracteres")
        String destinatario,

        @NotBlank(message = "descripcionCarga es obligatoria")
        @Size(max = 500, message = "descripcionCarga soporta maximo 500 caracteres")
        String descripcionCarga,

        @Size(max = 120, message = "codigoPermisoDescarga soporta maximo 120 caracteres")
        String codigoPermisoDescarga,

        @Size(max = 80, message = "estado soporta maximo 80 caracteres")
        String estado
) {
}
