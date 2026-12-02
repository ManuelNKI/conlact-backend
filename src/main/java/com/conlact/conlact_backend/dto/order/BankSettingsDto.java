package com.conlact.conlact_backend.dto.order;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Datos de la cuenta para pagos por transferencia. {@code ejemplo=true} indica que aún no se configuró la real. */
public record BankSettingsDto(
        String banco,
        String tipo,
        String titular,
        String cuenta,
        String identificacion,
        @JsonProperty("ejemplo") boolean example
) {
}
