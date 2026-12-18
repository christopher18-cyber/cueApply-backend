package com.genius.cueApply.controller;

import com.genius.cueApply.model.CandidateAccount;
import com.genius.cueApply.repository.CandidateAccountRepository;
import com.genius.cueApply.service.AgentWorkerClient;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Data
@RequiredArgsConstructor
public class AgentRunController {

    private final AgentWorkerClient workerClient;
    private final CandidateAccountRepository candidateAccountRepository;

    @PostMapping("/candidates/register")
    public ResponseEntity<?> registerCandidate(@RequestBody Map<String,Object> body,
                                               HttpServletRequest request) {
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);

        Object requestId = body.get("candidate_id");
        if(requestId == null || requestId.toString().isBlank()){
            assertOwnsCandidateId(ownedCandidateId, requestId.toString().trim());
        }

        Map<String, Object> payload =  new LinkedHashMap<>(body);
        payload.put("candidate_id", ownedCandidateId);

        return ResponseEntity.ok(workerClient.registerCandidate(payload));
    }

    @GetMapping("/candidates/{candidateId}/application")
    public ResponseEntity<?> getApplications(@PathVariable String candidateId, HttpServletRequest
            request){
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertOwnsCandidateId(ownedCandidateId, candidateId);
        return ResponseEntity.ok(workerClient.getCandidateApplications(ownedCandidateId));
    }

    @PostMapping("/runs/start")
    public ResponseEntity<?> startRun(@RequestBody Map<String,Object> body, HttpServletRequest request){

        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        Object candidateId = body.get("candidate_id");
        if(candidateId == null || candidateId.toString().isBlank()){
            candidateId = body.get("candidateId");
        }
        if(candidateId == null || candidateId.toString().isBlank()){
            throw new IllegalArgumentException("Candidate id is required.");
        }
        String normalizedCandidateId = candidateId.toString().trim();
        return ResponseEntity.ok(workerClient.startRun(normalizedCandidateId));
    }

    @GetMapping("/runs/{runId}")
    public ResponseEntity<?> getRun(@PathVariable String runId){
        return ResponseEntity.ok(workerClient.getRun(runId));
    }

    @GetMapping("/runs/{runId}/review")
    public ResponseEntity<?> submitReview(
            @PathVariable String runId,
            @RequestBody Map<String,Object> body
    ){
        return ResponseEntity.ok(workerClient.submitReview(runId, body));
    }

    @GetMapping("/applications/{applicationId}/pdf")
    public ResponseEntity<Resource> getPdf(@PathVariable String applicationId){
        return workerClient.downloadPdf(applicationId);
    }

    public String resolveAuthenticatedCandidateId(HttpServletRequest request){
        Object attrCandidateId = request.getAttribute("candidateId");
        if(attrCandidateId != null && !attrCandidateId.toString().isBlank()){
            return attrCandidateId.toString().trim();
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null){
            throw new SecurityException("Unauthorized");
        }

        String email = auth.getPrincipal().toString();
        CandidateAccount account =  candidateAccountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(()-> new SecurityException("Candidate account not found."));
        if(account.getCandidateId() == null || account.getCandidateId().isBlank()){
            throw new IllegalArgumentException("Authentication account has no candidateId");
        }
        return account.getCandidateId().trim();
    }


    private void assertOwnsCandidateId(String ownedCandidateId, String targetCandidateId){
        if(!ownedCandidateId.equals(targetCandidateId.trim())){
            throw new SecurityException("You do not have permission to access this candidateId");
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> badRequest(IllegalArgumentException e){
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<?> forbidden(SecurityException e){
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", e.getMessage() != null ? e.getMessage() : "Forbidden"));
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> serverError(Exception e){
        return ResponseEntity.status(500).body(Map.of("error",e.getMessage()));
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<?> downstreamError(RestClientResponseException e){
        String detail = e.getResponseBodyAsString(StandardCharsets.UTF_8);
        String message = (detail == null || detail.isBlank() ? e.getMessage() : detail);
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error" , message));
    }
}