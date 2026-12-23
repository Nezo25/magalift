package com.magalift.auth.service;

import com.magalift.auth.dto.LoginRequest;
import com.magalift.auth.dto.LoginResponse;
import com.magalift.shared.security.JwtService;
import com.magalift.shared.security.UsuarioPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse autenticar(LoginRequest request) {
        String matriculaNormalizada = request.matricula().trim().toUpperCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(matriculaNormalizada, request.senha())
        );

        UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
        String token = jwtService.gerarToken(principal);

        return LoginResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                principal.getId(),
                principal.getMatricula(),
                principal.getNome(),
                principal.getRole()
        );
    }
}
