package com.duoc.guias.productor.service;

import com.duoc.guias.productor.exception.S3StorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

@Service
// Servicio encargado de subir y descargar archivos PDF desde S3.
public class S3StorageService {

    private final S3Client s3Client;
    private final String bucketName;

    public S3StorageService(S3Client s3Client, @Value("${aws.s3.bucket-name:}") String bucketName) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
    }

    // Construye la clave destino y sube el archivo PDF al bucket configurado.
    public String subirArchivo(LocalDate fechaGuia, String transportista, Long guiaId, Path archivo) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new S3StorageException("No hay bucket S3 configurado", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        if (!Files.exists(archivo)) {
            throw new S3StorageException("El archivo PDF no existe en la ruta temporal", HttpStatus.NOT_FOUND);
        }

        String key = fechaGuia + "/" + normalizarTexto(transportista) + "/guia-" + guiaId + ".pdf";
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType("application/pdf")
                .build();

        try {
            s3Client.putObject(request, RequestBody.fromFile(archivo));
            return key;
        } catch (S3Exception exception) {
            throw new S3StorageException("No fue posible subir la guia a S3", HttpStatus.BAD_GATEWAY, exception);
        }
    }

    // Descarga el PDF desde S3 usando la clave persistida en la guia.
    public byte[] descargarArchivo(String key) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new S3StorageException("No hay bucket S3 configurado", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        try {
            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucketName).key(key).build()
            );
            return response.asByteArray();
        } catch (S3Exception exception) {
            throw new S3StorageException("No fue posible descargar la guia desde S3", HttpStatus.BAD_GATEWAY, exception);
        }
    }

    public String getBucketName() {
        return bucketName;
    }

    private String normalizarTexto(String valor) {
        String normalized = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return normalized.isBlank() ? "sin-transportista" : normalized;
    }
}
