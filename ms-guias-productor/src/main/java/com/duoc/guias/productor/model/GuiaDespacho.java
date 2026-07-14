package com.duoc.guias.productor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "GUIAS_DESPACHO")
// Entidad JPA que representa una guia de despacho almacenada en la base de datos.
public class GuiaDespacho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "NUMERO_PEDIDO", nullable = false, length = 80)
    private String numeroPedido;

    @Column(name = "NUMERO_GUIA", nullable = false, length = 80, unique = true)
    private String numeroGuia;

    @Column(name = "TRANSPORTISTA", nullable = false, length = 150)
    private String transportista;

    @Column(name = "FECHA_GUIA", nullable = false)
    private LocalDate fechaGuia;

    @Column(name = "ORIGEN", nullable = false, length = 250)
    private String origen;

    @Column(name = "DESTINO", nullable = false, length = 250)
    private String destino;

    @Column(name = "DESTINATARIO", nullable = false, length = 150)
    private String destinatario;

    @Column(name = "DESCRIPCION_CARGA", nullable = false, length = 500)
    private String descripcionCarga;

    @Column(name = "CODIGO_PERMISO_DESCARGA", nullable = false, length = 120)
    private String codigoPermisoDescarga;

    @Column(name = "ESTADO", nullable = false, length = 80)
    private String estado;

    @Column(name = "RUTA_TEMPORAL_EFS", length = 1000)
    private String rutaTemporalEfs;

    @Column(name = "BUCKET_S3", length = 250)
    private String bucketS3;

    @Column(name = "KEY_S3", length = 1000)
    private String keyS3;

    @Column(name = "NOMBRE_ARCHIVO", length = 255)
    private String nombreArchivo;

    @Column(name = "SUBIDA_S3", nullable = false)
    private Boolean subidaS3;

    @Column(name = "FECHA_CREACION", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "FECHA_ACTUALIZACION", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.fechaCreacion = now;
        this.fechaActualizacion = now;
        if (this.subidaS3 == null) {
            this.subidaS3 = Boolean.FALSE;
        }
    }

    @PreUpdate
    void onUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroPedido() {
        return numeroPedido;
    }

    public void setNumeroPedido(String numeroPedido) {
        this.numeroPedido = numeroPedido;
    }

    public String getNumeroGuia() {
        return numeroGuia;
    }

    public void setNumeroGuia(String numeroGuia) {
        this.numeroGuia = numeroGuia;
    }

    public String getTransportista() {
        return transportista;
    }

    public void setTransportista(String transportista) {
        this.transportista = transportista;
    }

    public LocalDate getFechaGuia() {
        return fechaGuia;
    }

    public void setFechaGuia(LocalDate fechaGuia) {
        this.fechaGuia = fechaGuia;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public void setDestinatario(String destinatario) {
        this.destinatario = destinatario;
    }

    public String getDescripcionCarga() {
        return descripcionCarga;
    }

    public void setDescripcionCarga(String descripcionCarga) {
        this.descripcionCarga = descripcionCarga;
    }

    public String getCodigoPermisoDescarga() {
        return codigoPermisoDescarga;
    }

    public void setCodigoPermisoDescarga(String codigoPermisoDescarga) {
        this.codigoPermisoDescarga = codigoPermisoDescarga;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getRutaTemporalEfs() {
        return rutaTemporalEfs;
    }

    public void setRutaTemporalEfs(String rutaTemporalEfs) {
        this.rutaTemporalEfs = rutaTemporalEfs;
    }

    public String getBucketS3() {
        return bucketS3;
    }

    public void setBucketS3(String bucketS3) {
        this.bucketS3 = bucketS3;
    }

    public String getKeyS3() {
        return keyS3;
    }

    public void setKeyS3(String keyS3) {
        this.keyS3 = keyS3;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    public Boolean getSubidaS3() {
        return subidaS3;
    }

    public void setSubidaS3(Boolean subidaS3) {
        this.subidaS3 = subidaS3;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
