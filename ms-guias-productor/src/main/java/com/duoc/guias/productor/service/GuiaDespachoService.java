package com.duoc.guias.productor.service;

import com.duoc.guias.productor.dto.GuiaDespachoRequest;
import com.duoc.guias.productor.dto.GuiaDespachoResponse;
import com.duoc.guias.productor.dto.MqDispatchResponse;
import com.duoc.guias.productor.exception.ForbiddenOperationException;
import com.duoc.guias.productor.exception.GuiaNotFoundException;
import com.duoc.guias.productor.exception.S3StorageException;
import com.duoc.guias.productor.model.GuiaDespacho;
import com.duoc.guias.productor.repository.GuiaDespachoRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
// Servicio que concentra la logica de negocio asociada a las guias de despacho.
public class GuiaDespachoService {

    private final GuiaDespachoRepository guiaDespachoRepository;
    private final PdfService pdfService;
    private final MqPublisherService mqPublisherService;
    private final S3StorageService s3StorageService;

    public GuiaDespachoService(GuiaDespachoRepository guiaDespachoRepository,
                               PdfService pdfService,
                               MqPublisherService mqPublisherService,
                               S3StorageService s3StorageService) {
        this.guiaDespachoRepository = guiaDespachoRepository;
        this.pdfService = pdfService;
        this.mqPublisherService = mqPublisherService;
        this.s3StorageService = s3StorageService;
    }

    @Transactional
    // Crea la guia, genera su respaldo temporal y despacha el evento hacia RabbitMQ.
    public GuiaDespachoResponse crearGuia(GuiaDespachoRequest request) {
        GuiaDespacho guiaDespacho = new GuiaDespacho();
        aplicarCambios(guiaDespacho, request);
        guiaDespacho = guiaDespachoRepository.save(guiaDespacho);
        actualizarArchivoTemporal(guiaDespacho);
        S3Result s3Result = intentarSubidaAutomaticaS3(guiaDespacho);
        MqDispatchResponse mqResponse = mqPublisherService.publicarGuia(guiaDespacho);
        return toResponse(guiaDespacho, s3Result, mqResponse);
    }

    public List<GuiaDespachoResponse> listarGuias() {
        return guiaDespachoRepository.findAll().stream()
                .map(guia -> toResponse(guia, estadoS3DesdeEntidad(guia), null))
                .toList();
    }

    public GuiaDespachoResponse obtenerGuia(Long id) {
        GuiaDespacho guiaDespacho = obtenerEntidad(id);
        return toResponse(guiaDespacho, estadoS3DesdeEntidad(guiaDespacho), null);
    }

    @Transactional
    // Regenera el archivo temporal y reinicia el estado S3 cuando la guia cambia.
    public GuiaDespachoResponse actualizarGuia(Long id, GuiaDespachoRequest request) {
        GuiaDespacho guiaDespacho = obtenerEntidad(id);
        aplicarCambios(guiaDespacho, request);
        guiaDespacho.setKeyS3(null);
        guiaDespacho.setSubidaS3(Boolean.FALSE);
        guiaDespacho = guiaDespachoRepository.save(guiaDespacho);
        actualizarArchivoTemporal(guiaDespacho);
        return toResponse(guiaDespacho, estadoS3DesdeEntidad(guiaDespacho), null);
    }

    @Transactional
    // Elimina la guia y limpia el archivo temporal si aun existe en EFS.
    public void eliminarGuia(Long id) {
        GuiaDespacho guiaDespacho = obtenerEntidad(id);
        eliminarArchivoTemporal(guiaDespacho.getRutaTemporalEfs());
        guiaDespachoRepository.delete(guiaDespacho);
    }

