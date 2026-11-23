package com.example.demo.service;

import com.example.demo.dto.UsuarioCreateRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.dto.UsuarioUpdateRequest;
import com.example.demo.entity.Usuario;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll()
                .stream()
                .map(UsuarioResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public UsuarioResponse buscarPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        return UsuarioResponse.fromEntity(usuario);
    }

    public UsuarioResponse buscarPorUsername(String username) {
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByUsername(username)) {
            throw new BadRequestException("El nombre de usuario '" + username + "' ya está registrado.");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new BadRequestException("El correo electrónico '" + email + "' ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        usuario.setEmail(email);
        usuario.setRol(request.getRol());
        usuario.setActivo(request.getActivo() == null || request.getActivo());

        Usuario guardado = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(guardado);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request, String currentUsername) {
        Usuario existente = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se puede actualizar. Usuario no encontrado con ID: " + id));

        String nuevoUsername = request.getUsername().trim();
        String nuevoEmail = request.getEmail().trim().toLowerCase();

        if (!existente.getUsername().equalsIgnoreCase(nuevoUsername)
                && usuarioRepository.existsByUsername(nuevoUsername)) {
            throw new BadRequestException("El nombre de usuario '" + nuevoUsername + "' ya está en uso.");
        }

        if (!existente.getEmail().equalsIgnoreCase(nuevoEmail)
                && usuarioRepository.existsByEmail(nuevoEmail)) {
            throw new BadRequestException("El correo electrónico '" + nuevoEmail + "' ya está en uso.");
        }

        boolean nuevoEstado = request.getActivo() == null ? existente.isActivo() : request.getActivo();
        if (existente.getUsername().equals(currentUsername) && !nuevoEstado) {
            throw new BadRequestException("No puedes desactivar tu propia cuenta de usuario activa.");
        }

        existente.setUsername(nuevoUsername);
        existente.setEmail(nuevoEmail);
        existente.setRol(request.getRol());
        existente.setActivo(nuevoEstado);

        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            if (request.getPassword().trim().length() < 6) {
                throw new BadRequestException("La nueva contraseña debe tener al menos 6 caracteres.");
            }
            existente.setPassword(passwordEncoder.encode(request.getPassword().trim()));
        }

        Usuario actualizado = usuarioRepository.save(existente);
        return UsuarioResponse.fromEntity(actualizado);
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, boolean activo, String currentUsername) {
        Usuario existente = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        if (existente.getUsername().equals(currentUsername) && !activo) {
            throw new BadRequestException("No puedes desactivar tu propia cuenta de usuario.");
        }

        existente.setActivo(activo);
        Usuario actualizado = usuarioRepository.save(existente);
        return UsuarioResponse.fromEntity(actualizado);
    }

    @Transactional
    public void eliminar(Long id, String currentUsername) {
        Usuario existente = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se puede eliminar. Usuario no encontrado con ID: " + id));

        if (existente.getUsername().equals(currentUsername)) {
            throw new BadRequestException("No puedes eliminar tu propia cuenta mientras tienes sesión activa.");
        }

        usuarioRepository.delete(existente);
    }
}

