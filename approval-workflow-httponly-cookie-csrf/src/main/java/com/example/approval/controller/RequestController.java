package com.example.approval.controller;

import com.example.approval.dto.common.ApiResponse;
import com.example.approval.dto.common.PageResponseDto;
import com.example.approval.dto.request.CreateRequestDto;
import com.example.approval.dto.request.RequestDecisionDto;
import com.example.approval.dto.request.RequestResponseDto;
import com.example.approval.dto.request.RequestSearchDto;
import com.example.approval.dto.request.UpdateRequestDto;
import com.example.approval.model.enums.RequestCategory;
import com.example.approval.model.enums.RequestPriority;
import com.example.approval.model.enums.RequestStatus;
import com.example.approval.security.UserPrincipal;
import com.example.approval.service.RequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class RequestController {

    private final RequestService requestService;

    @GetMapping
    public ApiResponse<PageResponseDto<RequestResponseDto>> listRequests(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) RequestCategory category,
            @RequestParam(required = false) String createdByUserId,
            @RequestParam(required = false) String assignedReviewerId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {

        RequestSearchDto filter = new RequestSearchDto(
                status, priority, category, createdByUserId, assignedReviewerId, page, size);
        return ApiResponse.success(
                "Requests fetched", requestService.searchRequests(principal.getId(), filter));
    }

    @GetMapping("/{id}")
    public ApiResponse<RequestResponseDto> getRequest(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable String id) {
        return ApiResponse.success("Request fetched", requestService.getRequestById(principal.getId(), id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RequestResponseDto>> createRequest(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CreateRequestDto dto) {
        RequestResponseDto created = requestService.createRequest(principal.getId(), dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Request created", created));
    }

    @PutMapping("/{id}")
    public ApiResponse<RequestResponseDto> updateRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody UpdateRequestDto dto) {
        return ApiResponse.success(
                "Request updated", requestService.updateRequest(principal.getId(), id, dto));
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<RequestResponseDto> submitRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @RequestParam(required = false) String reviewerId) {
        return ApiResponse.success(
                "Request submitted", requestService.submitRequest(principal.getId(), id, reviewerId));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<RequestResponseDto> assignReviewer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @RequestParam String reviewerId) {
        return ApiResponse.success(
                "Reviewer assigned", requestService.assignReviewer(principal.getId(), id, reviewerId));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
    public ApiResponse<RequestResponseDto> approveRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody(required = false) RequestDecisionDto dto) {
        return ApiResponse.success(
                "Request approved", requestService.approveRequest(principal.getId(), id, dto));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
    public ApiResponse<RequestResponseDto> rejectRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody RequestDecisionDto dto) {
        return ApiResponse.success(
                "Request rejected", requestService.rejectRequest(principal.getId(), id, dto));
    }

    @PostMapping("/{id}/escalate")
    @PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
    public ApiResponse<RequestResponseDto> escalateRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody(required = false) RequestDecisionDto dto) {
        return ApiResponse.success(
                "Request escalated", requestService.escalateRequest(principal.getId(), id, dto));
    }

    @PostMapping("/{id}/close")
    public ApiResponse<RequestResponseDto> closeRequest(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable String id) {
        return ApiResponse.success("Request closed", requestService.closeRequest(principal.getId(), id));
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<RequestResponseDto> archiveRequest(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable String id) {
        return ApiResponse.success(
                "Request archived", requestService.archiveRequest(principal.getId(), id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteRequest(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable String id) {
        requestService.softDeleteRequest(principal.getId(), id);
        return ApiResponse.success("Request deleted", null);
    }
}
