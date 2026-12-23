package com.magalift.operador.controller;

import com.magalift.operador.dto.AlterarStatusOperadorRequest;
import com.magalift.operador.dto.OperadorStatusResponse;
import com.magalift.operador.dto.StatusGeralOperadoresResponse;
import com.magalift.operador.service.OperadorStatusService;
import com.magalift.shared.security.UsuarioPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operadores")
public class OperadorStatusController {

    private final OperadorStatusService operadorStatusService;

    public OperadorStatusController(OperadorStatusService operadorStatusService) {
        this.operadorStatusService = operadorStatusService;
    }

    @GetMapping("/status-geral")
    public ResponseEntity<StatusGeralOperadoresResponse> consultarStatusGeral() {
        return ResponseEntity.ok(operadorStatusService.consultarStatusGeral());
    }

    @PatchMapping("/me/status")
    @PreAuthorize("hasRole('OPERADOR_EMPILHADEIRA')")
    public ResponseEntity<OperadorStatusResponse> alterarMeuStatus(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody AlterarStatusOperadorRequest request
    ) {
        OperadorStatusResponse response = operadorStatusService.alterarMeuStatus(principal.getMatricula(), request);
        return ResponseEntity.ok(response);
    }
}
