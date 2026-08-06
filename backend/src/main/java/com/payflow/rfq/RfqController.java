package com.payflow.rfq;

import com.payflow.auth.AuthPrincipal;
import com.payflow.common.dto.PageResponse;
import com.payflow.rfq.dto.RfqDtos.AwardRequest;
import com.payflow.rfq.dto.RfqDtos.CompareRow;
import com.payflow.rfq.dto.RfqDtos.CreateRfqRequest;
import com.payflow.rfq.dto.RfqDtos.InviteVendorsRequest;
import com.payflow.rfq.dto.RfqDtos.QuotationDto;
import com.payflow.rfq.dto.RfqDtos.RfqDetail;
import com.payflow.rfq.dto.RfqDtos.RfqSummary;
import com.payflow.rfq.dto.RfqDtos.SubmitQuotationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/rfqs")
@Tag(name = "RFQ")
@SecurityRequirement(name = "bearer-jwt")
public class RfqController {

    private static final String VIEW = "hasAnyAuthority('RFQ_CREATE','RFQ_COMPARE','RFQ_RESPOND')";

    private final RfqService rfqService;

    public RfqController(RfqService rfqService) {
        this.rfqService = rfqService;
    }

    @GetMapping
    @Operation(summary = "List RFQs")
    @PreAuthorize(VIEW)
    public PageResponse<RfqSummary> list(Pageable pageable) {
        return rfqService.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "RFQ details (items, invited vendors, quotations)")
    @PreAuthorize(VIEW)
    public RfqDetail get(@PathVariable UUID id) {
        return rfqService.get(id);
    }

    @PostMapping
    @Operation(summary = "Create an RFQ (DRAFT)")
    @PreAuthorize("hasAuthority('RFQ_CREATE')")
    public RfqDetail create(@AuthenticationPrincipal AuthPrincipal principal,
                            @Valid @RequestBody CreateRfqRequest request) {
        return rfqService.create(principal.id(), request);
    }

    @PostMapping("/{id}/vendors")
    @Operation(summary = "Invite vendors to an RFQ")
    @PreAuthorize("hasAuthority('RFQ_CREATE')")
    public RfqDetail invite(@PathVariable UUID id, @Valid @RequestBody InviteVendorsRequest request) {
        return rfqService.invite(id, request.vendorIds());
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish an RFQ to invited vendors")
    @PreAuthorize("hasAuthority('RFQ_PUBLISH')")
    public RfqDetail publish(@PathVariable UUID id) {
        return rfqService.publish(id);
    }

    @PostMapping("/{id}/quotations")
    @Operation(summary = "Submit a vendor quotation (versioned)")
    @PreAuthorize("hasAuthority('RFQ_RESPOND')")
    public QuotationDto submitQuotation(@PathVariable UUID id,
                                        @Valid @RequestBody SubmitQuotationRequest request) {
        return rfqService.submitQuotation(id, request);
    }

    @GetMapping("/{id}/compare")
    @Operation(summary = "Compare quotations by landed cost")
    @PreAuthorize("hasAuthority('RFQ_COMPARE')")
    public List<CompareRow> compare(@PathVariable UUID id) {
        return rfqService.compare(id);
    }

    @PostMapping("/{id}/award")
    @Operation(summary = "Award the RFQ to a quotation")
    @PreAuthorize("hasAuthority('RFQ_COMPARE')")
    public RfqDetail award(@PathVariable UUID id, @Valid @RequestBody AwardRequest request) {
        return rfqService.award(id, request.quotationId());
    }
}
