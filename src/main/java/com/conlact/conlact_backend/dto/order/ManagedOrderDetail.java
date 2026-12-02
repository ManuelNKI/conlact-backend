package com.conlact.conlact_backend.dto.order;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;

public record ManagedOrderDetail(ManagedOrderResponse order, List<Event> events) {

    public record Event(
            @JsonProperty("anterior") String previous,
            @JsonProperty("nuevo") String next,
            @JsonProperty("nota") String note,
            @JsonProperty("creado_en") OffsetDateTime createdAt,
            @JsonProperty("actor_id") String actorId
    ) {}
}
