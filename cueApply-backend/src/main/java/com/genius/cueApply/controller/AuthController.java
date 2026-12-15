package com.genius.cueApply.controller;
import com.genius.cueApply.model.CandidateAccount;
import com.genius.cueApply.repository.CandidateAccountRepository;
import com.genius.cueApply.service.AuthTokenService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@Data
@RequiredArgsConstructor
public class AuthController {
    private final CandidateAccountRepository accountRepository;
    private final AuthTokenService tokenService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();


    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body){
        String email = requiredString(body,"email").toLowerCase();
        String password= requiredString(body,"password");
        String fullName = requiredString(body, "full_name");

        if (accountRepository.existsByEmailIgnoreCase(email)){
            throw new IllegalArgumentException("An account with that email already exists");
        }

        String candidateId = optionalString(body,"candidateId");
        if(candidateId == null){
            candidateId = optionalString(body,"candidateId");
        }
        if(candidateId == null || candidateId.isBlank()){
            candidateId = "cand_" + UUID.randomUUID().toString().replace("-","").substring(0,10);
        }else{
            candidateId = candidateId.trim();
            if(accountRepository.existsByCandidateId(candidateId)){
                throw new IllegalArgumentException("candidate_id is already taken");
            }
        }

        CandidateAccount account = new CandidateAccount();
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setFullName(fullName);
        account.setCandidateId(candidateId);

        CandidateAccount saved = accountRepository.save(account);
        String token = tokenService.generateToken(saved.getEmail(), saved.getCandidateId());

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "token", token,
                "candidate_id", saved.getCandidateId(),
                "email", saved.getEmail(),
                "full_name", saved.getFullName()
        ));
    }


    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body){
        String email = requiredString(body,"email").toLowerCase();
        String password = requiredString(body,"password");

        CandidateAccount account = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(()-> new IllegalArgumentException("Invalid email or password"));

        if(!passwordEncoder.matches(password, account.getPasswordHash())){
            throw new IllegalArgumentException("Invalid email or password");
        }

        String token = tokenService.generateToken(account.getEmail(), account.getCandidateId());

        return ResponseEntity.ok(Map.of(
                "token", token,
                "candidate_id", account.getCandidateId(),
                "email", account.getEmail(),
                "full_name", account.getFullName()
        ));
    }

    private String optionalString(Map<String, Object> body, String key) {
        Object val = body.get(key);
        return val == null ? null : val.toString();
    }

    private String requiredString(Map<String,Object> body, String key){
        Object val = body.get(key);
        if(val == null || val.toString().isBlank()){
            throw new IllegalArgumentException(key +"is required");
        }
        return val.toString().trim();
    }
}