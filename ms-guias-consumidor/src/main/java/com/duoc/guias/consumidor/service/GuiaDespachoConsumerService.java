package com.duoc.guias.consumidor.service;

import com.duoc.guias.consumidor.dto.ConsumptionModeResponse;
import com.duoc.guias.consumidor.dto.GuiaDespachoErrorMensaje;
import com.duoc.guias.consumidor.dto.GuiaDespachoMensaje;
import com.duoc.guias.consumidor.dto.GuiaDespachoMqResponse;
import com.duoc.guias.consumidor.dto.ManualConsumptionResponse;
import com.duoc.guias.consumidor.model.GuiaDespachoMq;
import com.duoc.guias.consumidor.repository.GuiaDespachoMqRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
// Servicio que procesa mensajes consumidos y registra evidencias del flujo MQ.
public class GuiaDespachoConsumerService {

    private static final String ESTADO_PROCESADO = "PROCESADO";
    private static final String ESTADO_ERROR = "ERROR";
    private static final String MODO_AUTOMATICO = "AUTOMATICO";
    private static final String MODO_MANUAL = "MANUAL";
    private static final String ESTADO_NO_DISPONIBLE = "NO_DISPONIBLE";
    private static final String ESTADO_SIN_MENSAJES = "SIN_MENSAJES";
    private static final String ESTADO_PROCESADO_CON_ERRORES = "PROCESADO_CON_ERRORES";
    private static final int MAX_CONSUMO_MANUAL = 10;

    private final GuiaDespachoMqRepository guiaDespachoMqRepository;
    private final RabbitListenerEndpointRegistry rabbitListenerEndpointRegistry;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String exchange;
    private final String queueName;
    private final String errorRoutingKey;

    public GuiaDespachoConsumerService(GuiaDespachoMqRepository guiaDespachoMqRepository,
                                       RabbitListenerEndpointRegistry rabbitListenerEndpointRegistry,
                                       RabbitTemplate rabbitTemplate,
                                       ObjectMapper objectMapper,
                                       @Value("${app.rabbitmq.exchange}") String exchange,
                                       @Value("${app.rabbitmq.queue}") String queueName,
                                       @Value("${app.rabbitmq.error-routing-key}") String errorRoutingKey) {
        this.guiaDespachoMqRepository = guiaDespachoMqRepository;
        this.rabbitListenerEndpointRegistry = rabbitListenerEndpointRegistry;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.exchange = exchange;
        this.queueName = queueName;
        this.errorRoutingKey = errorRoutingKey;
    }

    @Transactional
    // Valida el mensaje, lo persiste como procesado y deja trazabilidad del payload recibido.
    public ProcessingResult procesarMensaje(GuiaDespachoMensaje mensaje) {
        try {
            validarMensaje(mensaje);
            GuiaDespachoMq entidad = new GuiaDespachoMq();
            entidad.setMensajeId(mensaje.mensajeId());
            entidad.setGuiaId(mensaje.guiaId());
            entidad.setNumeroGuia(mensaje.numeroGuia());
            entidad.setNumeroPedido(mensaje.numeroPedido());
            entidad.setTransportista(mensaje.transportista());
            entidad.setFechaGuia(mensaje.fechaGuia());
            entidad.setPayloadJson(objectMapper.writeValueAsString(mensaje));
            entidad.setColaOrigen(queueName);
            entidad.setEstadoProcesamiento(ESTADO_PROCESADO);
            entidad.setFechaProcesamiento(LocalDateTime.now());
            guiaDespachoMqRepository.save(entidad);
            return new ProcessingResult(true, null);
        } catch (Exception exception) {
            registrarError(mensaje, exception);
            return new ProcessingResult(false, exception.getMessage());
        }
    }

    public ConsumptionModeResponse obtenerModoConsumo() {
        return construirModoConsumoResponse(isAutomaticConsumptionActive());
    }

