package com.genius.cueApply.controller;

import com.genius.cueApply.model.CandidateAccount;
import com.genius.cueApply.model.RunOwnership;
import com.genius.cueApply.repository.CandidateAccountRepository;
import com.genius.cueApply.repository.RunOwnershipRepository;
import com.genius.cueApply.service.AgentWorkerClient;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List; // CHANGED: new import
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AgentRunController {

    private final AgentWorkerClient workerClient;
    private final CandidateAccountRepository candidateAccountRepository;
    private final RunOwnershipRepository runOwnershipRepository;

    @PostMapping("/candidates/register")
    public ResponseEntity<?> registerCandidate(@RequestBody Map<String,Object> body,
                                               HttpServletRequest request) {
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);

        Object candidateId = body.get("candidate_id");
        if (candidateId == null || candidateId.toString().isBlank()) {
            candidateId = body.get("candidateId");
        }
        if(candidateId != null && !candidateId.toString().isBlank()){
            assertOwnsCandidateId(ownedCandidateId, candidateId.toString().trim());
        }

        Map<String, Object> payload =  new LinkedHashMap<>(body);
        payload.put("candidate_id", ownedCandidateId);

        return ResponseEntity.ok(workerClient.registerCandidate(payload));
    }

    // CHANGED: new, loads your profile for the Profile page
    @GetMapping("/candidates/{candidateId}")
    public ResponseEntity<?> getCandidate(@PathVariable String candidateId,
                                          HttpServletRequest request) {
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertOwnsCandidateId(ownedCandidateId, candidateId);
        return ResponseEntity.ok(workerClient.getCandidate(ownedCandidateId));
    }

    @GetMapping("/candidates/{candidateId}/applications")
    public ResponseEntity<?> getApplications(@PathVariable String candidateId, HttpServletRequest
            request){
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertOwnsCandidateId(ownedCandidateId, candidateId);
        return ResponseEntity.ok(workerClient.getCandidateApplications(ownedCandidateId));
    }


    @PostMapping("/runs/start")
    public ResponseEntity<?> startRun(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);

        Object candidateId = body.get("candidate_id");
        if (candidateId == null || candidateId.toString().isBlank()) {
            candidateId = body.get("candidateId");
        }
        if (candidateId == null || candidateId.toString().isBlank()) {
            throw new IllegalArgumentException("Candidate id is required.");
        }

        String normalizedCandidateId = candidateId.toString().trim();
        assertOwnsCandidateId(ownedCandidateId, normalizedCandidateId);

        Object response = workerClient.startRun(normalizedCandidateId);
        recordRunOwnership(ownedCandidateId, response);

        return ResponseEntity.ok(response);
    }

    // CHANGED: new, writes a resume for a job you pasted
    @PostMapping("/runs/from-link")
    public ResponseEntity<?> startRunFromLink(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);

        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("candidate_id", ownedCandidateId);

        Object response = workerClient.startRunFromLink(payload);
        recordRunOwnership(ownedCandidateId, response);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/runs/{runId}")
    public ResponseEntity<?> getRun(@PathVariable String runId, HttpServletRequest request){
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertRunOwner(ownedCandidateId, runId);
        return ResponseEntity.ok(workerClient.getRun(runId));
    }

    @PostMapping("/runs/{runId}/review")
    public ResponseEntity<?> submitReview(
            @PathVariable String runId,
            @RequestBody Map<String,Object> body,
            HttpServletRequest request
    ){
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertRunOwner(ownedCandidateId, runId);
        return ResponseEntity.ok(workerClient.submitReview(runId, body));
    }

    @GetMapping("/applications/{applicationId}/pdf")
    public ResponseEntity<Resource> getPdf(@PathVariable String applicationId, HttpServletRequest request){
        String ownedCandidateId = resolveAuthenticatedCandidateId(request);
        assertApplicationOwner(ownedCandidateId,applicationId);
        return workerClient.downloadPdf(applicationId);
    }
    public String resolveAuthenticatedCandidateId(HttpServletRequest request) {
        Object attrCandidateId = request.getAttribute("candidateId");
        if (attrCandidateId == null || attrCandidateId.toString().isBlank()) {
            attrCandidateId = request.getAttribute("candidate_id");
        }
        if (attrCandidateId != null && !attrCandidateId.toString().isBlank()) {
            return attrCandidateId.toString().trim();
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new SecurityException("Unauthorized");
        }

        String email = auth.getPrincipal().toString();
        CandidateAccount account = candidateAccountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new SecurityException("Candidate account not found."));
        if (account.getCandidateId() == null || account.getCandidateId().isBlank()) {
            throw new IllegalArgumentException("Authentication account has no candidateId");
        }
        return account.getCandidateId().trim();
    }

    private void recordRunOwnership(String candidateId, Object response) {
        if (!(response instanceof Map<?, ?> map)) {
            return;
        }
        Object runIdObj = map.get("run_id");
        if (runIdObj == null) {
            runIdObj = map.get("runId");
        }
        if (runIdObj == null || runIdObj.toString().isBlank()) {
            return;
        }

        RunOwnership ownership = new RunOwnership();
        ownership.setRunId(runIdObj.toString().trim());
        ownership.setCandidateId(candidateId);

        Object appIdObj = map.get("application_id");
        if (appIdObj == null) {
            appIdObj = map.get("applicationId");
        }
        if (appIdObj != null && !appIdObj.toString().isBlank()) {
            ownership.setApplicationId(appIdObj.toString().trim());
        }

        runOwnershipRepository.save(ownership);
    }


    private void assertOwnsCandidateId(String ownedCandidateId, String targetCandidateId){
        if(!ownedCandidateId.equals(targetCandidateId.trim())){
            throw new SecurityException("You do not have permission to access this candidateId");
        }
    }

    private void assertRunOwner(String ownedCandidateId, String runId){
        RunOwnership ownership = runOwnershipRepository.findById(runId)
                .orElseThrow(()->new IllegalArgumentException("Unknown runId "+ runId));
        assertOwnsCandidateId(ownedCandidateId, ownership.getCandidateId());
    }

    // CHANGED: the old lookup never found anything, so PDF downloads always failed
    private void assertApplicationOwner(String ownedCandidateId, String applicationId){
        Object apps = workerClient.getCandidateApplications(ownedCandidateId).get("applications");
        boolean owned = apps instanceof List<?> list && list.stream().anyMatch(
                a -> a instanceof Map<?, ?> m && applicationId.equals(m.get("application_id")));
        if (!owned) {
            throw new SecurityException("You do not have permission to access this application");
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


    // CHANGED: logs the error, and no longer crashes on a null message or leaks details
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> serverError(Exception e){
        e.printStackTrace();
        return ResponseEntity.status(500).body(Map.of("error", "Something went wrong on the server"));
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<?> downstreamError(RestClientResponseException e){
        String detail = e.getResponseBodyAsString(StandardCharsets.UTF_8);
        String message = detail.isBlank() ? e.getMessage() : detail;
        // CHANGED: an agent key problem must not look like the user's login expired
        int status = e.getStatusCode().value();
        if (status == 401 || status == 403) {
            status = HttpStatus.BAD_GATEWAY.value();
        }
        return ResponseEntity.status(status).body(Map.of("error" , message));
    }
}