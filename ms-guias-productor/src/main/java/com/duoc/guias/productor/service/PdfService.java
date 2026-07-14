package com.duoc.guias.productor.service;

import com.duoc.guias.productor.exception.PdfGenerationException;
import com.duoc.guias.productor.model.GuiaDespacho;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
// Servicio que genera el archivo PDF asociado a una guia de despacho.
public class PdfService {

    private final String efsPath;

    public PdfService(@Value("${app.guias.efs-path}") String efsPath) {
        this.efsPath = efsPath;
    }

    // Genera el PDF con los datos de la guia en la ruta temporal configurada.
    public Path generarPdf(GuiaDespacho guiaDespacho) {
        String nombreArchivo = "guia-" + guiaDespacho.getId() + ".pdf";
        Path directory = Path.of(efsPath).resolve(guiaDespacho.getFechaGuia().toString());
        Path pdfPath = directory.resolve(nombreArchivo);

        try {
            Files.createDirectories(directory);
            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.LETTER);
                document.addPage(page);

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    contentStream.beginText();
                    contentStream.setFont(PDType1Font.HELVETICA_BOLD, 16);
                    contentStream.newLineAtOffset(50, 720);
                    contentStream.showText("Guia de despacho");
                    contentStream.setFont(PDType1Font.HELVETICA, 12);
                    contentStream.newLineAtOffset(0, -30);
                    contentStream.showText("Numero guia: " + guiaDespacho.getNumeroGuia());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Numero pedido: " + guiaDespacho.getNumeroPedido());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Transportista: " + guiaDespacho.getTransportista());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Fecha guia: " + guiaDespacho.getFechaGuia());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Origen: " + guiaDespacho.getOrigen());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Destino: " + guiaDespacho.getDestino());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Destinatario: " + guiaDespacho.getDestinatario());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Carga: " + guiaDespacho.getDescripcionCarga());
                    contentStream.newLineAtOffset(0, -18);
                    contentStream.showText("Codigo permiso: " + guiaDespacho.getCodigoPermisoDescarga());
                    contentStream.endText();
                }

                document.save(pdfPath.toFile());
            }
            return pdfPath;
        } catch (IOException exception) {
            throw new PdfGenerationException("No fue posible generar el PDF de la guia", exception);
        }
    }
}
