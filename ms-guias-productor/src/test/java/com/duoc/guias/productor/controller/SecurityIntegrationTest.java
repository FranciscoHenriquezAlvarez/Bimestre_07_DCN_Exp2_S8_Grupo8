package com.duoc.guias.productor.controller;

import com.duoc.guias.productor.config.SecurityRoles;
import com.duoc.guias.productor.dto.GuiaDespachoRequest;
import com.duoc.guias.productor.dto.GuiaDespachoResponse;
import com.duoc.guias.productor.service.GuiaDespachoService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Pruebas que validan las reglas de acceso protegidas por JWT en el productor.
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GuiaDespachoService guiaDespachoService;

    @Test
    void debePermitirApiHealthSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"));
    }

    @Test
    void debeResponder401AlCrearGuiaSinToken() throws Exception {
        mockMvc.perform(post("/api/guias")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestEjemplo())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void debePermitirCrearGuiaConRolAdministrador() throws Exception {
        when(guiaDespachoService.crearGuia(any(GuiaDespachoRequest.class)))
                .thenReturn(responseEjemplo("ENVIADO", "guias-despacho-queue", "msg-123"));

        mockMvc.perform(post("/api/guias")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_ADMINISTRADOR)))
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestEjemplo())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoMq").value("ENVIADO"))
                .andExpect(jsonPath("$.colaDestino").value("guias-despacho-queue"));

        verify(guiaDespachoService).crearGuia(any(GuiaDespachoRequest.class));
    }

    @Test
    void debePermitirDescargarConRolUsuario() throws Exception {
        when(guiaDespachoService.descargarGuiaDesdeS3(1L, "PERMISO-123"))
                .thenReturn("pdf".getBytes());
        when(guiaDespachoService.obtenerNombreArchivo(1L))
                .thenReturn("guia-1.pdf");

        mockMvc.perform(get("/api/guias/1/descargar-s3")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_USUARIO)))
                        .param("codigoPermiso", "PERMISO-123"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));

        verify(guiaDespachoService).descargarGuiaDesdeS3(1L, "PERMISO-123");
    }

    @Test
    void debeResponder403EnOperacionesPrivadasConRolUsuario() throws Exception {
        when(guiaDespachoService.listarGuias()).thenReturn(List.of());

        mockMvc.perform(get("/api/guias")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(new SimpleGrantedAuthority(SecurityRoles.ROLE_USUARIO))))
                .andExpect(status().isForbidden());
    }

    private GuiaDespachoRequest requestEjemplo() {
        return new GuiaDespachoRequest(
                "PED-100",
                "GUIA-100",
                "Transportes del Norte",
                LocalDate.of(2026, 7, 10),
                "Bodega Central",
                "Sucursal Norte",
                "Cliente Uno",
                "Electrodomesticos",
                "PERMISO-123",
                "CREADA"
        );
    }

    private GuiaDespachoResponse responseEjemplo(String estadoMq, String colaDestino, String mensajeId) {
        return new GuiaDespachoResponse(
                1L,
                "PED-100",
                "GUIA-100",
                "Transportes del Norte",
                LocalDate.of(2026, 7, 10),
                "Bodega Central",
                "Sucursal Norte",
                "Cliente Uno",
                "Electrodomesticos",
                "PERMISO-123",
                "CREADA",
                "/tmp/guias/guia-1.pdf",
                "bucket-demo",
                null,
                "guia-1.pdf",
                false,
                "PENDIENTE",
                null,
                LocalDateTime.of(2026, 7, 10, 10, 0),
                LocalDateTime.of(2026, 7, 10, 10, 5),
                estadoMq,
                colaDestino,
                mensajeId
        );
    }
}
