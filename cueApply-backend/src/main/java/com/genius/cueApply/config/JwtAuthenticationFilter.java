package com.genius.cueApply.config;

import com.genius.cueApply.service.AuthTokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final AuthTokenService tokenService;

    public JwtAuthenticationFilter(AuthTokenService tokenService){
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
            ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if(authHeader != null && authHeader.startsWith("Bearer ")){
            String token = authHeader.substring(7).trim();

            if(!token.isEmpty() && SecurityContextHolder.getContext().getAuthentication()==null){
                try{
                    Claims claims = tokenService.parseAndValidate(token);
                    String email = claims.getSubject();
                    String candidateId = claims.get("candidateId", String.class);

                    if(email != null && !email.isBlank()){
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        email,
                                        null,
                                        List.of(new SimpleGrantedAuthority("ROLE_USER")));
                        authentication.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request));
                        request.setAttribute("candidateId", candidateId);

                        SecurityContextHolder.getContext().setAuthentication(authentication);

                    }
                }catch(JwtException | IllegalArgumentException ex){
                    SecurityContextHolder.clearContext();
                }
            }
        }
     filterChain.doFilter(request, response);
    }
}
