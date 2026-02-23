package com.virtuehire.service;

import com.virtuehire.model.AssessmentResult;
import com.virtuehire.model.Candidate;
import com.virtuehire.repository.AssessmentResultRepository;
import com.virtuehire.repository.CandidateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AssessmentResultService {

    @Autowired
    private AssessmentResultRepository resultRepo;

    @Autowired
    private CandidateRepository candidateRepo;

    private static final double PASS_PERCENTAGE = 60.0;
    private static final int LOCK_DURATION_MINUTES = 3;  // 3 min lock for failed level

    // Save percentage score
    public AssessmentResult saveResult(Long candidateId, String subject, int level, int score) {
        Candidate candidate = candidateRepo.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate not found"));

        Optional<AssessmentResult> existing =
                resultRepo.findByCandidateIdAndSubjectAndLevel(candidateId, subject, level);

        AssessmentResult result;
        if (existing.isPresent()) {
            result = existing.get();
            result.setScore(score);
        } else {
            result = new AssessmentResult(candidate, subject, level, score);
        }

        // Set lockedAt if failed, clear if passed
        if (score < PASS_PERCENTAGE) {
            result.setLockedAt(LocalDateTime.now());
        } else {
            result.setLockedAt(null);
        }

        return resultRepo.save(result);
    }

    public boolean hasAttempted(Long candidateId, String subject, int level) {
        return resultRepo.findByCandidateIdAndSubjectAndLevel(candidateId, subject, level).isPresent();
    }

    public boolean hasPassed(Long candidateId, String subject, int level) {
        return resultRepo.findByCandidateIdAndSubjectAndLevel(candidateId, subject, level)
                .map(r -> r.getScore() >= PASS_PERCENTAGE)
                .orElse(false);
    }

    // Check if candidate can attempt this level
    public boolean canAttemptLevel(Long candidateId, String subject, int requestedLevel) {
        if (requestedLevel == 1) return true;

        Optional<AssessmentResult> prevResultOpt = resultRepo.findByCandidateIdAndSubjectAndLevel(candidateId, subject, requestedLevel - 1);

        if (prevResultOpt.isEmpty()) return false;

        AssessmentResult prevResult = prevResultOpt.get();

        // Passed → can attempt next level
        if (prevResult.getScore() >= PASS_PERCENTAGE) return true;

        // Failed → check if 3 minutes have passed
        if (prevResult.getLockedAt() != null) {
            LocalDateTime unlockTime = prevResult.getLockedAt().plusMinutes(LOCK_DURATION_MINUTES);
            return LocalDateTime.now().isAfter(unlockTime);
        }

        return false;
    }

    public List<AssessmentResult> getResults(Long candidateId, String subject) {
        return resultRepo.findByCandidateIdAndSubject(candidateId, subject);
    }

    public List<AssessmentResult> getCandidateResults(Long candidateId) {
        return resultRepo.findByCandidateId(candidateId);
    }

    public List<AssessmentResult> getCandidateResults(Long candidateId, String subject) {
        return getResults(candidateId, subject);
    }

    public Map<Integer, String> getLevelStatus(Long candidateId, String subject) {
        Map<Integer, String> status = new HashMap<>();

        for (int level = 1; level <= 3; level++) {
            Optional<AssessmentResult> resultOpt = resultRepo.findByCandidateIdAndSubjectAndLevel(candidateId, subject, level);

            if (resultOpt.isEmpty()) {
                if (canAttemptLevel(candidateId, subject, level)) {
                    status.put(level, "available");
                } else {
                    status.put(level, "locked");
                }
            } else {
                AssessmentResult r = resultOpt.get();
                if (r.getScore() >= PASS_PERCENTAGE) {
                    status.put(level, "passed");
                } else {
                    if (r.getLockedAt() != null && LocalDateTime.now().isBefore(r.getLockedAt().plusMinutes(LOCK_DURATION_MINUTES))) {
                        status.put(level, "locked");
                    } else {
                        status.put(level, "failed");
                    }
                }
            }
        }

        return status;
    }

    // --------------------------
    // CUMULATIVE RESULTS METHOD
    // --------------------------
    public List<Map<String, Object>> getCandidateCumulativeResults(Long candidateId) {
        List<AssessmentResult> results = resultRepo.findByCandidateId(candidateId);

        // Group results by subject
        Map<String, List<AssessmentResult>> grouped = results.stream()
                .collect(Collectors.groupingBy(AssessmentResult::getSubject));

        List<Map<String, Object>> finalResults = new ArrayList<>();

        for (String subject : grouped.keySet()) {
            List<AssessmentResult> subjectResults = grouped.get(subject);

            // Calculate cumulative percentage
            double totalScore = subjectResults.stream()
                    .mapToDouble(AssessmentResult::getScore)
                    .sum();
            double maxScore = subjectResults.size() * 100;
            double percentage = Math.round((totalScore / maxScore) * 100);

            // Determine badge
            String badge = percentage > 95 ? subject + " Expert" : "No Badge";

            // Temporary map to return
            Map<String, Object> subjectResult = new HashMap<>();
            subjectResult.put("subject", subject);
            subjectResult.put("cumulativePercentage", percentage);
            subjectResult.put("badge", badge);
            subjectResult.put("candidateId", candidateId);

            finalResults.add(subjectResult);
        }

        return finalResults;
    }
}
