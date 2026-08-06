package com.payflow.procurement.dto;

import com.payflow.approval.domain.ApprovalStep;
import com.payflow.procurement.domain.PurchaseRequest;
import com.payflow.procurement.domain.PurchaseRequestItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PurchaseRequestDtos {

    private PurchaseRequestDtos() {}

    public record ItemInput(
            UUID productId,
            @NotBlank @Size(max = 300) String description,
            @Min(1) int quantity,
            @DecimalMin("0.0") BigDecimal estimatedUnitPrice) {}

    public record CreatePurchaseRequestRequest(
            @NotBlank @Size(max = 200) String title,
            String justification,
            UUID departmentId,
            @NotEmpty @Valid List<ItemInput> items) {}

    public record RejectRequest(@NotBlank @Size(max = 500) String reason) {}

    public record ItemDto(UUID id, UUID productId, String description, int quantity,
                          BigDecimal estimatedUnitPrice, BigDecimal lineTotal) {
        public static ItemDto from(PurchaseRequestItem i) {
            return new ItemDto(i.getId(), i.getProductId(), i.getDescription(), i.getQuantity(),
                    i.getEstimatedUnitPrice(), i.getLineTotal());
        }
    }

    public record ApprovalStepDto(int stepOrder, String requiredRole, String status,
                                  UUID approverId, String reason, Instant actedAt) {
        public static ApprovalStepDto from(ApprovalStep s) {
            return new ApprovalStepDto(s.getStepOrder(), s.getRequiredRole(), s.getStatus().name(),
                    s.getApproverId(), s.getReason(), s.getActedAt());
        }
    }

    public record PurchaseRequestSummary(UUID id, String title, String status,
                                         BigDecimal totalEstimate, String currency,
                                         UUID requesterId, Instant createdAt) {
        public static PurchaseRequestSummary from(PurchaseRequest pr) {
            return new PurchaseRequestSummary(pr.getId(), pr.getTitle(), pr.getStatus().name(),
                    pr.getTotalEstimate(), pr.getCurrency(), pr.getRequesterId(), pr.getCreatedAt());
        }
    }

    public record PurchaseRequestDetail(UUID id, String title, String justification, String status,
                                        BigDecimal totalEstimate, String currency, UUID requesterId,
                                        UUID departmentId, Instant submittedAt, Instant createdAt,
                                        List<ItemDto> items, List<ApprovalStepDto> approvalSteps) {}
}
