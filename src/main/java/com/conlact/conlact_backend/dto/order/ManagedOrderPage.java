package com.conlact.conlact_backend.dto.order;

import java.util.List;

public record ManagedOrderPage(List<ManagedOrderResponse> orders, long total, int page, int pages) {
}
