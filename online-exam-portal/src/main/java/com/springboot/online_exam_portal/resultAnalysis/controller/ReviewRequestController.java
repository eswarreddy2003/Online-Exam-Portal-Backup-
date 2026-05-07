package com.springboot.online_exam_portal.resultAnalysis.controller;

import com.springboot.online_exam_portal.entity.User;
import com.springboot.online_exam_portal.repository.UserRepository;
import com.springboot.online_exam_portal.resultAnalysis.dto.*;
import com.springboot.online_exam_portal.resultAnalysis.service.ReviewRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/review-requests")
public class ReviewRequestController {

    private final ReviewRequestService reviewRequestService;
    private final UserRepository userRepository;

    public ReviewRequestController(ReviewRequestService reviewRequestService,
                                   UserRepository userRepository) {
        this.reviewRequestService = reviewRequestService;
        this.userRepository = userRepository;
    }

    /** Student creates a review request for their own result. */
    @PostMapping
    public ResponseEntity<ReviewRequestResponseDTO> create(@RequestBody ReviewRequestCreateDTO dto,
                                                           Authentication auth) {
        Long userId = currentUserId(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewRequestService.createRequest(userId, dto));
    }

    /** Admin / teacher list — optional ?status=PENDING|RESOLVED filter. */
    @GetMapping
    public ResponseEntity<List<ReviewRequestResponseDTO>> list(@RequestParam(required = false) String status) {
        List<ReviewRequestResponseDTO> data = (status == null || status.isBlank())
                ? reviewRequestService.listAll()
                : reviewRequestService.listByStatus(status);
        return ResponseEntity.ok(data);
    }

    /** Student fetches their own requests. */
    @GetMapping("/me")
    public ResponseEntity<List<ReviewRequestResponseDTO>> mine(Authentication auth) {
        Long userId = currentUserId(auth);
        return ResponseEntity.ok(reviewRequestService.listForUser(userId));
    }

    /** Admin / teacher resolves a request (updates score, posts response). */
    @PutMapping("/{id}/resolve")
    public ResponseEntity<ReviewRequestResponseDTO> resolve(@PathVariable Long id,
                                                            @RequestBody ReviewRequestResolveDTO dto,
                                                            Authentication auth) {
        Long resolverId = currentUserId(auth);
        return ResponseEntity.ok(reviewRequestService.resolve(id, resolverId, dto));
    }

    private Long currentUserId(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        return user.getId();
    }
}
