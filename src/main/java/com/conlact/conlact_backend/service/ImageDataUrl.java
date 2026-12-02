package com.conlact.conlact_backend.service;

import com.conlact.conlact_backend.exception.BadRequestException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decodifica y valida imágenes incrustadas como data URL (JPEG, PNG, WebP o GIF de hasta 5 MB). */
public final class ImageDataUrl {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final Pattern DATA_URL = Pattern.compile("^data:(image/(?:jpeg|png|webp|gif));base64,([A-Za-z0-9+/]+={0,2})$");

    private ImageDataUrl() {
    }

    public record Decoded(String mime, byte[] bytes) {
        public String extension() {
            return switch (mime) {
                case "image/jpeg" -> "jpg";
                case "image/png" -> "png";
                case "image/gif" -> "gif";
                default -> "webp";
            };
        }

        /** SHA-256 hexadecimal del tipo MIME y los bytes. */
        public String hash() {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                digest.update(mime.getBytes(StandardCharsets.UTF_8));
                digest.update(bytes);
                return HexFormat.of().formatHex(digest.digest());
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Igual que {@link #decode(String)}, pero limitando los formatos admitidos (p. ej. los del bucket de productos). */
    public static Decoded decode(String dataUrl, java.util.Set<String> allowedMimes) {
        Decoded decoded = decode(dataUrl);
        if (!allowedMimes.contains(decoded.mime())) {
            throw new BadRequestException("Formato no admitido para esta imagen. Usa " + allowedMimes.stream().sorted()
                    .map(m -> m.substring(6).toUpperCase()).collect(java.util.stream.Collectors.joining(", ")) + ".");
        }
        return decoded;
    }

    public static Decoded decode(String dataUrl) {
        if (dataUrl == null || dataUrl.length() > MAX_BYTES * 2) {
            throw new BadRequestException("Imagen incrustada inválida o mayor de 5 MB.");
        }
        Matcher m = DATA_URL.matcher(dataUrl);
        if (!m.matches() || m.group(2).length() % 4 != 0) {
            throw new BadRequestException("Solo se permiten imágenes JPEG, PNG, WebP o GIF válidas.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(m.group(2));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Solo se permiten imágenes JPEG, PNG, WebP o GIF válidas.");
        }
        if (bytes.length > MAX_BYTES) {
            throw new BadRequestException("La imagen supera 5 MB.");
        }
        if (!matchesSignature(m.group(1), bytes)) {
            throw new BadRequestException("El contenido del archivo no coincide con su formato de imagen.");
        }
        return new Decoded(m.group(1), bytes);
    }

    static boolean matchesSignature(String mime, byte[] b) {
        return switch (mime) {
            case "image/jpeg" -> b.length > 3 && (b[0] & 0xff) == 0xff && (b[1] & 0xff) == 0xd8 && (b[2] & 0xff) == 0xff;
            case "image/png" -> b.length > 8 && (b[0] & 0xff) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                    && b[4] == 0x0d && b[5] == 0x0a && b[6] == 0x1a && b[7] == 0x0a;
            case "image/gif" -> b.length > 6 && new String(b, 0, 4, StandardCharsets.ISO_8859_1).equals("GIF8")
                    && (b[4] == '7' || b[4] == '9') && b[5] == 'a';
            case "image/webp" -> b.length > 12 && new String(b, 0, 4, StandardCharsets.ISO_8859_1).equals("RIFF")
                    && new String(b, 8, 4, StandardCharsets.ISO_8859_1).equals("WEBP");
            default -> false;
        };
    }
}
