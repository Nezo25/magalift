package com.magalift.shared.security;

import com.magalift.usuario.domain.Role;
import com.magalift.usuario.domain.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public final class UsuarioPrincipal implements UserDetails {

    private final Long id;
    private final String matricula;
    private final String nome;
    private final String senhaHash;
    private final Role role;
    private final boolean ativo;
    private final Collection<? extends GrantedAuthority> authorities;

    public UsuarioPrincipal(Usuario usuario) {
        this.id = usuario.getId();
        this.matricula = usuario.getMatricula();
        this.nome = usuario.getNome();
        this.senhaHash = usuario.getSenhaHash();
        this.role = usuario.getRole();
        this.ativo = usuario.isAtivo();
        this.authorities = List.of(new SimpleGrantedAuthority(usuario.getRole().asAuthority()));
    }

    public Long getId() {
        return id;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getNome() {
        return nome;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return matricula;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return ativo;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}