    public ConsumptionModeResponse cambiarModoConsumo(boolean automatico) {
        MessageListenerContainer container = getRequiredListenerContainer();
        if (automatico) {
            container.start();
            return construirModoConsumoResponse(
                    true,
                    "Consumo automatico activado. RabbitListener comenzara a procesar los mensajes pendientes en la cola principal."
            );
        }

        container.stop();
        return construirModoConsumoResponse(
                false,
                "Consumo automatico detenido. Ahora puede utilizar POST /api/mq/consumir para procesar mensajes manualmente."
        );
    }

    // Consume mensajes bajo demanda solo cuando el listener automatico se encuentra detenido.
    public ManualConsumptionResponse consumirManualmente(int cantidadSolicitada) {
        if (isAutomaticConsumptionActive()) {
            return new ManualConsumptionResponse(
                    ESTADO_NO_DISPONIBLE,
                    MODO_AUTOMATICO,
                    null,
                    null,
                    null,
                    null,
                    true,
                    false,
                    "El consumo manual no esta disponible porque el consumo automatico esta activo. Para usar este endpoint, primero cambie a modo manual con PUT /api/mq/modo-consumo?automatico=false."
            );
        }

        int cantidad = normalizarCantidad(cantidadSolicitada);
        int mensajesConsumidos = 0;
        int mensajesConError = 0;

        for (int indice = 0; indice < cantidad; indice++) {
            GuiaDespachoMensaje mensaje = receiveMessage();
            if (mensaje == null) {
                break;
            }

            mensajesConsumidos++;
            ProcessingResult processingResult = procesarMensaje(mensaje);
            if (!processingResult.exitoso()) {
                mensajesConError++;
            }
        }

        if (mensajesConsumidos == 0) {
            return new ManualConsumptionResponse(
                    ESTADO_SIN_MENSAJES,
                    MODO_MANUAL,
                    queueName,
                    cantidad,
                    0,
                    null,
                    false,
                    true,
                    "No existen mensajes disponibles en la cola principal."
            );
        }

        return new ManualConsumptionResponse(
                mensajesConError == 0 ? ESTADO_PROCESADO : ESTADO_PROCESADO_CON_ERRORES,
                MODO_MANUAL,
                queueName,
                cantidad,
                mensajesConsumidos,
                "GUIAS_DESPACHO_MQ",
                false,
                true,
                mensajesConError == 0
                        ? "Consumo manual ejecutado correctamente."
                        : "Consumo manual ejecutado con errores controlados. Revise /api/mq/errores para mas detalle."
        );
    }

