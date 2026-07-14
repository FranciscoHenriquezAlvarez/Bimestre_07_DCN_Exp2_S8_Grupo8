package com.duoc.guias.consumidor.service;

import com.duoc.guias.consumidor.dto.ConsumptionModeResponse;
import com.duoc.guias.consumidor.dto.GuiaDespachoMensaje;
import com.duoc.guias.consumidor.dto.ManualConsumptionResponse;
import com.duoc.guias.consumidor.model.GuiaDespachoMq;
import com.duoc.guias.consumidor.repository.GuiaDespachoMqRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
// Pruebas que validan el procesamiento y consumo manual del servicio consumidor.
class GuiaDespachoConsumerServiceTest {

    @Mock
    private GuiaDespachoMqRepository guiaDespachoMqRepository;

    @Mock
    private RabbitListenerEndpointRegistry rabbitListenerEndpointRegistry;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private MessageListenerContainer messageListenerContainer;

    private GuiaDespachoConsumerService guiaDespachoConsumerService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        guiaDespachoConsumerService = new GuiaDespachoConsumerService(
                guiaDespachoMqRepository,
                rabbitListenerEndpointRegistry,
                rabbitTemplate,
                objectMapper,
                "guias-despacho-exchange",
                "guias-despacho-queue",
                "guia.despacho.error"
        );

        when(rabbitListenerEndpointRegistry.getListenerContainer(GuiaDespachoListener.LISTENER_ID))
                .thenReturn(messageListenerContainer);
    }

    @Test
    void debeInformarModoAutomaticoCuandoListenerEstaActivo() {
        when(messageListenerContainer.isRunning()).thenReturn(true);

        ConsumptionModeResponse response = guiaDespachoConsumerService.obtenerModoConsumo();

        assertEquals("AUTOMATICO", response.modo());
        assertTrue(response.consumoAutomaticoActivo());
        assertFalse(response.consumoManualDisponible());
        assertEquals("guias-despacho-queue", response.colaPrincipal());
    }

    @Test
    void debeCambiarAModoManualDeteniendoListener() {
        ConsumptionModeResponse response = guiaDespachoConsumerService.cambiarModoConsumo(false);

        verify(messageListenerContainer).stop();
        assertEquals("MANUAL", response.modo());
        assertFalse(response.consumoAutomaticoActivo());
        assertTrue(response.consumoManualDisponible());
    }

    @Test
    void debeBloquearConsumoManualSiModoAutomaticoEstaActivo() {
        when(messageListenerContainer.isRunning()).thenReturn(true);

        ManualConsumptionResponse response = guiaDespachoConsumerService.consumirManualmente(1);

        assertEquals("NO_DISPONIBLE", response.estado());
        assertEquals("AUTOMATICO", response.modoActual());
        assertTrue(response.consumoAutomaticoActivo());
        assertFalse(response.consumoManualDisponible());
        verify(rabbitTemplate, never()).receiveAndConvert(
                any(String.class),
                any(Long.class),
                any(ParameterizedTypeReference.class)
        );
    }

    @Test
    void debeConsumirMensajeManualmenteUsandoLaMismaLogicaDeProcesamiento() {
        when(messageListenerContainer.isRunning()).thenReturn(false);
        when(rabbitTemplate.receiveAndConvert(
                eq("guias-despacho-queue"),
                eq(0L),
                any(ParameterizedTypeReference.class)
        )).thenReturn(mensajeEjemplo());

        ManualConsumptionResponse response = guiaDespachoConsumerService.consumirManualmente(1);

        ArgumentCaptor<GuiaDespachoMq> captor = ArgumentCaptor.forClass(GuiaDespachoMq.class);
        verify(guiaDespachoMqRepository).save(captor.capture());
        GuiaDespachoMq entidadGuardada = captor.getValue();

        assertEquals("PROCESADO", response.estado());
        assertEquals(1, response.mensajesConsumidos());
        assertEquals("GUIA-100", entidadGuardada.getNumeroGuia());
        assertEquals("PROCESADO", entidadGuardada.getEstadoProcesamiento());
    }

    @Test
    void debeResponderSinMensajesCuandoLaColaEstaVaciaEnModoManual() {
        when(messageListenerContainer.isRunning()).thenReturn(false);
        when(rabbitTemplate.receiveAndConvert(
                eq("guias-despacho-queue"),
                eq(0L),
                any(ParameterizedTypeReference.class)
        )).thenReturn(null);

        ManualConsumptionResponse response = guiaDespachoConsumerService.consumirManualmente(2);

        assertEquals("SIN_MENSAJES", response.estado());
        assertEquals(0, response.mensajesConsumidos());
    }

    @Test
    void debeValidarCantidadMaximaEnConsumoManual() {
        when(messageListenerContainer.isRunning()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> guiaDespachoConsumerService.consumirManualmente(11)
        );

        assertEquals("El parametro cantidad debe estar entre 1 y 10.", exception.getMessage());
    }

    private GuiaDespachoMensaje mensajeEjemplo() {
        return new GuiaDespachoMensaje(
                "msg-123",
                1L,
                "GUIA-100",
                "PED-100",
                "Transportes del Norte",
                LocalDate.of(2026, 7, 10),
                "Bodega Central",
                "Sucursal Norte",
                "Cliente Demo",
                "Electrodomesticos",
                LocalDateTime.of(2026, 7, 10, 11, 0),
                "ms-guias-productor"
        );
    }
}
