package com.gaslac.arrendamientos.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Guarda en disco las fotos de las habitaciones subidas desde el PC o el
 * celular. Seguridad:
 *  - el formato se decide por el contenido real del archivo (JPG, PNG o WEBP),
 *    no por el nombre ni por el Content-Type que envía el cliente;
 *  - el nombre en disco es un UUID generado aquí, nunca el del cliente;
 *  - solo se pueden borrar archivos que cumplan exactamente ese patrón.
 */
@Service
public class FotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(FotoStorageService.class);

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final String URL_PREFIX = "/uploads/habitaciones/";

    private static final Pattern URL_LOCAL =
            Pattern.compile("^/uploads/habitaciones/[A-Za-z0-9-]{36}\\.(jpg|png|webp)$");

    private final Path baseDir;

    private final Path fotosDir;


    public FotoStorageService(@Value("${app.uploads.dir:uploads}") String dir) throws IOException {

        this.baseDir = Paths.get(dir).toAbsolutePath().normalize();
        this.fotosDir = baseDir.resolve("habitaciones");

        Files.createDirectories(fotosDir);
    }


    /** Carpeta raíz desde la que se sirve /uploads/**. */
    public Path getBaseDir() {
        return baseDir;
    }


    /** true si la URL apunta a un archivo guardado por este servicio. */
    public static boolean esUrlLocal(String url) {
        return url != null && URL_LOCAL.matcher(url).matches();
    }


    /**
     * Guarda la imagen y devuelve su URL relativa (/uploads/habitaciones/xxx.jpg).
     * Lanza IllegalArgumentException con un mensaje para el usuario si no es válida.
     */
    public String guardar(MultipartFile archivo) throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Selecciona una imagen.");
        }

        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("La imagen supera los 5 MB.");
        }

        String extension;

        try (InputStream in = archivo.getInputStream()) {
            extension = detectarExtension(in.readNBytes(12));
        }

        if (extension == null) {
            throw new IllegalArgumentException("Formato no permitido. Usa JPG, PNG o WEBP.");
        }

        String nombre = UUID.randomUUID() + "." + extension;

        Path destino = fotosDir.resolve(nombre).normalize();

        if (!destino.startsWith(fotosDir)) {
            throw new IllegalArgumentException("Nombre de archivo no válido.");
        }

        try (InputStream in = archivo.getInputStream()) {
            Files.copy(in, destino);
        }

        return URL_PREFIX + nombre;
    }


    /** Borra el archivo si la URL es local; ignora cualquier otra URL. No lanza errores. */
    public void eliminarSiEsLocal(String url) {

        if (!esUrlLocal(url)) {
            return;
        }

        try {

            Path archivo = fotosDir.resolve(url.substring(URL_PREFIX.length())).normalize();

            if (archivo.startsWith(fotosDir)) {
                Files.deleteIfExists(archivo);
            }

        } catch (IOException e) {
            log.warn("No se pudo borrar la foto {}: {}", url, e.getMessage());
        }
    }


    /** Reconoce JPG, PNG y WEBP por sus primeros bytes. null si no coincide. */
    private String detectarExtension(byte[] h) {

        if (h.length >= 3
                && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }

        if (h.length >= 8
                && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }

        if (h.length >= 12
                && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }

        return null;
    }

}
