# Documentación de Integración Completa: Angular 18 + Spring Boot 3 + Base de Datos

Este documento detalla la consolidación de la integración entre el frontend (**Angular 18 Standalone**) y el backend (**Spring Boot 3.3.4 / Java 21 / Spring Security + JWT / Spring Data JPA**), cubriendo los cuatro módulos principales (**Productos**, **Clientes**, **Ventas** y **Usuarios**), las validaciones en cliente y servidor, el manejo centralizado de errores, la verificación de rutas protegidas y las pruebas de integración ejecutadas.

---

## 1. Flujo Completo: Desde el Formulario Angular hasta la Base de Datos

El siguiente diagrama de secuencia muestra el recorrido exacto de una petición (por ejemplo, crear un equipo RAEE, registrar un cliente, emitir una venta o administrar usuarios), tanto en el camino exitoso como ante errores de validación o permisos:

```mermaid
sequenceDiagram
    autonumber
    actor Usuario
    participant Form as Formulario Angular<br/>(NgForm + Validaciones)
    participant Comp as Componente Angular<br/>(Productos/Clientes/Ventas/Usuarios)
    participant Svc as Servicio Angular<br/>(HttpClient / Observable)
    participant JwtInt as jwtInterceptor<br/>(Bearer Token)
    participant ErrInt as errorInterceptor<br/>(Manejo Global HTTP)
    participant Sec as Spring Security<br/>(CORS + JwtAuthFilter + @PreAuthorize)
    participant Ctrl as @RestController<br/>(@Valid @RequestBody)
    participant BSvc as @Service<br/>(@Transactional + Reglas Negocio)
    participant Repo as JpaRepository<br/>(Hibernate / JPA)
    participant DB as Base de Datos<br/>(MySQL / H2)

    Usuario->>Form: Llena campos y pulsa "Guardar"
    Form->>Form: Valida required, minlength, pattern, min, email
    alt Formulario inválido en Frontend
        Form-->>Usuario: Muestra bordes rojos (.is-invalid) y .invalid-feedback
    else Formulario válido
        Form->>Comp: (ngSubmit)="guardar(form)"
        Comp->>Svc: productoService.crear(payload)
        Svc->>JwtInt: HttpRequest (POST /api/productos)
        JwtInt->>JwtInt: Clona request y agrega header Authorization: Bearer <JWT>
        JwtInt->>ErrInt: Envía petición HTTP al backend
        ErrInt->>Sec: HTTP POST http://localhost:8080/api/productos
        Sec->>Sec: Valida origen CORS (localhost:4200)
        Sec->>Sec: JwtAuthenticationFilter valida firma y expiración del JWT
        Sec->>Sec: Evalúa @PreAuthorize (ROLE_ADMIN / ROLE_VENDEDOR)

        alt Sin token / Token expirado / Rol insuficiente
            Sec-->>ErrInt: 401 Unauthorized o 403 Forbidden (ErrorResponse JSON)
            ErrInt->>ErrInt: Si 401 -> authService.logout() y redirige a /login?expired=true
            ErrInt-->>Comp: Propaga HttpErrorResponse
            Comp-->>Usuario: Muestra alerta roja con mensaje amigable
        else Autorizado
            Sec->>Ctrl: Invoca método create(@Valid @RequestBody)
            Ctrl->>Ctrl: Ejecuta Jakarta Bean Validation (@NotBlank, @Email, @Min, @Size)
            alt Error de validación en Backend
                Ctrl-->>ErrInt: GlobalExceptionHandler -> 400 Bad Request + validationErrors
                ErrInt-->>Comp: parseApiError() extrae mensaje y mapa de errores por campo
                Comp-->>Usuario: Muestra alerta de error y resalta los campos observados
            else Datos válidos
                Ctrl->>BSvc: Ejecuta lógica transaccional (unicidad, stock, BCrypt)
                BSvc->>Repo: repository.save(entidad)
                Repo->>DB: INSERT / UPDATE / DELETE SQL
                DB-->>Repo: Registro persistido + ID autogenerado
                Repo-->>BSvc: Entidad guardada
                BSvc-->>Ctrl: Entidad / DTO (UsuarioResponse sin contraseña)
                Ctrl-->>Comp: 201 Created / 200 OK / 204 No Content (JSON)
                Comp-->>Usuario: Muestra alerta verde de confirmación y recarga tabla
            end
        end
    end
```

---

## 2. Módulos Integrados (Frontend + Backend + Base de Datos)

