package com.payflow.rfq.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RfqDtos {

    private RfqDtos() {}

    // ---- requests ----
    public record RfqItemInput(UUID productId, @NotBlank @Size(max = 300) String description,
                               @Min(1) int quantity, BigDecimal targetPrice) {}

    public record CreateRfqRequest(@NotBlank @Size(max = 200) String title,
                                   @Size(max = 200) String deliveryLocation, String notes,
                                   Instant dueAt, @NotEmpty @Valid List<RfqItemInput> items) {}

    public record InviteVendorsRequest(@NotEmpty List<UUID> vendorIds) {}

    public record QuoteLineInput(@NotNull UUID rfqItemId, @NotNull @DecimalMin("0.0") BigDecimal unitPrice,
                                 @DecimalMin("0.0") BigDecimal discount, @DecimalMin("0.0") BigDecimal taxRate,
                                 @Min(0) int leadDays) {}

    public record SubmitQuotationRequest(@NotNull UUID vendorId, @DecimalMin("0.0") BigDecimal shipping,
                                         Instant validUntil, String notes,
                                         @NotEmpty @Valid List<QuoteLineInput> lines) {}

    public record AwardRequest(@NotNull UUID quotationId) {}

    // ---- responses ----
    public record RfqItemDto(UUID id, UUID productId, String description, int quantity, BigDecimal targetPrice) {}

    public record InvitedVendorDto(UUID vendorId, String vendorName, String status) {}

    public record QuotationLineDto(UUID rfqItemId, BigDecimal unitPrice, BigDecimal discount,
                                   BigDecimal taxRate, int leadDays, BigDecimal lineTotal) {}

    public record QuotationDto(UUID id, UUID vendorId, String vendorName, int version, String status,
                               BigDecimal subtotal, BigDecimal tax, BigDecimal shipping, BigDecimal total,
                               String currency, List<QuotationLineDto> lines) {}

    public record RfqSummary(UUID id, String rfqNumber, String title, String status,
                             int itemCount, int vendorCount, Instant createdAt) {}

    public record RfqDetail(UUID id, String rfqNumber, String title, String status,
                            String deliveryLocation, String notes, Instant dueAt, Instant createdAt,
                            List<RfqItemDto> items, List<InvitedVendorDto> vendors,
                            List<QuotationDto> quotations) {}

    /** One row in the comparison, best (lowest landed total) first. */
    public record CompareRow(UUID quotationId, UUID vendorId, String vendorName, BigDecimal rating,
                             BigDecimal onTimeDeliveryRate, BigDecimal subtotal, BigDecimal tax,
                             BigDecimal shipping, BigDecimal total, int maxLeadDays, boolean lowestTotal) {}
}
