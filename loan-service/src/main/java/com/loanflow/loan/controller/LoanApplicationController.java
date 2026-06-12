package com.loanflow.loan.controller;

import com.loanflow.common.security.JwtClaims;
import com.loanflow.loan.dto.CreateLoanRequest;
import com.loanflow.loan.dto.LoanResponse;
import com.loanflow.loan.dto.StatusHistoryResponse;
import com.loanflow.loan.enums.LoanStatus;
import com.loanflow.loan.service.LoanApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@Tag(name = "Loan Applications", description = "Loan origination and lifecycle management")
@SecurityRequirement(name = "bearerAuth")
public class LoanApplicationController {

    private final LoanApplicationService loanService;

    public LoanApplicationController(LoanApplicationService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @Operation(summary = "Submit a new loan application", description = "Borrower submits a loan application")
    public ResponseEntity<LoanResponse> submit(@Valid @RequestBody CreateLoanRequest request,
                                                @AuthenticationPrincipal JwtClaims borrower) {
        LoanResponse response = loanService.submitApplication(request, borrower);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List all loan applications", description = "Loan officers can list all applications with optional status filter")
    public ResponseEntity<Page<LoanResponse>> listAll(
            @RequestParam(required = false) LoanStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(loanService.listAllApplications(status, pageable));
    }

    @GetMapping("/my")
    @Operation(summary = "List my loan applications", description = "Borrower views their own applications")
    public ResponseEntity<Page<LoanResponse>> listMine(@AuthenticationPrincipal JwtClaims borrower,
                                                        @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(loanService.listBorrowerApplications(borrower.userId(), pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a loan application", description = "Get details of a specific loan application")
    public ResponseEntity<LoanResponse> getById(@PathVariable Long id,
                                                 @AuthenticationPrincipal JwtClaims caller) {
        return ResponseEntity.ok(loanService.getApplication(id, caller));
    }

    @PutMapping("/{id}/review")
    @Operation(summary = "Pick up for review", description = "Loan officer assigns themselves and moves application to IN_REVIEW")
    public ResponseEntity<LoanResponse> review(@PathVariable Long id,
                                                @AuthenticationPrincipal JwtClaims officer) {
        return ResponseEntity.ok(loanService.assignForReview(id, officer));
    }

    @PutMapping("/{id}/send-to-underwriting")
    @Operation(summary = "Send to underwriting", description = "Loan officer sends application to underwriting for evaluation")
    public ResponseEntity<LoanResponse> sendToUnderwriting(@PathVariable Long id,
                                                            @AuthenticationPrincipal JwtClaims officer) {
        return ResponseEntity.ok(loanService.sendToUnderwriting(id, officer));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get status history", description = "View the full status change audit trail for an application")
    public ResponseEntity<List<StatusHistoryResponse>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(loanService.getStatusHistory(id));
    }
}
