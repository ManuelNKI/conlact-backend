package com.conlact.conlact_backend.service;

import com.conlact.conlact_backend.entity.ContentImage;
import com.conlact.conlact_backend.exception.ResourceNotFoundException;
import com.conlact.conlact_backend.repository.ContentImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Guarda imágenes del CMS por contenido (SHA-256), de modo que una imagen repetida se almacena una sola vez. */
@Service
@RequiredArgsConstructor
public class ContentImageService {

    private final ContentImageRepository repository;

    /** Guarda un data URL de imagen y devuelve la ruta pública {@code /api/media/{id}}. */
    @Transactional
    public String store(String dataUrl) {
        ImageDataUrl.Decoded image = ImageDataUrl.decode(dataUrl);
        String id = image.hash();
        if (!repository.existsById(id)) {
            repository.save(ContentImage.builder().id(id).mime(image.mime()).bytes(image.bytes()).build());
        }
        return "/api/media/" + id;
    }

    @Transactional(readOnly = true)
    public ContentImage get(String id) {
        if (id == null || !id.matches("[a-f0-9]{64}")) {
            throw new ResourceNotFoundException("Imagen no encontrada");
        }
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Imagen no encontrada"));
    }
}