    public List<GuiaDespachoMqResponse> listarProcesados() {
        return guiaDespachoMqRepository.findByEstadoProcesamientoOrderByFechaProcesamientoDesc(ESTADO_PROCESADO).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<GuiaDespachoMqResponse> listarErrores() {
        return guiaDespachoMqRepository.findByEstadoProcesamientoOrderByFechaProcesamientoDesc(ESTADO_ERROR).stream()
                .map(this::toResponse)
                .toList();
    }

    private void validarMensaje(GuiaDespachoMensaje mensaje) {
        if (mensaje == null) {
            throw new IllegalArgumentException("El mensaje recibido es nulo");
        }
        if (mensaje.guiaId() == null) {
            throw new IllegalArgumentException("El mensaje no contiene guiaId");
        }
        if (mensaje.numeroGuia() == null || mensaje.numeroGuia().isBlank()) {
            throw new IllegalArgumentException("El mensaje no contiene numeroGuia");
        }
        if (mensaje.numeroPedido() == null || mensaje.numeroPedido().isBlank()) {
            throw new IllegalArgumentException("El mensaje no contiene numeroPedido");
        }
    }

    // Persiste el fallo localmente y publica el detalle en la cola de error para seguimiento.
    private void registrarError(GuiaDespachoMensaje mensaje, Exception exception) {
        String payloadOriginal = serializarSeguro(mensaje);
        GuiaDespachoMq entidad = new GuiaDespachoMq();
        entidad.setMensajeId(mensaje != null ? mensaje.mensajeId() : null);
        entidad.setGuiaId(mensaje != null ? mensaje.guiaId() : null);
        entidad.setNumeroGuia(mensaje != null ? mensaje.numeroGuia() : null);
        entidad.setNumeroPedido(mensaje != null ? mensaje.numeroPedido() : null);
        entidad.setTransportista(mensaje != null ? mensaje.transportista() : null);
        entidad.setFechaGuia(mensaje != null ? mensaje.fechaGuia() : null);
        entidad.setPayloadJson(payloadOriginal);
        entidad.setColaOrigen(queueName);
        entidad.setEstadoProcesamiento(ESTADO_ERROR);
        entidad.setDetalleError(exception.getMessage());
        entidad.setFechaProcesamiento(LocalDateTime.now());
        guiaDespachoMqRepository.save(entidad);

        GuiaDespachoErrorMensaje errorMensaje = new GuiaDespachoErrorMensaje(
                mensaje != null ? mensaje.mensajeId() : null,
                mensaje != null ? mensaje.guiaId() : null,
                queueName,
                payloadOriginal,
                exception.getMessage(),
                LocalDateTime.now()
        );
        rabbitTemplate.convertAndSend(exchange, errorRoutingKey, errorMensaje);
    }

    // Recupera un mensaje de la cola principal sin esperar reintentos ni bloqueo prolongado.
    private GuiaDespachoMensaje receiveMessage() {
        try {
            return rabbitTemplate.receiveAndConvert(
                    queueName,
                    0L,
                    new ParameterizedTypeReference<GuiaDespachoMensaje>() {
                    }
            );
        } catch (AmqpException exception) {
            throw new IllegalStateException("No fue posible consumir mensajes manualmente desde RabbitMQ.", exception);
        }
    }

    private int normalizarCantidad(int cantidadSolicitada) {
        if (cantidadSolicitada < 1 || cantidadSolicitada > MAX_CONSUMO_MANUAL) {
            throw new IllegalArgumentException("El parametro cantidad debe estar entre 1 y " + MAX_CONSUMO_MANUAL + ".");
        }
        return cantidadSolicitada;
    }

    private boolean isAutomaticConsumptionActive() {
        return getRequiredListenerContainer().isRunning();
    }

    private MessageListenerContainer getRequiredListenerContainer() {
        MessageListenerContainer container =
                rabbitListenerEndpointRegistry.getListenerContainer(GuiaDespachoListener.LISTENER_ID);
        if (container == null) {
            throw new IllegalStateException(
                    "No fue posible localizar el listener RabbitMQ con id " + GuiaDespachoListener.LISTENER_ID + "."
            );
        }
        return container;
    }

    private ConsumptionModeResponse construirModoConsumoResponse(boolean automaticoActivo) {
        String mensaje = automaticoActivo
                ? "El consumidor automatico se encuentra activo mediante RabbitListener."
                : "El consumidor automatico esta detenido. El consumo manual esta disponible mediante POST /api/mq/consumir.";
        return construirModoConsumoResponse(automaticoActivo, mensaje);
    }

    private ConsumptionModeResponse construirModoConsumoResponse(boolean automaticoActivo, String mensaje) {
        return new ConsumptionModeResponse(
                automaticoActivo ? MODO_AUTOMATICO : MODO_MANUAL,
                automaticoActivo,
                !automaticoActivo,
                GuiaDespachoListener.LISTENER_ID,
                queueName,
                mensaje
        );
    }

    private String serializarSeguro(GuiaDespachoMensaje mensaje) {
        if (mensaje == null) {
            return "{\"error\":\"mensaje nulo\"}";
        }
        try {
            return objectMapper.writeValueAsString(mensaje);
        } catch (JsonProcessingException exception) {
            return "{\"error\":\"no fue posible serializar el payload\"}";
        }
    }

    private GuiaDespachoMqResponse toResponse(GuiaDespachoMq entidad) {
        return new GuiaDespachoMqResponse(
                entidad.getId(),
                entidad.getMensajeId(),
                entidad.getGuiaId(),
                entidad.getNumeroGuia(),
                entidad.getNumeroPedido(),
                entidad.getTransportista(),
                entidad.getFechaGuia(),
                entidad.getPayloadJson(),
                entidad.getColaOrigen(),
                entidad.getEstadoProcesamiento(),
                entidad.getDetalleError(),
                entidad.getFechaProcesamiento()
        );
    }

    public record ProcessingResult(boolean exitoso, String detalle) {
    }
}
