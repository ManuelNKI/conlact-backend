package com.conlact.conlact_backend.dto.product.image;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Foto de producto enviada como data URL; el backend la guarda en el bucket de productos. */
public record ProductImageUploadRequest(
        @NotBlank(message = "La imagen es obligatoria")
        @JsonProperty("data_url")
        String dataUrl,
        @Size(max = 255, message = "El texto alternativo no puede superar los 255 caracteres")
        @JsonProperty("alt_text")
        String altText,
        @JsonProperty("is_primary")
        Boolean isPrimary
) {
}
