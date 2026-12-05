package com.nexus.billing.controller;

import com.nexus.billing.dto.BillingDto;
import com.nexus.billing.service.BillingService;
import com.nexus.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Billing", description = "Subscription plan quotas and usage metrics")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/plan")
    @Operation(summary = "Get active plan and real resource usage")
    public ResponseEntity<ApiResponse<BillingDto.BillingPlanResponse>> getPlan() {
        return ResponseEntity.ok(ApiResponse.ok(billingService.getActivePlan()));
    }

    @GetMapping("/history")
    @Operation(summary = "Get billing invoice history")
    public ResponseEntity<ApiResponse<List<BillingDto.BillingHistoryItem>>> getHistory() {
        return ResponseEntity.ok(ApiResponse.ok(billingService.getBillingHistory()));
    }
}
