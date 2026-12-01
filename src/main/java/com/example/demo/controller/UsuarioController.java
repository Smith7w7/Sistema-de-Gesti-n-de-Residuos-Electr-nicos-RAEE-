package com.example.demo.controller;

import com.example.demo.dto.UsuarioCreateRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.dto.UsuarioUpdateRequest;
import com.example.demo.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "6. Usuarios", description = "Gestión de cuentas y roles de acceso (Exclusivo ADMIN)")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    // Perfil del usuario autenticado (Acceso: ADMIN y VENDEDOR)
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    public ResponseEntity<UsuarioResponse> me(Authentication authentication) {
        return ResponseEntity.ok(usuarioService.buscarPorUsername(authentication.getName()));
    }

    // 1. INDEX - Listar todos los usuarios (Acceso exclusivo: ADMIN)
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResponse> index() {
        return usuarioService.listar();
    }

    // 2. SHOW - Obtener detalle de usuario por ID (Acceso exclusivo: ADMIN)
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> show(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    // 3. CREATE - Crear nuevo usuario (Acceso exclusivo: ADMIN)
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> create(@Valid @RequestBody UsuarioCreateRequest request) {
        UsuarioResponse creado = usuarioService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    // 4. UPDATE - Actualizar usuario existente (Acceso exclusivo: ADMIN)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequest request,
            Authentication authentication) {
        UsuarioResponse actualizado = usuarioService.actualizar(id, request, authentication.getName());
        return ResponseEntity.ok(actualizado);
    }

    // 5. PATCH - Activar o desactivar cuenta de usuario (Acceso exclusivo: ADMIN)
    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            Authentication authentication) {
        boolean activo = Boolean.TRUE.equals(body.get("activo"));
        UsuarioResponse actualizado = usuarioService.cambiarEstado(id, activo, authentication.getName());
        return ResponseEntity.ok(actualizado);
    }

    // 6. DELETE - Eliminar usuario (Acceso exclusivo: ADMIN)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        usuarioService.eliminar(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}

