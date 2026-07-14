package com.duoc.guias.consumidor.controller;

import com.duoc.guias.consumidor.config.SecurityRoles;
import com.duoc.guias.consumidor.dto.ConsumptionModeResponse;
import com.duoc.guias.consumidor.dto.GuiaDespachoMqResponse;
import com.duoc.guias.consumidor.dto.ManualConsumptionResponse;
import com.duoc.guias.consumidor.service.GuiaDespachoConsumerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Pruebas que validan la seguridad de los endpoints de evidencia RabbitMQ.
class MqEvidenceSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GuiaDespachoConsumerService guiaDespachoConsumerService;

    @Test
    void debeResponder401EnProcesadosSinToken() throws Exception {
        mockMvc.perform(get("/api/mq/procesados"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void debePermitirProcesadosConRolAdministrador() throws Exception {
        when(guiaDespachoConsumerService.listarProcesados()).thenReturn(List.of(responseEjemplo("PROCESADO", null)));

        mockMvc.perform(get("/api/mq/procesados")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoProcesamiento").value("PROCESADO"));

        verify(guiaDespachoConsumerService).listarProcesados();
    }

    @Test
    void debePermitirErroresConRolAdministrador() throws Exception {
        when(guiaDespachoConsumerService.listarErrores()).thenReturn(List.of(responseEjemplo("ERROR", "Falla controlada")));

        mockMvc.perform(get("/api/mq/errores")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].detalleError").value("Falla controlada"));

        verify(guiaDespachoConsumerService).listarErrores();
    }

    @Test
    void debePermitirConsultarModoConsumoConRolAdministrador() throws Exception {
        when(guiaDespachoConsumerService.obtenerModoConsumo()).thenReturn(new ConsumptionModeResponse(
                "AUTOMATICO",
                true,
                false,
                "guiasDespachoListener",
                "guias-despacho-queue",
                "El consumidor automatico se encuentra activo mediante RabbitListener."
        ));

        mockMvc.perform(get("/api/mq/modo-consumo")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("AUTOMATICO"))
                .andExpect(jsonPath("$.listenerId").value("guiasDespachoListener"));

        verify(guiaDespachoConsumerService).obtenerModoConsumo();
    }

    @Test
    void debePermitirCambiarModoConsumoConRolAdministrador() throws Exception {
        when(guiaDespachoConsumerService.cambiarModoConsumo(false)).thenReturn(new ConsumptionModeResponse(
                "MANUAL",
                false,
                true,
                "guiasDespachoListener",
                "guias-despacho-queue",
                "Consumo automatico detenido. Ahora puede utilizar POST /api/mq/consumir para procesar mensajes manualmente."
        ));

        mockMvc.perform(put("/api/mq/modo-consumo")
                        .param("automatico", "false")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("MANUAL"))
                .andExpect(jsonPath("$.consumoManualDisponible").value(true));

        verify(guiaDespachoConsumerService).cambiarModoConsumo(false);
    }

    @Test
    void debeResponder409CuandoConsumoManualNoEstaDisponible() throws Exception {
        when(guiaDespachoConsumerService.consumirManualmente(1)).thenReturn(new ManualConsumptionResponse(
                "NO_DISPONIBLE",
                "AUTOMATICO",
                null,
                null,
                null,
                null,
                true,
                false,
                "El consumo manual no esta disponible porque el consumo automatico esta activo. Para usar este endpoint, primero cambie a modo manual con PUT /api/mq/modo-consumo?automatico=false."
        ));

        mockMvc.perform(post("/api/mq/consumir")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value("NO_DISPONIBLE"))
                .andExpect(jsonPath("$.modoActual").value("AUTOMATICO"));

        verify(guiaDespachoConsumerService).consumirManualmente(1);
    }

    private GuiaDespachoMqResponse responseEjemplo(String estado, String detalleError) {
        return new GuiaDespachoMqResponse(
                1L,
                "msg-123",
                1L,
                "GUIA-100",
                "PED-100",
                "Transportes del Norte",
                LocalDate.of(2026, 7, 10),
                "{\"mensajeId\":\"msg-123\"}",
                "guias-despacho-queue",
                estado,
                detalleError,
                LocalDateTime.of(2026, 7, 10, 11, 0)
        );
    }
}
