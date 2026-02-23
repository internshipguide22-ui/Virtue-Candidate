package com.virtuehire.repository;

import com.virtuehire.model.AssessmentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssessmentResultRepository extends JpaRepository<AssessmentResult, Long> {

    // Check if a candidate attempted a level in a specific subject
    Optional<AssessmentResult> findByCandidateIdAndSubjectAndLevel(Long candidateId, String subject, int level);

    // Fetch all results for a candidate in a specific subject
    List<AssessmentResult> findByCandidateIdAndSubject(Long candidateId, String subject);

    // Fetch all results across all subjects
    List<AssessmentResult> findByCandidateId(Long candidateId);
}
