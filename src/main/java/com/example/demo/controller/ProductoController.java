package com.example.demo.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.PageResponse;
import com.example.demo.entity.Producto;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.ProductoService;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "2. Productos (RAEE)", description = "Gestión de inventario de equipos electrónicos, paginación y filtros")
public class ProductoController {

    @Autowired
    private ProductoService service;

    // 1. INDEX - Listar todos los productos (Acceso: ADMIN y VENDEDOR)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Listar todos los productos", description = "Retorna la lista completa de equipos RAEE registrados.")
    @ApiResponse(responseCode = "200", description = "Lista obtenida correctamente")
    public List<Producto> index() {
        return service.listar();
    }

    // 1B. PAGINADO - Listar productos paginados con filtros y ordenamiento
    @GetMapping("/paginado")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(
            summary = "Listar productos paginados",
            description = "Retorna una página de productos con soporte de búsqueda por texto, filtro por estado, tamaño de página y ordenamiento."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de productos obtenida correctamente"),
            @ApiResponse(responseCode = "403", description = "No autenticado o sin permisos")
    })
    public ResponseEntity<PageResponse<Producto>> listarPaginado(
            @Parameter(description = "Número de página (base 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (1-100)", example = "5")
            @RequestParam(defaultValue = "5") int size,
            @Parameter(description = "Campo de ordenamiento (id, nombre, marca, precio, stock, estado, fechaRegistro)", example = "id")
            @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Dirección de ordenamiento (asc o desc)", example = "desc")
            @RequestParam(defaultValue = "desc") String sortDir,
            @Parameter(description = "Texto de búsqueda por nombre, marca o modelo")
            @RequestParam(required = false) String search,
            @Parameter(description = "Filtro por estado (RECIBIDO, OPERATIVO, EN_MANTENIMIENTO, BAJA)")
            @RequestParam(required = false) String estado) {
        return ResponseEntity.ok(service.listarPaginado(page, size, sortBy, sortDir, search, estado));
    }

    // 2. SHOW - Obtener detalle de un producto por ID (Acceso: ADMIN y VENDEDOR)
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Obtener producto por ID", description = "Busca un equipo RAEE específico por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<Producto> show(@PathVariable Long id) {
        Producto producto = service.buscarPorId(id);
        if (producto == null) {
            throw new ResourceNotFoundException("Producto no encontrado con el ID: " + id);
        }
        return ResponseEntity.ok(producto);
    }

    // 3. CREATE - Registrar nuevo producto con validaciones (Acceso: ADMIN y VENDEDOR)
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Registrar nuevo producto", description = "Crea un equipo RAEE aplicando validaciones Jakarta Bean Validation.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o incompletos")
    })
    public ResponseEntity<Producto> create(@Valid @RequestBody Producto producto) {
        Producto creado = service.guardar(producto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    // 4. UPDATE - Actualizar producto existente con validaciones (Acceso: ADMIN y VENDEDOR)
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Actualizar producto existente", description = "Actualiza los datos de un equipo RAEE existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<Producto> update(@PathVariable Long id, @Valid @RequestBody Producto producto) {
        Producto existente = service.buscarPorId(id);
        if (existente == null) {
            throw new ResourceNotFoundException("No se puede actualizar. Producto no encontrado con ID: " + id);
        }
        producto.setId(id);
        Producto actualizado = service.guardar(producto);
        return ResponseEntity.ok(actualizado);
    }

    // 5. DELETE - Eliminar producto (Acceso exclusivo: ADMIN)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar producto (Solo ADMIN)", description = "Elimina un equipo RAEE del inventario.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado para rol VENDEDOR"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Producto existente = service.buscarPorId(id);
        if (existente == null) {
            throw new ResourceNotFoundException("No se puede eliminar. Producto no encontrado con ID: " + id);
        }
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    // --- Consultas Avanzadas y Filtros ---

    @GetMapping("/estado/{estado}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Buscar productos por estado")
    public List<Producto> buscarPorEstado(@PathVariable String estado) {
        return service.buscarPorEstado(estado);
    }

    @GetMapping("/categoria/{nombreCat}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Buscar productos por categoría")
    public List<Producto> buscarPorCategoria(@PathVariable String nombreCat) {
        return service.buscarPorCategoria(nombreCat);
    }

    @GetMapping("/buscar/estado-marca")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Buscar productos por estado y marca")
    public List<Producto> buscarPorEstadoYMarca(@RequestParam String estado, @RequestParam String marca) {
        return service.buscarPorEstadoYMarca(estado, marca);
    }

    @GetMapping("/buscar/precio")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR')")
    @Operation(summary = "Buscar productos por rango de precio")
    public List<Producto> buscarPorRangoPrecio(@RequestParam Double min, @RequestParam Double max) {
        return service.buscarPorRangoPrecio(min, max);
    }
}
