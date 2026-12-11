package com.example.approval.dto.request;

import jakarta.validation.constraints.Size;

/** Optional body of POST /api/requests/{id}/approve, /reject, and /escalate. */
public record RequestDecisionDto(@Size(max = 1000) String reason) {
}
