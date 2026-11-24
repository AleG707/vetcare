package com.vetcare.pacientes.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.vetcare.common.security.Rol;
import com.vetcare.pacientes.model.Usuario;

public interface UsuarioRepository extends MongoRepository<Usuario, String> {

	Optional<Usuario> findByCorreoIgnoreCase(String correo);

	boolean existsByCorreoIgnoreCase(String correo);

	Page<Usuario> findByRolAndActivo(Rol rol, boolean activo, Pageable pageable);

	Page<Usuario> findByRol(Rol rol, Pageable pageable);

	Page<Usuario> findByActivo(boolean activo, Pageable pageable);
}