    @Transactional
    // Sube manualmente el PDF generado y actualiza la referencia almacenada en la entidad.
    public GuiaDespachoResponse subirGuiaS3(Long id) {
        GuiaDespacho guiaDespacho = obtenerEntidad(id);
        if (guiaDespacho.getRutaTemporalEfs() == null || guiaDespacho.getRutaTemporalEfs().isBlank()) {
            actualizarArchivoTemporal(guiaDespacho);
        }

        String key = s3StorageService.subirArchivo(
                guiaDespacho.getFechaGuia(),
                guiaDespacho.getTransportista(),
                guiaDespacho.getId(),
                Path.of(guiaDespacho.getRutaTemporalEfs())
        );

        guiaDespacho.setBucketS3(s3StorageService.getBucketName());
        guiaDespacho.setKeyS3(key);
        guiaDespacho.setSubidaS3(Boolean.TRUE);
        guiaDespacho = guiaDespachoRepository.save(guiaDespacho);
        return toResponse(guiaDespacho, new S3Result("SUBIDO", "La guia fue subida correctamente a S3"), null);
    }

    public byte[] descargarGuiaDesdeS3(Long id, String codigoPermiso) {
        GuiaDespacho guiaDespacho = obtenerEntidad(id);
        if (!guiaDespacho.getCodigoPermisoDescarga().equalsIgnoreCase(codigoPermiso)) {
            throw new ForbiddenOperationException("El codigo de permiso no coincide con la guia solicitada");
        }
        if (!Boolean.TRUE.equals(guiaDespacho.getSubidaS3()) || guiaDespacho.getKeyS3() == null || guiaDespacho.getKeyS3().isBlank()) {
            throw new S3StorageException("La guia aun no ha sido subida a S3", HttpStatus.CONFLICT);
        }
        return s3StorageService.descargarArchivo(guiaDespacho.getKeyS3());
    }

    public String obtenerNombreArchivo(Long id) {
        return obtenerEntidad(id).getNombreArchivo();
    }

    // Filtra las guias por transportista y fecha para consultas operativas puntuales.
    public List<GuiaDespachoResponse> buscarPorTransportistaYFecha(String transportista, LocalDate fecha) {
        return guiaDespachoRepository.findByTransportistaIgnoreCaseAndFechaGuia(transportista, fecha).stream()
                .map(guia -> toResponse(guia, estadoS3DesdeEntidad(guia), null))
                .toList();
    }

    private GuiaDespacho obtenerEntidad(Long id) {
        return guiaDespachoRepository.findById(id).orElseThrow(() -> new GuiaNotFoundException(id));
    }

    private void aplicarCambios(GuiaDespacho guiaDespacho, GuiaDespachoRequest request) {
        guiaDespacho.setNumeroPedido(request.numeroPedido().trim());
        guiaDespacho.setNumeroGuia(valorOGenerarNumeroGuia(request.numeroGuia()));
        guiaDespacho.setTransportista(request.transportista().trim());
        guiaDespacho.setFechaGuia(request.fechaGuia());
        guiaDespacho.setOrigen(request.origen().trim());
        guiaDespacho.setDestino(request.destino().trim());
        guiaDespacho.setDestinatario(request.destinatario().trim());
        guiaDespacho.setDescripcionCarga(request.descripcionCarga().trim());
        guiaDespacho.setCodigoPermisoDescarga(valorOCrearCodigoPermiso(request.codigoPermisoDescarga()));
        guiaDespacho.setEstado(valorOEstadoPorDefecto(request.estado()));
        guiaDespacho.setBucketS3(s3StorageService.getBucketName());
        if (guiaDespacho.getNombreArchivo() == null || guiaDespacho.getNombreArchivo().isBlank()) {
            guiaDespacho.setNombreArchivo("guia-pendiente.pdf");
        }
    }

    private void actualizarArchivoTemporal(GuiaDespacho guiaDespacho) {
        Path archivo = pdfService.generarPdf(guiaDespacho);
        guiaDespacho.setRutaTemporalEfs(archivo.toString());
        guiaDespacho.setNombreArchivo(archivo.getFileName().toString());
        guiaDespachoRepository.save(guiaDespacho);
    }

