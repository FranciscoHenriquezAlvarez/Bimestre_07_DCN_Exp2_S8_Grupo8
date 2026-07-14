package com.duoc.guias.productor.controller;

import com.duoc.guias.productor.dto.GuiaDespachoRequest;
import com.duoc.guias.productor.dto.GuiaDespachoResponse;
import com.duoc.guias.productor.service.GuiaDespachoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/guias")
// Controlador REST encargado de exponer las operaciones de guias de despacho.
public class GuiaDespachoController {

    private final GuiaDespachoService guiaDespachoService;

    public GuiaDespachoController(GuiaDespachoService guiaDespachoService) {
        this.guiaDespachoService = guiaDespachoService;
    }

    @PostMapping
    public ResponseEntity<GuiaDespachoResponse> crearGuia(@Valid @RequestBody GuiaDespachoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guiaDespachoService.crearGuia(request));
    }

    @GetMapping
    public List<GuiaDespachoResponse> listarGuias() {
        return guiaDespachoService.listarGuias();
    }

    @GetMapping("/{id}")
    public GuiaDespachoResponse obtenerGuia(@PathVariable Long id) {
        return guiaDespachoService.obtenerGuia(id);
    }

    @PutMapping("/{id}")
    public GuiaDespachoResponse actualizarGuia(@PathVariable Long id,
                                               @Valid @RequestBody GuiaDespachoRequest request) {
        return guiaDespachoService.actualizarGuia(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarGuia(@PathVariable Long id) {
        guiaDespachoService.eliminarGuia(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/subir-s3")
    public GuiaDespachoResponse subirGuiaS3(@PathVariable Long id) {
        return guiaDespachoService.subirGuiaS3(id);
    }

    @GetMapping("/{id}/descargar-s3")
    public ResponseEntity<byte[]> descargarGuiaDesdeS3(@PathVariable Long id,
                                                       @RequestParam String codigoPermiso) {
        byte[] archivo = guiaDespachoService.descargarGuiaDesdeS3(id, codigoPermiso);
        String nombreArchivo = guiaDespachoService.obtenerNombreArchivo(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                .contentType(MediaType.parseMediaType("application/pdf"))
                .body(archivo);
    }

    @GetMapping("/buscar")
    public List<GuiaDespachoResponse> buscarPorTransportistaYFecha(
            @RequestParam String transportista,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return guiaDespachoService.buscarPorTransportistaYFecha(transportista, fecha);
    }
}
