package com.payflow.vendor.dto;

import com.payflow.vendor.domain.Vendor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public final class VendorDtos {

    private VendorDtos() {}

    public record VendorDto(
            UUID id, String legalName, String displayName, String taxId,
            String email, String phone, String city, String status,
            BigDecimal rating, BigDecimal onTimeDeliveryRate, BigDecimal qualityScore,
            int responseTimeHours) {

        public static VendorDto from(Vendor v) {
            return new VendorDto(v.getId(), v.getLegalName(), v.getDisplayName(), v.getTaxId(),
                    v.getEmail(), v.getPhone(), v.getCity(), v.getStatus().name(),
                    v.getRating(), v.getOnTimeDeliveryRate(), v.getQualityScore(),
                    v.getResponseTimeHours());
        }
    }

    public record OnboardVendorRequest(
            @NotBlank @Size(max = 200) String legalName,
            @NotBlank @Size(max = 150) String displayName,
            @Size(max = 30) String taxId,
            @Email String email,
            @Size(max = 30) String phone,
            @Size(max = 100) String city) {}

    public record RejectRequest(@Size(max = 500) String reason) {}
}