| Módulo | Componente Angular | Servicio Angular | Controlador Spring Boot | Servicio / Reglas de Negocio | Tabla en BD |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Productos (RAEE)** | `ProductosComponent` | `ProductoService` | `ProductoController` (`/api/productos`) | `ProductoService`: validaciones de precio/stock, asociación con categoría | `productos`, `categorias` |
| **Clientes** | `ClientesComponent` | `ClienteService` | `ClienteController` (`/api/clientes`) | `ClienteService`: unicidad de DNI/RUC (8-11 dígitos) y formato email/teléfono | `clientes` |
| **Ventas** | `VentasComponent` | `VentaService` | `VentaController` (`/api/ventas`) | `VentaService`: validación de cliente y stock disponible, cálculo de subtotales/total, descuento automático de stock y restauración al anular | `ventas`, `detalle_ventas` |
| **Usuarios** | `UsuariosComponent` | `UsuarioService` | `UsuarioController` (`/api/usuarios`) | `UsuarioService`: unicidad de username/email, encriptación BCrypt, DTO sin contraseña, bloqueo de auto-desactivación/eliminación | `usuarios` |
| **Autenticación** | `LoginComponent` | `AuthService` | `AuthController` (`/api/auth`) | `AuthenticationManager` + `JwtUtil`: emisión de JWT con rol y expiración | `usuarios` |

---

## 3. Validaciones Implementadas (Cliente Angular y Servidor Spring Boot)

### A. Validaciones en Formularios de Angular
Todos los formularios utilizan `FormsModule` (`NgForm`, `ngModel`, `novalidate`) con retroalimentación visual inmediata (`.is-invalid`, `.invalid-feedback`) y bloqueo del botón de envío (`[disabled]="form.invalid || guardando"`):

- **Login (`login.component.ts`):** `username` (`required`, `minlength="3"`), `password` (`required`, `minlength="4"`).
- **Productos (`productos.component.ts`):** `nombre` (`required`, `minlength="2"`, `maxlength="120"`), `precio` (`required`, `min="0"`), `stock` (`required`, `min="0"`), `estado` (`required`).
- **Clientes (`clientes.component.ts`):** `nombre` (`required`, `minlength="2"`), `identificacion` (`required`, `minlength="8"`, `maxlength="11"`, `pattern="^[0-9]{8,11}$"`), `email` (`email`), `telefono` (`pattern="^[0-9+() -]*$"`), `tipo` (`required`).
- **Ventas (`ventas.component.ts`):** selección obligatoria de cliente, validación de cantidad `> 0` y control en tiempo real de que la cantidad acumulada en el carrito no supere el stock disponible del producto.
- **Usuarios (`usuarios.component.ts`):** `username` (`required`, `minlength="3"`, `pattern="^[a-zA-Z0-9._-]+$"`), `email` (`required`, `email`), `password` (`required` al crear, `minlength="6"`), `rol` (`required`).

### B. Validaciones en Backend (Jakarta Bean Validation + Reglas de Negocio)
- Anotaciones en entidades y DTOs: `@NotBlank`, `@NotNull`, `@NotEmpty`, `@Size`, `@Min`, `@PositiveOrZero`, `@Email`, `@Pattern`.
- Validaciones de negocio en capa `@Service`:
  - `ClienteService`: impide duplicar DNI/RUC (`400 Bad Request`).
  - `VentaService`: valida existencia de cliente y producto, valida stock suficiente antes de emitir la venta y descuenta/restaura stock de forma `@Transactional`.
  - `UsuarioService`: valida unicidad de `username` y `email`, encripta con `BCryptPasswordEncoder` e impide que un administrador elimine o desactive su propia cuenta activa.

---

## 4. Manejo Centralizado de Errores del Backend

### Backend (`GlobalExceptionHandler.java`)
Todas las excepciones se serializan con la estructura estándar `ErrorResponse`:
```json
{
  "timestamp": "2026-11-17T22:30:00",
  "status": 400,
  "error": "Error de Validación",
  "message": "Uno o más campos contienen valores incorrectos o incompletos",
  "path": "/api/productos",
  "validationErrors": {
    "nombre": "El nombre del producto es obligatorio",
    "precio": "El precio no puede ser negativo"
  }
}
```

Códigos HTTP manejados explícitamente:
- `400 Bad Request`: `MethodArgumentNotValidException` (errores por campo), `BadRequestException` (reglas de negocio), `HttpMessageNotReadableException` (JSON inválido).
- `401 Unauthorized`: `BadCredentialsException` (credenciales incorrectas), `DisabledException` (cuenta desactivada).
- `403 Forbidden`: `AccessDeniedException` (rol insuficiente).
- `404 Not Found`: `ResourceNotFoundException`.
- `409 Conflict`: `DataIntegrityViolationException` (duplicados o llaves foráneas activas).
- `500 Internal Server Error`: excepciones no controladas.

