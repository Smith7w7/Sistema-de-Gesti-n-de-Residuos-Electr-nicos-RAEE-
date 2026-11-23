package com.example.demo;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.demo.entity.Cliente;
import com.example.demo.entity.Producto;
import com.example.demo.entity.Usuario;
import com.example.demo.entity.Venta;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.VentaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
public class IntegracionCompletaModulosTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private VentaRepository ventaRepository;

    private String obtenerToken(String username, String password) throws Exception {
        String json = String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    @Test
    @DisplayName("1. Endpoints protegidos: verificación sin token y control de roles (ADMIN vs VENDEDOR)")
    public void testAccesoEndpointsProtegidos() throws Exception {
        // Sin token: todos los módulos protegidos rechazan el acceso
        mockMvc.perform(get("/api/productos")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/clientes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ventas")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios")).andExpect(status().isForbidden());

        // Con token de VENDEDOR: puede consultar su perfil y módulos operativos, pero NO /api/usuarios
        String tokenVendedor = obtenerToken("vendedor", "vendedor123");
        mockMvc.perform(get("/api/usuarios/me")
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("vendedor"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Acceso Denegado"));

        // Con token de ADMIN: tiene acceso al módulo de usuarios
        String tokenAdmin = obtenerToken("admin", "admin123");
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("2. Integración Módulo Usuarios: validaciones, persistencia BCrypt, desactivación y borrado")
    public void testIntegracionModuloUsuarios() throws Exception {
        String tokenAdmin = obtenerToken("admin", "admin123");

        // 2.1 Validación de campos inválidos -> 400 Bad Request
        String invalidoJson = """
            {
                "username": "ab",
                "password": "123",
                "email": "correo-invalido",
                "rol": "ROLE_VENDEDOR"
            }
        """;
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidoJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.username").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists());

        // 2.2 Creación válida -> 201 Created y verificación en BD
        String nuevoUsuarioJson = """
            {
                "username": "tecnico.raee",
                "password": "claveSegura123",
                "email": "tecnico@raee.edu.pe",
                "rol": "ROLE_VENDEDOR",
                "activo": true
            }
        """;
        MvcResult createResult = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevoUsuarioJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("tecnico.raee"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        Long userId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Verificar persistencia real y hash BCrypt en base de datos
        Usuario enBd = usuarioRepository.findById(userId).orElseThrow();
        assertEquals("tecnico.raee", enBd.getUsername());
        assertTrue(enBd.getPassword().startsWith("$2a$"), "La contraseña debe estar encriptada con BCrypt en BD");

        // 2.3 Actualización -> 200 OK
        String updateJson = """
            {
                "username": "tecnico.raee",
                "email": "tecnico.actualizado@raee.edu.pe",
                "rol": "ROLE_VENDEDOR",
                "activo": true
            }
        """;
        mockMvc.perform(put("/api/usuarios/" + userId)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("tecnico.actualizado@raee.edu.pe"));

        // 2.4 Desactivar usuario y comprobar que ya no puede hacer login (401 Cuenta Inactiva)
        mockMvc.perform(patch("/api/usuarios/" + userId + "/estado")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tecnico.raee\",\"password\":\"claveSegura123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Cuenta Inactiva"));

        // 2.5 Eliminar usuario y verificar en BD
        mockMvc.perform(delete("/api/usuarios/" + userId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        assertFalse(usuarioRepository.findById(userId).isPresent());
    }

    @Test
    @DisplayName("3. Integración Productos, Clientes y Ventas: flujo completo con control y restauración de stock")
    public void testFlujoCompletoProductoClienteVentaYPersistencia() throws Exception {
        String tokenAdmin = obtenerToken("admin", "admin123");
        String tokenVendedor = obtenerToken("vendedor", "vendedor123");

        // 3.1 Crear Cliente vía REST (como VENDEDOR)
        String clienteJson = """
            {
                "nombre": "EcoTech Integración SAC",
                "identificacion": "20554433221",
                "email": "compras@ecotech.pe",
                "telefono": "987111222",
                "tipo": "JURIDICO"
            }
        """;
        MvcResult cliRes = mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clienteJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        Long clienteId = objectMapper.readTree(cliRes.getResponse().getContentAsString()).get("id").asLong();

        // 3.2 Verificar rechazo de identificación duplicada -> 400 Bad Request
        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clienteJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        // Verificar cliente en BD
        Cliente cliBd = clienteRepository.findById(clienteId).orElseThrow();
        assertEquals("EcoTech Integración SAC", cliBd.getNombre());

        // 3.3 Crear Producto vía REST (stock inicial = 5)
        String productoJson = """
            {
                "nombre": "Switch Cisco Catalyst 2960",
                "marca": "Cisco",
                "modelo": "WS-C2960",
                "estado": "OPERATIVO",
                "precio": 350.0,
                "stock": 5
            }
        """;
        MvcResult prodRes = mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        Long productoId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        // 3.4 Intentar emitir Venta superando el stock disponible (cantidad 10 > 5) -> 400 Bad Request
        String ventaExcesoStockJson = String.format("""
            {
                "cliente": { "id": %d },
                "estado": "PAGADA",
                "total": 3500.0,
                "detalles": [
                    {
                        "producto": { "id": %d },
                        "cantidad": 10,
                        "precioUnitario": 350.0,
                        "subtotal": 3500.0
                    }
                ]
            }
        """, clienteId, productoId);

        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ventaExcesoStockJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Stock insuficiente")));

        // Comprobar que el stock NO se alteró tras el fallo
        assertEquals(5, productoRepository.findById(productoId).orElseThrow().getStock());

        // 3.5 Emitir Venta válida (cantidad 2) -> 201 Created
        String ventaValidaJson = String.format("""
            {
                "cliente": { "id": %d },
                "estado": "PAGADA",
                "total": 700.0,
                "detalles": [
                    {
                        "producto": { "id": %d },
                        "cantidad": 2,
                        "precioUnitario": 350.0,
                        "subtotal": 700.0
                    }
                ]
            }
        """, clienteId, productoId);

        MvcResult ventaRes = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ventaValidaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(700.0))
                .andReturn();
        Long ventaId = objectMapper.readTree(ventaRes.getResponse().getContentAsString()).get("id").asLong();

        // Verificar persistencia de la venta y descuento de stock (5 - 2 = 3)
        Venta ventaBd = ventaRepository.findById(ventaId).orElseThrow();
        assertEquals(700.0, ventaBd.getTotal());
        Producto prodPostVenta = productoRepository.findById(productoId).orElseThrow();
        assertEquals(3, prodPostVenta.getStock());

        // 3.6 VENDEDOR no puede anular ventas -> 403 Forbidden
        mockMvc.perform(delete("/api/ventas/" + ventaId)
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());

        // 3.7 ADMIN anula la venta -> 204 No Content y stock se restaura (3 + 2 = 5)
        mockMvc.perform(delete("/api/ventas/" + ventaId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        assertFalse(ventaRepository.findById(ventaId).isPresent());
        assertEquals(5, productoRepository.findById(productoId).orElseThrow().getStock());

        // Limpieza de registros de prueba
        mockMvc.perform(delete("/api/productos/" + productoId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/clientes/" + clienteId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }
}

