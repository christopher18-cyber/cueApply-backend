package com.genius.cueApply.controller;

import com.genius.cueApply.service.AgentWorkerClient;
import lombok.Data;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Data
public class AgentRunController {
    private final AgentWorkerClient workerClient;

    @PostMapping("/candidates/register")
    public ResponseEntity<?> registerCandidate(@RequestBody Map<String,Object> body){
        return ResponseEntity.ok(workerClient.registerCandidate(body));
    }

    @GetMapping("/candidates/{candidateId}/application")
    public ResponseEntity<?> getApplications(@PathVariable String candidateId){
        return ResponseEntity.ok(workerClient.getCandidateApplications(candidateId));
    }

    @PostMapping("/runs/start")
    public ResponseEntity<?> startRun(@RequestBody Map<String,Object> body){
        Object candidateId = body.get("candidate_id");
        if(candidateId == null || candidateId.toString().isBlank()){
            throw new IllegalArgumentException("Candidate id is required.");
        }
        return ResponseEntity.ok(workerClient.startRun(candidateId.toString().trim()));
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

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> badRequest(IllegalArgumentException e){
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> serverError(Exception e){
        return ResponseEntity.status(500).body(Map.of("error",e.getMessage()));
    }
}
