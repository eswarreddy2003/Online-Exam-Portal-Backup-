package com.springboot.online_exam_portal.resultAnalysis.service.Impl;

import com.springboot.online_exam_portal.email.EmailService;
import com.springboot.online_exam_portal.email.EmailTemplates;
import com.springboot.online_exam_portal.entity.Exams;
import com.springboot.online_exam_portal.entity.Result;
import com.springboot.online_exam_portal.entity.User;
import com.springboot.online_exam_portal.repository.ExamsRepository;
import com.springboot.online_exam_portal.repository.UserRepository;
import com.springboot.online_exam_portal.resultAnalysis.dto.*;
import com.springboot.online_exam_portal.resultAnalysis.entity.ReviewRequest;
import com.springboot.online_exam_portal.resultAnalysis.entity.ScoreReviewHistory;
import com.springboot.online_exam_portal.resultAnalysis.repository.ResultRepository;
import com.springboot.online_exam_portal.resultAnalysis.repository.ReviewRequestRepository;
import com.springboot.online_exam_portal.resultAnalysis.repository.ScoreReviewHistoryRepository;
import com.springboot.online_exam_portal.resultAnalysis.service.ReviewRequestService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReviewRequestServiceImpl implements ReviewRequestService {

    private final ReviewRequestRepository reviewRequestRepo;
    private final ResultRepository resultRepo;
    private final ScoreReviewHistoryRepository historyRepo;
    private final UserRepository userRepo;
    private final ExamsRepository examsRepo;
    private final EmailService emailService;
    private final String frontendUrl;

    public ReviewRequestServiceImpl(ReviewRequestRepository reviewRequestRepo,
                                    ResultRepository resultRepo,
                                    ScoreReviewHistoryRepository historyRepo,
                                    UserRepository userRepo,
                                    ExamsRepository examsRepo,
                                    EmailService emailService,
                                    @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.reviewRequestRepo = reviewRequestRepo;
        this.resultRepo = resultRepo;
        this.historyRepo = historyRepo;
        this.userRepo = userRepo;
        this.examsRepo = examsRepo;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public ReviewRequestResponseDTO createRequest(Long studentUserId, ReviewRequestCreateDTO dto) {
        if (dto.getResultId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "resultId is required");
        }
        if (dto.getReason() == null || dto.getReason().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reason is required");
        }

        Result result = resultRepo.findById(dto.getResultId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Result not found"));

        if (!result.getUserId().equals(studentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only request review for your own result");
        }

        // Avoid duplicate pending requests
        Optional<ReviewRequest> existing = reviewRequestRepo
                .findFirstByResultIdAndStatus(result.getId(), ReviewRequest.Status.PENDING);
        if (existing.isPresent()) {
            return toDTO(existing.get());
        }

        ReviewRequest req = new ReviewRequest();
        req.setResultId(result.getId());
        req.setExamId(result.getExamId());
        req.setUserId(result.getUserId());
        req.setReason(dto.getReason().trim());
        req.setStatus(ReviewRequest.Status.PENDING);
        req.setCreatedAt(LocalDateTime.now());
        ReviewRequest saved = reviewRequestRepo.save(req);

        // Send notifications (async)
        notifyOnCreate(saved, result);

        return toDTO(saved);
    }

    @Override
    public List<ReviewRequestResponseDTO> listAll() {
        return reviewRequestRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<ReviewRequestResponseDTO> listByStatus(String status) {
        ReviewRequest.Status s;
        try { s = ReviewRequest.Status.valueOf(status.toUpperCase()); }
        catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status: " + status);
        }
        return reviewRequestRepo.findByStatusOrderByCreatedAtDesc(s).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<ReviewRequestResponseDTO> listForUser(Long userId) {
        return reviewRequestRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public ReviewRequestResponseDTO resolve(Long requestId, Long resolverUserId, ReviewRequestResolveDTO dto) {
        ReviewRequest req = reviewRequestRepo.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review request not found"));

        if (req.getStatus() != ReviewRequest.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request is already resolved");
        }
        if (dto.getResponse() == null || dto.getResponse().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Response is required");
        }
        if (dto.getNewScore() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "newScore is required");
        }

        Result result = resultRepo.findById(req.getResultId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Underlying result not found"));

        Double oldScore = result.getScore() != null ? Double.valueOf(result.getScore()) : 0.0;
        String oldGrade = result.getGrade();
        String newGrade = (dto.getNewGrade() != null && !dto.getNewGrade().isBlank()) ? dto.getNewGrade() : oldGrade;

        // Update result
        result.setScore(dto.getNewScore().intValue());
        result.setGrade(newGrade);
        resultRepo.save(result);

        // Persist history
        ScoreReviewHistory h = new ScoreReviewHistory();
        h.setResultId(result.getId());
        h.setReviewedBy(resolverUserId);
        h.setOldScore(oldScore);
        h.setNewScore(dto.getNewScore());
        h.setOldGrade(oldGrade);
        h.setNewGrade(newGrade);
        h.setReviewReason(dto.getResponse());
        h.setReviewedAt(LocalDateTime.now());
        historyRepo.save(h);

        // Update request
        req.setStatus(ReviewRequest.Status.RESOLVED);
        req.setOldScore(oldScore);
        req.setNewScore(dto.getNewScore());
        req.setOldGrade(oldGrade);
        req.setNewGrade(newGrade);
        req.setResponse(dto.getResponse().trim());
        req.setResolvedBy(resolverUserId);
        req.setResolvedAt(LocalDateTime.now());
        ReviewRequest saved = reviewRequestRepo.save(req);

        notifyOnResolve(saved, result);

        return toDTO(saved);
    }

    // ------------------- helpers -------------------

    private void notifyOnCreate(ReviewRequest req, Result result) {
        try {
            User student = userRepo.findById(req.getUserId()).orElse(null);
            Exams exam = examsRepo.findById(req.getExamId().intValue()).orElse(null);
            String examTitle = exam != null ? exam.getExamTitle() : ("Exam #" + req.getExamId());

            // notify student (confirmation)
            if (student != null && student.getEmail() != null) {
                String html = EmailTemplates.reviewSubmittedToStudent(
                        student.getUsername(),
                        examTitle,
                        req.getReason(),
                        frontendUrl
                );
                emailService.sendHtml(student.getEmail(),
                        "Review Request Submitted — " + examTitle, html);
            }

            // notify admins
            List<String> adminEmails = collectEmails("ADMIN");
            if (!adminEmails.isEmpty()) {
                String html = EmailTemplates.reviewRequestedForStaff(
                        student != null ? student.getUsername() : "Student",
                        examTitle,
                        result.getScore(),
                        result.getGrade(),
                        req.getReason(),
                        frontendUrl,
                        "ADMIN"
                );
                emailService.sendHtml(adminEmails,
                        "New Review Request — " + examTitle, html);
            }

            // notify teachers
            List<String> teacherEmails = collectEmails("TEACHER");
            if (!teacherEmails.isEmpty()) {
                String html = EmailTemplates.reviewRequestedForStaff(
                        student != null ? student.getUsername() : "Student",
                        examTitle,
                        result.getScore(),
                        result.getGrade(),
                        req.getReason(),
                        frontendUrl,
                        "TEACHER"
                );
                emailService.sendHtml(teacherEmails,
                        "New Review Request — " + examTitle, html);
            }
        } catch (Exception ignored) { }
    }

    private void notifyOnResolve(ReviewRequest req, Result result) {
        try {
            User student = userRepo.findById(req.getUserId()).orElse(null);
            Exams exam = examsRepo.findById(req.getExamId().intValue()).orElse(null);
            String examTitle = exam != null ? exam.getExamTitle() : ("Exam #" + req.getExamId());

            // student
            if (student != null && student.getEmail() != null) {
                String html = EmailTemplates.reviewResolved(
                        student.getUsername(), examTitle, null,
                        req.getOldScore(), req.getNewScore(),
                        req.getOldGrade(), req.getNewGrade(),
                        req.getResponse(),
                        frontendUrl, "/student/results"
                );
                emailService.sendHtml(student.getEmail(),
                        "Review Resolved — " + examTitle, html);
            }

            // admins
            List<String> adminEmails = collectEmails("ADMIN");
            if (!adminEmails.isEmpty()) {
                String html = EmailTemplates.reviewResolved(
                        "Admin", examTitle, student != null ? student.getUsername() : null,
                        req.getOldScore(), req.getNewScore(),
                        req.getOldGrade(), req.getNewGrade(),
                        req.getResponse(),
                        frontendUrl, "/admin/review-requests"
                );
                emailService.sendHtml(adminEmails,
                        "Review Resolved — " + examTitle, html);
            }

            // teachers
            List<String> teacherEmails = collectEmails("TEACHER");
            if (!teacherEmails.isEmpty()) {
                String html = EmailTemplates.reviewResolved(
                        "Teacher", examTitle, student != null ? student.getUsername() : null,
                        req.getOldScore(), req.getNewScore(),
                        req.getOldGrade(), req.getNewGrade(),
                        req.getResponse(),
                        frontendUrl, "/teacher/review-requests"
                );
                emailService.sendHtml(teacherEmails,
                        "Review Resolved — " + examTitle, html);
            }
        } catch (Exception ignored) { }
    }

    private List<String> collectEmails(String role) {
        List<String> out = new ArrayList<>();
        try {
            List<User> users = userRepo.findByRole_RoleNameIgnoreCase(role);
            for (User u : users) {
                if (u.getEmail() != null && !u.getEmail().isBlank()) out.add(u.getEmail());
            }
        } catch (Exception ignored) { }
        return out;
    }

    private ReviewRequestResponseDTO toDTO(ReviewRequest r) {
        ReviewRequestResponseDTO dto = new ReviewRequestResponseDTO();
        dto.setId(r.getId());
        dto.setResultId(r.getResultId());
        dto.setExamId(r.getExamId());
        dto.setUserId(r.getUserId());
        dto.setReason(r.getReason());
        dto.setStatus(r.getStatus().name());
        dto.setOldScore(r.getOldScore());
        dto.setNewScore(r.getNewScore());
        dto.setOldGrade(r.getOldGrade());
        dto.setNewGrade(r.getNewGrade());
        dto.setResponse(r.getResponse());
        dto.setResolvedBy(r.getResolvedBy());
        dto.setCreatedAt(r.getCreatedAt());
        dto.setResolvedAt(r.getResolvedAt());

        // Enrich
        try {
            userRepo.findById(r.getUserId()).ifPresent(u -> {
                dto.setUsername(u.getUsername());
                dto.setEmail(u.getEmail());
            });
            examsRepo.findById(r.getExamId().intValue())
                    .ifPresent(e -> dto.setExamTitle(e.getExamTitle()));
            resultRepo.findById(r.getResultId()).ifPresent(res -> {
                dto.setCurrentScore(res.getScore() != null ? res.getScore().doubleValue() : null);
                dto.setCurrentGrade(res.getGrade());
            });
        } catch (Exception ignored) { }

        return dto;
    }
}
