package com.duoc.guias.consumidor.service;

import com.duoc.guias.consumidor.dto.GuiaDespachoMensaje;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
// Componente que escucha la cola principal y deriva el procesamiento al servicio.
public class GuiaDespachoListener {

    public static final String LISTENER_ID = "guiasDespachoListener";

    private final GuiaDespachoConsumerService guiaDespachoConsumerService;

    public GuiaDespachoListener(GuiaDespachoConsumerService guiaDespachoConsumerService) {
        this.guiaDespachoConsumerService = guiaDespachoConsumerService;
    }

    @RabbitListener(
            id = LISTENER_ID,
            queues = "${app.rabbitmq.queue}",
            autoStartup = "${app.rabbitmq.consumo-automatico:true}"
    )
    // Delega el procesamiento para mantener el listener enfocado en la recepcion del mensaje.
    public void consumir(GuiaDespachoMensaje mensaje) {
        guiaDespachoConsumerService.procesarMensaje(mensaje);
    }
}