### Frontend (`error.interceptor.ts` + `error.util.ts`)
- **`errorInterceptor`**: intercepta globalmente todas las respuestas HTTP erróneas. Si detecta `401 Unauthorized` en cualquier ruta protegida, cierra la sesión JWT (`authService.logout()`) y redirige automáticamente a `/login?expired=true`.
- **`parseApiError()` / `extraerMensajeError()`**: traduce errores de red (`status === 0`), errores de validación por campo (`validationErrors`) y mensajes de `ErrorResponse` en alertas claras mostradas en cada vista y modal.

---

## 5. Seguridad y Control de Acceso a Endpoints Protegidos

| Ruta / Endpoint | Sin Token | `ROLE_VENDEDOR` | `ROLE_ADMIN` | Protección Frontend |
| :--- | :---: | :---: | :---: | :--- |
| `POST /api/auth/login` | Permitido (`200` / `401`) | Permitido | Permitido | `/login` (pública) |
| `GET /api/usuarios/me` | Rechazado (`403`) | Permitido (`200`) | Permitido (`200`) | `authGuard` |
| `GET/POST/PUT /api/productos` | Rechazado (`403`) | Permitido | Permitido | `authGuard` |
| `DELETE /api/productos/{id}` | Rechazado (`403`) | Rechazado (`403`) | Permitido (`204`) | Botón oculto con `*ngIf="authService.isAdmin()"` |
| `GET/POST/PUT /api/clientes` | Rechazado (`403`) | Permitido | Permitido | `authGuard` |
| `DELETE /api/clientes/{id}` | Rechazado (`403`) | Rechazado (`403`) | Permitido (`204`) | Botón oculto con `*ngIf="authService.isAdmin()"` |
| `GET/POST /api/ventas` | Rechazado (`403`) | Permitido | Permitido | `authGuard` |
| `DELETE /api/ventas/{id}` | Rechazado (`403`) | Rechazado (`403`) | Permitido (`204`) | Botón oculto con `*ngIf="authService.isAdmin()"` |
| `GET/POST/PUT/PATCH/DELETE /api/usuarios/**` | Rechazado (`403`) | Rechazado (`403`) | Permitido | `authGuard` + `adminGuard` (`/usuarios`) |

---

## 6. Errores Detectados y Corregidos Durante la Integración y Pruebas

1. **Ausencia del módulo CRUD de Usuarios:** Solo existía autenticación (`/api/auth`). Se implementó `UsuarioController`, `UsuarioService`, DTOs (`UsuarioResponse`, `UsuarioCreateRequest`, `UsuarioUpdateRequest`), `UsuarioService` en Angular, `adminGuard` y `UsuariosComponent`.
2. **Falta de control de stock en Ventas:** `VentaService.guardar()` no verificaba stock disponible ni descontaba el stock al vender. Se añadió validación estricta de stock, descuento transaccional al crear y restauración automática al anular una venta.
3. **Falta de validación de cliente duplicado en servicio:** Guardar una identificación repetida arrojaba error SQL `500`. Se agregó validación previa en `ClienteService` (`400 Bad Request`) y un manejador global de `DataIntegrityViolationException` (`409 Conflict`).
4. **Falta de manejo de cuentas inactivas en login:** Se añadió manejador de `DisabledException` en `GlobalExceptionHandler` para devolver `401 Unauthorized` con mensaje claro ("Cuenta Inactiva").
5. **Falta de manejo de errores HTTP en componentes Angular:** `ProductosComponent` y `ClientesComponent` no tenían callbacks `error:` ni alertas de error; además no existía interceptor de errores. Se incorporó `errorInterceptor`, `error.util.ts` y manejo completo de errores y validaciones en todos los componentes.
6. **Validación de stock acumulado en carrito de Ventas:** En `VentasComponent`, agregar el mismo producto varias veces permitía superar el stock real. Se consolidó el carrito por producto calculando el stock disponible restante en tiempo real.

---

## 7. Resultados de Pruebas de Integración

- **Backend (`.\mvnw.cmd test` con perfil `h2`):**
  - `FinalApplicationTests`: 1/1 OK
  - `ProductoServiceTest`: 1/1 OK
  - `ProyectoCompletoIntegrationTest`: 3/3 OK (CRUD JPA Clientes, Productos y Ventas)
  - `SecurityAndValidationTest`: 5/5 OK (JWT, 401, 403, validaciones 400 y roles)
  - `IntegracionCompletaModulosTest`: 3/3 OK (endpoints protegidos, CRUD completo de usuarios con BCrypt + bloqueo por desactivación, y flujo integrado Cliente + Producto + Venta con verificación de persistencia y control/restauración de stock en BD)
  - **Total: 13 pruebas ejecutadas, 0 fallos, 0 errores.**
- **Frontend (`npm run build` en `frontend/`):**
  - Compilación de producción completada sin errores de TypeScript ni plantillas Angular.

