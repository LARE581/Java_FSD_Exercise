package com.example.approval.repository;

import com.example.approval.model.ApprovalRequest;
import com.example.approval.model.enums.RequestCategory;
import com.example.approval.model.enums.RequestPriority;
import com.example.approval.model.enums.RequestStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RequestRepository extends MongoRepository<ApprovalRequest, String> {
    Optional<ApprovalRequest> findByIdAndDeletedFalse(String id);
    List<ApprovalRequest> findByDeletedFalseOrderByCreatedAtDesc();
    List<ApprovalRequest> findByCreatedByUserIdAndDeletedFalseOrderByCreatedAtDesc(String userId);
    List<ApprovalRequest> findByAssignedReviewerUserIdAndDeletedFalseOrderByCreatedAtDesc(String reviewerId);
    List<ApprovalRequest> findByStatusAndDeletedFalse(RequestStatus status);
    List<ApprovalRequest> findByPriorityAndDeletedFalse(RequestPriority priority);
    List<ApprovalRequest> findByCategoryAndDeletedFalse(RequestCategory category);
    long countByRequestNoStartingWith(String prefix);
}
