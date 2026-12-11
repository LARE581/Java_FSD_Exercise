package com.example.approval.service;

import com.example.approval.dto.common.PageResponseDto;
import com.example.approval.dto.request.CreateRequestDto;
import com.example.approval.dto.request.RequestDecisionDto;
import com.example.approval.dto.request.RequestResponseDto;
import com.example.approval.dto.request.RequestSearchDto;
import com.example.approval.dto.request.UpdateRequestDto;
import com.example.approval.exception.BadRequestException;
import com.example.approval.exception.ForbiddenException;
import com.example.approval.exception.ResourceNotFoundException;
import com.example.approval.mapper.DtoMapper;
import com.example.approval.model.ApprovalRequest;
import com.example.approval.model.User;
import com.example.approval.model.enums.ActorRole;
import com.example.approval.model.enums.DecisionOutcome;
import com.example.approval.model.enums.HistoryAction;
import com.example.approval.model.enums.RequestPriority;
import com.example.approval.model.enums.RequestStatus;
import com.example.approval.model.enums.Role;
import com.example.approval.repository.RequestRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RequestService {

    private final RequestRepository requestRepository;
    private final UserService userService;
    private final RequestNumberService requestNumberService;
    private final DtoMapper dtoMapper;

    public PageResponseDto<RequestResponseDto> searchRequests(String actingUserId, RequestSearchDto filter) {
        User actor = userService.requireActiveUser(actingUserId);

        List<ApprovalRequest> filtered = requestRepository.findByDeletedFalseOrderByCreatedAtDesc().stream()
                .filter(r -> canViewRequest(actor, r))
                .filter(r -> filter.status() == null || r.getStatus() == filter.status())
                .filter(r -> filter.priority() == null || r.getPriority() == filter.priority())
                .filter(r -> filter.category() == null || r.getCategory() == filter.category())
                .filter(r -> filter.createdByUserId() == null
                        || (r.getCreatedBy() != null && filter.createdByUserId().equals(r.getCreatedBy().getUserId())))
                .filter(r -> filter.assignedReviewerId() == null
                        || (r.getAssignedReviewer() != null && filter.assignedReviewerId().equals(r.getAssignedReviewer().getUserId())))
                .toList();

        int page = filter.page() != null && filter.page() >= 0 ? filter.page() : 0;
        int size = filter.size() != null && filter.size() > 0 ? Math.min(filter.size(), 100) : 20;

        int totalElements = filtered.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);

        List<RequestResponseDto> content = filtered.subList(fromIndex, toIndex).stream()
                .map(dtoMapper::toRequestResponse)
                .toList();

        boolean last = totalPages == 0 || page >= totalPages - 1;
        return new PageResponseDto<>(content, page, size, totalElements, totalPages, last);
    }

    public RequestResponseDto getRequestById(String actingUserId, String requestId) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);
        if (!canViewRequest(actor, req)) {
            throw new ForbiddenException("You do not have permission to view this request");
        }
        return dtoMapper.toRequestResponse(req);
    }

    public RequestResponseDto createRequest(String actingUserId, CreateRequestDto dto) {
        User actor = userService.requireActiveUser(actingUserId);
        Instant now = Instant.now();

        ApprovalRequest req = new ApprovalRequest();
        req.setRequestNo(requestNumberService.nextRequestNumber());
        req.setTitle(dto.title().trim());
        req.setDescription(dto.description().trim());
        req.setCategory(dto.category());
        req.setPriority(dto.priority());
        req.setStatus(RequestStatus.DRAFT);
        req.setCreatedBy(new ApprovalRequest.UserSnapshot(actor.getId(), actor.getName()));
        req.setArchived(false);
        req.setDeleted(false);
        req.setCreatedAt(now);
        req.setUpdatedAt(now);
        req.setVersion(0L);

        addHistory(req, HistoryAction.CREATED, null, RequestStatus.DRAFT, actor, "Draft created", now);
        userService.adjustActiveRequestCount(actor.getId(), 1);

        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto updateRequest(String actingUserId, String requestId, UpdateRequestDto dto) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        requireOwnerOrAdmin(actor, req);
        if (req.getStatus() != RequestStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT requests can be updated");
        }

        Instant now = Instant.now();
        req.setTitle(dto.title().trim());
        req.setDescription(dto.description().trim());
        req.setCategory(dto.category());
        req.setPriority(dto.priority());
        req.setUpdatedAt(now);
        bumpVersion(req);

        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto submitRequest(String actingUserId, String requestId, String reviewerId) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        requireOwnerOrAdmin(actor, req);
        if (req.getStatus() != RequestStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT requests can be submitted");
        }

        if (reviewerId != null && !reviewerId.isBlank()) {
            User reviewer = userService.findUserOrThrow(reviewerId.trim());
            if (reviewer.getRole() != Role.REVIEWER && reviewer.getRole() != Role.ADMIN) {
                throw new BadRequestException("Assigned user must have REVIEWER or ADMIN role");
            }
            if (!Boolean.TRUE.equals(reviewer.getActive())) {
                throw new BadRequestException("Assigned reviewer is inactive");
            }
            req.setAssignedReviewer(new ApprovalRequest.UserSnapshot(reviewer.getId(), reviewer.getName()));
        }

        Instant now = Instant.now();
        req.setStatus(RequestStatus.PENDING);
        req.setSubmittedAt(now);
        req.setSla(new ApprovalRequest.SlaInfo(calculateSlaDue(now, req.getPriority()), false, null));
        req.setUpdatedAt(now);
        bumpVersion(req);

        addHistory(req, HistoryAction.SUBMITTED, RequestStatus.DRAFT, RequestStatus.PENDING, actor, "Submitted for review", now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto assignReviewer(String actingUserId, String requestId, String reviewerId) {
        User actor = userService.requireActiveUser(actingUserId);
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only ADMIN can assign reviewers");
        }

        ApprovalRequest req = findActiveRequestOrThrow(requestId);
        User reviewer = userService.findUserOrThrow(reviewerId);
        if (reviewer.getRole() != Role.REVIEWER && reviewer.getRole() != Role.ADMIN) {
            throw new BadRequestException("Target user must have REVIEWER or ADMIN role");
        }
        if (!Boolean.TRUE.equals(reviewer.getActive())) {
            throw new BadRequestException("Target reviewer is inactive");
        }

        Instant now = Instant.now();
        req.setAssignedReviewer(new ApprovalRequest.UserSnapshot(reviewer.getId(), reviewer.getName()));
        req.setUpdatedAt(now);
        bumpVersion(req);

        addHistory(req, HistoryAction.ASSIGNED, req.getStatus(), req.getStatus(), actor, "Assigned to " + reviewer.getName(), now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto approveRequest(String actingUserId, String requestId, RequestDecisionDto dto) {
        return decideRequest(actingUserId, requestId, dto, true);
    }

    public RequestResponseDto rejectRequest(String actingUserId, String requestId, RequestDecisionDto dto) {
        return decideRequest(actingUserId, requestId, dto, false);
    }

    private RequestResponseDto decideRequest(String actingUserId, String requestId, RequestDecisionDto dto, boolean approved) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        requireReviewerOrAdminForRequest(actor, req);
        if (req.getStatus() != RequestStatus.PENDING && req.getStatus() != RequestStatus.ESCALATED) {
            throw new BadRequestException("Only PENDING or ESCALATED requests can be decided");
        }

        Instant now = Instant.now();
        RequestStatus previousStatus = req.getStatus();
        RequestStatus nextStatus = approved ? RequestStatus.APPROVED : RequestStatus.REJECTED;
        DecisionOutcome outcome = approved ? DecisionOutcome.APPROVED : DecisionOutcome.REJECTED;
        HistoryAction action = approved ? HistoryAction.APPROVED : HistoryAction.REJECTED;
        String reason = dto != null && dto.reason() != null ? dto.reason().trim() : null;

        if (!approved && (reason == null || reason.isBlank())) {
            throw new BadRequestException("Reason is required when rejecting a request");
        }

        ApprovalRequest.DecisionActor decisionActor = new ApprovalRequest.DecisionActor(
                actor.getId(), actor.getName(), ActorRole.from(actor.getRole()));

        req.setStatus(nextStatus);
        req.setDecision(new ApprovalRequest.Decision(outcome, decisionActor, reason, now));
        req.setUpdatedAt(now);
        bumpVersion(req);

        addHistory(req, action, previousStatus, nextStatus, actor, reason, now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto escalateRequest(String actingUserId, String requestId, RequestDecisionDto dto) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        requireReviewerOrAdminForRequest(actor, req);
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new BadRequestException("Only PENDING requests can be escalated");
        }

        Instant now = Instant.now();
        String remarks = dto != null && dto.reason() != null ? dto.reason().trim() : "Escalated to Admin";

        req.setStatus(RequestStatus.ESCALATED);
        req.setEscalatedAt(now);
        req.setUpdatedAt(now);
        bumpVersion(req);

        addHistory(req, HistoryAction.ESCALATED, RequestStatus.PENDING, RequestStatus.ESCALATED, actor, remarks, now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto closeRequest(String actingUserId, String requestId) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        boolean isOwner = req.getCreatedBy() != null && actor.getId().equals(req.getCreatedBy().getUserId());
        if (!isOwner && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only the creator or an ADMIN can close this request");
        }

        if (req.getStatus() == RequestStatus.CLOSED) {
            throw new BadRequestException("Request is already CLOSED");
        }

        Instant now = Instant.now();
        RequestStatus prev = req.getStatus();
        req.setStatus(RequestStatus.CLOSED);
        req.setClosedAt(now);
        req.setUpdatedAt(now);
        bumpVersion(req);

        if (req.getCreatedBy() != null) {
            userService.adjustActiveRequestCount(req.getCreatedBy().getUserId(), -1);
        }

        addHistory(req, HistoryAction.CLOSED, prev, RequestStatus.CLOSED, actor, "Request closed", now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public RequestResponseDto archiveRequest(String actingUserId, String requestId) {
        User actor = userService.requireActiveUser(actingUserId);
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only ADMIN can archive requests");
        }

        ApprovalRequest req = findActiveRequestOrThrow(requestId);
        if (req.getStatus() != RequestStatus.CLOSED) {
            throw new BadRequestException("Only CLOSED requests can be archived");
        }

        Instant now = Instant.now();
        req.setArchived(true);
        req.setArchivedAt(now);
        req.setUpdatedAt(now);
        bumpVersion(req);

        addHistory(req, HistoryAction.ARCHIVED, RequestStatus.CLOSED, RequestStatus.CLOSED, actor, "Archived", now);
        return dtoMapper.toRequestResponse(requestRepository.save(req));
    }

    public void softDeleteRequest(String actingUserId, String requestId) {
        User actor = userService.requireActiveUser(actingUserId);
        ApprovalRequest req = findActiveRequestOrThrow(requestId);

        requireOwnerOrAdmin(actor, req);
        if (req.getStatus() != RequestStatus.DRAFT && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Users can only delete DRAFT requests");
        }

        Instant now = Instant.now();
        if (req.getStatus() != RequestStatus.CLOSED && req.getCreatedBy() != null) {
            userService.adjustActiveRequestCount(req.getCreatedBy().getUserId(), -1);
        }

        req.setDeleted(true);
        req.setDeletedAt(now);
        req.setUpdatedAt(now);
        bumpVersion(req);
        addHistory(req, HistoryAction.DELETED, req.getStatus(), req.getStatus(), actor, "Soft deleted", now);
        requestRepository.save(req);
    }

    private ApprovalRequest findActiveRequestOrThrow(String id) {
        return requestRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found: " + id));
    }

    private boolean canViewRequest(User actor, ApprovalRequest req) {
        if (actor.getRole() == Role.ADMIN) {
            return true;
        }
        boolean isOwner = req.getCreatedBy() != null && actor.getId().equals(req.getCreatedBy().getUserId());
        boolean isAssignedReviewer = req.getAssignedReviewer() != null
                && actor.getId().equals(req.getAssignedReviewer().getUserId());
        return isOwner || isAssignedReviewer;
    }

    private void requireOwnerOrAdmin(User actor, ApprovalRequest req) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        boolean isOwner = req.getCreatedBy() != null && actor.getId().equals(req.getCreatedBy().getUserId());
        if (!isOwner) {
            throw new ForbiddenException("Only the request creator or ADMIN can perform this action");
        }
    }

    private void requireReviewerOrAdminForRequest(User actor, ApprovalRequest req) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() != Role.REVIEWER) {
            throw new ForbiddenException("Only REVIEWER or ADMIN can perform this action");
        }
        boolean isAssigned = req.getAssignedReviewer() != null
                && actor.getId().equals(req.getAssignedReviewer().getUserId());
        if (!isAssigned) {
            throw new ForbiddenException("You are not the assigned reviewer for this request");
        }
    }

    private Instant calculateSlaDue(Instant from, RequestPriority priority) {
        return switch (priority) {
            case CRITICAL -> from.plus(Duration.ofHours(4));
            case HIGH -> from.plus(Duration.ofHours(24));
            case MEDIUM -> from.plus(Duration.ofHours(48));
            case LOW -> from.plus(Duration.ofHours(72));
        };
    }

    private void addHistory(
            ApprovalRequest req,
            HistoryAction action,
            RequestStatus from,
            RequestStatus to,
            User actor,
            String remarks,
            Instant at) {
        ApprovalRequest.DecisionActor histActor = new ApprovalRequest.DecisionActor(
                actor.getId(), actor.getName(), ActorRole.from(actor.getRole()));
        req.getHistory().add(new ApprovalRequest.HistoryEntry(action, from, to, histActor, remarks, at));
    }

    private void bumpVersion(ApprovalRequest req) {
        req.setVersion((req.getVersion() != null ? req.getVersion() : 0L) + 1);
    }
}
