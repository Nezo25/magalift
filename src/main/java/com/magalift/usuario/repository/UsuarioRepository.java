package com.magalift.usuario.repository;

import com.magalift.usuario.domain.Role;
import com.magalift.usuario.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByMatricula(String matricula);

    Optional<Usuario> findByMatriculaAndAtivoTrue(String matricula);

    List<Usuario> findAllByRoleAndAtivoTrue(Role role);
}