    private void eliminarArchivoTemporal(String rutaTemporalEfs) {
        if (rutaTemporalEfs == null || rutaTemporalEfs.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(Path.of(rutaTemporalEfs));
        } catch (Exception ignored) {
            // El archivo temporal no debe impedir la eliminacion logica de la guia.
        }
    }

    private String valorOGenerarNumeroGuia(String numeroGuia) {
        if (numeroGuia != null && !numeroGuia.isBlank()) {
            return numeroGuia.trim();
        }
        return "GUIA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String valorOCrearCodigoPermiso(String codigoPermiso) {
        if (codigoPermiso != null && !codigoPermiso.isBlank()) {
            return codigoPermiso.trim();
        }
        return "PERMISO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String valorOEstadoPorDefecto(String estado) {
        if (estado != null && !estado.isBlank()) {
            return estado.trim();
        }
        return "CREADA";
    }

    private S3Result intentarSubidaAutomaticaS3(GuiaDespacho guiaDespacho) {
        try {
            String key = s3StorageService.subirArchivo(
                    guiaDespacho.getFechaGuia(),
                    guiaDespacho.getTransportista(),
                    guiaDespacho.getId(),
                    Path.of(guiaDespacho.getRutaTemporalEfs())
            );

            guiaDespacho.setBucketS3(s3StorageService.getBucketName());
            guiaDespacho.setKeyS3(key);
            guiaDespacho.setSubidaS3(Boolean.TRUE);
            guiaDespachoRepository.save(guiaDespacho);
            return new S3Result("SUBIDO", "La guia fue subida automaticamente a S3");
        } catch (S3StorageException exception) {
            guiaDespacho.setBucketS3(s3StorageService.getBucketName());
            guiaDespacho.setKeyS3(null);
            guiaDespacho.setSubidaS3(Boolean.FALSE);
            guiaDespachoRepository.save(guiaDespacho);
            return new S3Result("ERROR", exception.getMessage());
        }
    }

    private S3Result estadoS3DesdeEntidad(GuiaDespacho guiaDespacho) {
        if (Boolean.TRUE.equals(guiaDespacho.getSubidaS3())) {
            return new S3Result("SUBIDO", null);
        }
        return new S3Result("PENDIENTE", null);
    }

    private GuiaDespachoResponse toResponse(GuiaDespacho guiaDespacho,
                                            S3Result s3Result,
                                            MqDispatchResponse mqDispatchResponse) {
        return new GuiaDespachoResponse(
                guiaDespacho.getId(),
                guiaDespacho.getNumeroPedido(),
                guiaDespacho.getNumeroGuia(),
                guiaDespacho.getTransportista(),
                guiaDespacho.getFechaGuia(),
                guiaDespacho.getOrigen(),
                guiaDespacho.getDestino(),
                guiaDespacho.getDestinatario(),
                guiaDespacho.getDescripcionCarga(),
                guiaDespacho.getCodigoPermisoDescarga(),
                guiaDespacho.getEstado(),
                guiaDespacho.getRutaTemporalEfs(),
                guiaDespacho.getBucketS3(),
                guiaDespacho.getKeyS3(),
                guiaDespacho.getNombreArchivo(),
                Boolean.TRUE.equals(guiaDespacho.getSubidaS3()),
                s3Result != null ? s3Result.estadoS3() : null,
                s3Result != null ? s3Result.detalleS3() : null,
                guiaDespacho.getFechaCreacion(),
                guiaDespacho.getFechaActualizacion(),
                mqDispatchResponse != null ? mqDispatchResponse.estadoMq() : null,
                mqDispatchResponse != null ? mqDispatchResponse.colaDestino() : null,
                mqDispatchResponse != null ? mqDispatchResponse.mensajeId() : null
        );
    }

    private record S3Result(String estadoS3, String detalleS3) {
    }
}
