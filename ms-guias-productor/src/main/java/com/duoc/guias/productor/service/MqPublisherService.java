package com.duoc.guias.productor.service;

import com.duoc.guias.productor.dto.GuiaDespachoMensaje;
import com.duoc.guias.productor.dto.MqDispatchResponse;
import com.duoc.guias.productor.model.GuiaDespacho;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
// Servicio encargado de publicar guias de despacho en RabbitMQ.
public class MqPublisherService {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;
    private final String queueName;

    public MqPublisherService(RabbitTemplate rabbitTemplate,
                              @Value("${app.rabbitmq.exchange}") String exchange,
                              @Value("${app.rabbitmq.routing-key}") String routingKey,
                              @Value("${app.rabbitmq.queue}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.queueName = queueName;
    }

    // Publica el mensaje normalizado en la cola configurada para que lo procese el consumidor.
    public MqDispatchResponse publicarGuia(GuiaDespacho guiaDespacho) {
        String mensajeId = UUID.randomUUID().toString();
        GuiaDespachoMensaje mensaje = new GuiaDespachoMensaje(
                mensajeId,
                guiaDespacho.getId(),
                guiaDespacho.getNumeroGuia(),
                guiaDespacho.getNumeroPedido(),
                guiaDespacho.getTransportista(),
                guiaDespacho.getFechaGuia(),
                guiaDespacho.getOrigen(),
                guiaDespacho.getDestino(),
                guiaDespacho.getDestinatario(),
                guiaDespacho.getDescripcionCarga(),
                LocalDateTime.now(),
                "ms-guias-productor"
        );

        rabbitTemplate.convertAndSend(exchange, routingKey, mensaje);
        return new MqDispatchResponse("ENVIADO", queueName, mensajeId);
    }
}
