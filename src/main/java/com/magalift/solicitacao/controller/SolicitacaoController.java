package com.magalift.solicitacao.controller;

import com.magalift.shared.security.UsuarioPrincipal;
import com.magalift.solicitacao.dto.CriarSolicitacaoRequest;
import com.magalift.solicitacao.dto.SolicitacaoResponse;
import com.magalift.solicitacao.service.SolicitacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/solicitacoes")
public class SolicitacaoController {

    private final SolicitacaoService solicitacaoService;

    public SolicitacaoController(SolicitacaoService solicitacaoService) {
        this.solicitacaoService = solicitacaoService;
    }

    @PostMapping
    @PreAuthorize("hasRole('MOVIMENTADOR')")
    public ResponseEntity<SolicitacaoResponse> criar(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody CriarSolicitacaoRequest request
    ) {
        SolicitacaoResponse criada = solicitacaoService.criarSolicitacao(principal.getMatricula(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping("/ativas")
    public ResponseEntity<List<SolicitacaoResponse>> listarAtivas() {
        return ResponseEntity.ok(solicitacaoService.listarAtivas());
    }

    @PatchMapping("/{id}/assumir")
    @PreAuthorize("hasRole('OPERADOR_EMPILHADEIRA')")
    public ResponseEntity<SolicitacaoResponse> assumir(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(solicitacaoService.assumirSolicitacao(id, principal.getMatricula()));
    }

    @PatchMapping("/{id}/concluir")
    @PreAuthorize("hasRole('OPERADOR_EMPILHADEIRA')")
    public ResponseEntity<SolicitacaoResponse> concluir(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(solicitacaoService.concluirSolicitacao(id, principal.getMatricula()));
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('MOVIMENTADOR')")
    public ResponseEntity<SolicitacaoResponse> cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(solicitacaoService.cancelarSolicitacao(id, principal.getMatricula()));
    }
}
