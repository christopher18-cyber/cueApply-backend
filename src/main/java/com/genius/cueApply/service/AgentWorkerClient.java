package com.genius.cueApply.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class AgentWorkerClient {
    private final RestClient agentRestClient;

    public AgentWorkerClient(RestClient agentRestClient){
        this.agentRestClient = agentRestClient;
    }

    public Map<?,?> registerCandidate(Map<String, Object> profilePayload){
        return agentRestClient.post()
                .uri("/api/candidates/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(profilePayload)
                .retrieve()
                .body(Map.class);
    }

    public Map<?,?> getCandidate(String candidateId){
        return agentRestClient.get()
                .uri("/api/candidates/{candidateId}", candidateId)
                .retrieve()
                .body(Map.class);
    }

    public Map<?,?> getCandidateApplications(String candidateId){
        return agentRestClient.get()
                .uri("/api/candidates/{candidateId}/applications", candidateId)
                .retrieve()
                .body(Map.class);
    }

    public Map<?,?> startRun(String candidateId){
        return agentRestClient.post()
                .uri("/api/runs/start")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("candidate_id", candidateId))
                .retrieve()
                .body(Map.class);
    }

    // CHANGED: new
    public Map<?,?> startRunFromLink(Map<String, Object> payload){
        return agentRestClient.post()
                .uri("/api/runs/from-link")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
    }

    public Map<?,?> getRun(String runId){
        return agentRestClient.get()
                .uri("/api/runs/{runId}", runId)
                .retrieve()
                .body(Map.class);
    }

    public Map<?,?> submitReview(String runId, Map<String, Object> reviewPayload){
        return agentRestClient.post()
                .uri("/api/runs/{runId}/review", runId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(reviewPayload)
                .retrieve()
                .body(Map.class);
    }

    public ResponseEntity<Resource> downloadPdf(String applicationId){
        return agentRestClient.get()
                .uri("/api/applications/{applicationId}/pdf", applicationId)
                .retrieve()
                .toEntity(Resource.class);
    }
}
