package com.example.approval.mapper;

import com.example.approval.dto.request.DecisionResponseDto;
import com.example.approval.dto.request.HistoryEntryResponseDto;
import com.example.approval.dto.request.RequestActorDto;
import com.example.approval.dto.request.RequestResponseDto;
import com.example.approval.dto.request.SlaResponseDto;
import com.example.approval.dto.user.UserResponseDto;
import com.example.approval.model.ApprovalRequest;
import com.example.approval.model.User;
import com.example.approval.model.enums.ActorRole;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {

    public UserResponseDto toUserResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                Boolean.TRUE.equals(user.getActive()),
                user.getActiveRequestCount() != null ? user.getActiveRequestCount() : 0);
    }

    public RequestResponseDto toRequestResponse(ApprovalRequest req) {
        return new RequestResponseDto(
                req.getId(),
                req.getRequestNo(),
                req.getTitle(),
                req.getDescription(),
                req.getCategory(),
                req.getPriority(),
                req.getStatus(),
                toActorDto(req.getCreatedBy(), null),
                toActorDto(req.getAssignedReviewer(), ActorRole.REVIEWER),
                req.getSubmittedAt(),
                toSlaDto(req.getSla()),
                req.getEscalatedAt(),
                toDecisionDto(req.getDecision()),
                req.getClosedAt(),
                req.getArchived(),
                req.getArchivedAt(),
                req.getDeleted(),
                req.getDeletedAt(),
                toHistoryDtos(req.getHistory()),
                req.getCreatedAt(),
                req.getUpdatedAt(),
                req.getVersion());
    }

    private RequestActorDto toActorDto(ApprovalRequest.UserSnapshot snapshot, ActorRole defaultRole) {
        if (snapshot == null) {
            return null;
        }
        return new RequestActorDto(snapshot.getUserId(), snapshot.getName(), defaultRole);
    }

    private RequestActorDto toActorDto(ApprovalRequest.DecisionActor actor) {
        if (actor == null) {
            return null;
        }
        return new RequestActorDto(actor.getUserId(), actor.getName(), actor.getRole());
    }

    private SlaResponseDto toSlaDto(ApprovalRequest.SlaInfo sla) {
        if (sla == null) {
            return null;
        }
        return new SlaResponseDto(sla.getDueAt(), sla.getBreached(), sla.getBreachedAt());
    }

    private DecisionResponseDto toDecisionDto(ApprovalRequest.Decision decision) {
        if (decision == null) {
            return null;
        }
        return new DecisionResponseDto(
                decision.getOutcome(), toActorDto(decision.getBy()), decision.getReason(), decision.getAt());
    }

    private List<HistoryEntryResponseDto> toHistoryDtos(List<ApprovalRequest.HistoryEntry> entries) {
        if (entries == null) {
            return List.of();
        }
        return entries.stream()
                .map(e -> new HistoryEntryResponseDto(
                        e.getAction(),
                        e.getFromStatus(),
                        e.getToStatus(),
                        toActorDto(e.getPerformedBy()),
                        e.getRemarks(),
                        e.getAt()))
                .toList();
    }
}
