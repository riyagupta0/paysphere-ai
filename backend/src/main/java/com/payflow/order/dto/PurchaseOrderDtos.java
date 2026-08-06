package com.payflow.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PurchaseOrderDtos {

    private PurchaseOrderDtos() {}

    public record PoItemInput(UUID productId, @NotBlank String description, @Min(1) int quantity,
                              @NotNull @DecimalMin("0.0") BigDecimal unitPrice, BigDecimal taxRate) {}

    public record CreatePurchaseOrderRequest(@NotNull UUID vendorId, String notes, BigDecimal shipping,
                                             @NotEmpty @Valid List<PoItemInput> items) {}

    public record CreateFromQuotationRequest(@NotNull UUID rfqId, @NotNull UUID quotationId) {}

    public record PoItemDto(UUID id, UUID productId, String description, int quantity, int receivedQty,
                            BigDecimal unitPrice, BigDecimal taxRate, BigDecimal lineTotal) {}

    public record PoSummary(UUID id, String poNumber, UUID vendorId, String vendorName, String status,
                            BigDecimal total, String currency, Instant createdAt) {}

    public record PoDetail(UUID id, String poNumber, UUID vendorId, String vendorName, String status,
                           BigDecimal subtotal, BigDecimal tax, BigDecimal shipping, BigDecimal total,
                           String currency, String notes, UUID rfqId, UUID quotationId, Instant createdAt,
                           List<PoItemDto> items) {}
}
