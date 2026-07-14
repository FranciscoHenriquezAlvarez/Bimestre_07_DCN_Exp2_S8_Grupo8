package com.duoc.guias.consumidor.controller;

import com.duoc.guias.consumidor.dto.ConsumptionModeResponse;
import com.duoc.guias.consumidor.dto.GuiaDespachoMqResponse;
import com.duoc.guias.consumidor.dto.ManualConsumptionResponse;
import com.duoc.guias.consumidor.service.GuiaDespachoConsumerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/mq")
// Controlador REST que expone evidencias y operaciones del consumo RabbitMQ.
public class MqEvidenceController {

    private final GuiaDespachoConsumerService guiaDespachoConsumerService;

    public MqEvidenceController(GuiaDespachoConsumerService guiaDespachoConsumerService) {
        this.guiaDespachoConsumerService = guiaDespachoConsumerService;
    }

    @GetMapping("/procesados")
    public List<GuiaDespachoMqResponse> listarProcesados() {
        return guiaDespachoConsumerService.listarProcesados();
    }

    @GetMapping("/errores")
    public List<GuiaDespachoMqResponse> listarErrores() {
        return guiaDespachoConsumerService.listarErrores();
    }

    @GetMapping("/modo-consumo")
    public ConsumptionModeResponse obtenerModoConsumo() {
        return guiaDespachoConsumerService.obtenerModoConsumo();
    }

    @PutMapping("/modo-consumo")
    public ConsumptionModeResponse cambiarModoConsumo(@RequestParam boolean automatico) {
        return guiaDespachoConsumerService.cambiarModoConsumo(automatico);
    }

    @PostMapping("/consumir")
    public ResponseEntity<ManualConsumptionResponse> consumirManualmente(
            @RequestParam(defaultValue = "1") int cantidad) {
        ManualConsumptionResponse response = guiaDespachoConsumerService.consumirManualmente(cantidad);
        HttpStatus status = "NO_DISPONIBLE".equals(response.estado()) ? HttpStatus.CONFLICT : HttpStatus.OK;
        return ResponseEntity.status(status).body(response);
    }
}
