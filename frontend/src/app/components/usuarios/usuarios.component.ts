import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { UsuarioService } from '../../services/usuario.service';
import { AuthService } from '../../core/services/auth.service';
import { UsuarioGestion } from '../../models/usuario.model';
import { extraerMensajeError, parseApiError } from '../../core/utils/error.util';

@Component({
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h2 class="fw-bold mb-1">Gestión de Usuarios y Roles</h2>
          <p class="text-muted mb-0">Administración de cuentas de acceso (Administradores y Vendedores).</p>
        </div>
        <button class="btn btn-primary d-flex align-items-center gap-2" (click)="nuevoRegistro()">
          <i class="bi bi-person-plus-fill"></i> Nuevo Usuario
        </button>
      </div>

      <!-- Barra de Filtros -->
      <div class="custom-card mb-4">
        <div class="card-body p-3">
          <div class="row g-2 align-items-center">
            <div class="col-md-6">
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-search"></i></span>
                <input
                  type="text"
                  class="form-control"
                  placeholder="Buscar por usuario o correo..."
                  [(ngModel)]="filtroTexto"
                  (input)="filtrar()"
                />
              </div>
            </div>
            <div class="col-md-4">
              <select class="form-select" [(ngModel)]="filtroRol" (change)="filtrar()">
                <option value="">Todos los Roles</option>
                <option value="ROLE_ADMIN">Administrador</option>
                <option value="ROLE_VENDEDOR">Vendedor</option>
              </select>
            </div>
            <div class="col-md-2 text-end text-muted small">
              Total: <strong>{{ usuariosFiltrados.length }}</strong> usuarios
            </div>
          </div>
        </div>
      </div>

      <!-- Alertas de Confirmación y Error -->
      <div class="alert alert-success alert-dismissible fade show" *ngIf="mensajeExito">
        <i class="bi bi-check-circle-fill me-2"></i>{{ mensajeExito }}
        <button type="button" class="btn-close" (click)="mensajeExito = ''"></button>
      </div>

      <div class="alert alert-danger alert-dismissible fade show" *ngIf="mensajeError">
        <i class="bi bi-exclamation-triangle-fill me-2"></i>{{ mensajeError }}
        <button type="button" class="btn-close" (click)="mensajeError = ''"></button>
      </div>

      <!-- Tabla de Usuarios -->
      <div class="custom-card">
        <div class="table-responsive">
          <table class="table table-hover align-middle mb-0">
            <thead class="table-light">
              <tr>
                <th>ID</th>
                <th>Usuario</th>
                <th>Correo Electrónico</th>
                <th>Rol</th>
                <th class="text-center">Estado</th>
                <th class="text-end">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let u of usuariosFiltrados" [class.table-secondary]="!u.activo">
                <td><span class="text-muted small">#{{ u.id }}</span></td>
                <td>
                  <div class="fw-semibold">
                    {{ u.username }}
                    <span *ngIf="esUsuarioActual(u)" class="badge bg-info text-dark ms-1">Tú</span>
                  </div>
                </td>
                <td><i class="bi bi-envelope me-1 text-muted"></i>{{ u.email }}</td>
                <td>
                  <span class="badge rounded-pill" [ngClass]="u.rol === 'ROLE_ADMIN' ? 'bg-danger' : 'bg-primary'">
                    {{ u.rol === 'ROLE_ADMIN' ? 'ADMINISTRADOR' : 'VENDEDOR' }}
                  </span>
                </td>
                <td class="text-center">
                  <span class="badge" [ngClass]="u.activo ? 'bg-success' : 'bg-secondary'">
                    {{ u.activo ? 'ACTIVO' : 'INACTIVO' }}
                  </span>
                </td>
                <td class="text-end">
                  <div class="btn-group btn-group-sm">
                    <button class="btn btn-outline-secondary" (click)="editar(u)" title="Editar usuario">
                      <i class="bi bi-pencil"></i>
                    </button>
                    <button
                      class="btn"
                      [ngClass]="u.activo ? 'btn-outline-warning' : 'btn-outline-success'"
                      [disabled]="esUsuarioActual(u)"
                      (click)="toggleEstado(u)"
                      [title]="esUsuarioActual(u) ? 'No puedes desactivar tu propia cuenta' : (u.activo ? 'Desactivar cuenta' : 'Activar cuenta')"
                    >
                      <i class="bi" [ngClass]="u.activo ? 'bi-person-slash' : 'bi-person-check'"></i>
                    </button>
                    <button
                      class="btn btn-outline-danger"
                      [disabled]="esUsuarioActual(u)"
                      (click)="eliminar(u)"
                      [title]="esUsuarioActual(u) ? 'No puedes eliminar tu propia cuenta' : 'Eliminar usuario'"
                    >
                      <i class="bi bi-trash"></i>
                    </button>
                  </div>
                </td>
              </tr>
              <tr *ngIf="usuariosFiltrados.length === 0">
                <td colspan="6" class="text-center py-4 text-muted">
                  No se encontraron usuarios con los criterios seleccionados.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Modal Crear / Editar Usuario -->
      <div class="modal-backdrop fade show" *ngIf="mostrarModal"></div>
      <div class="modal fade show d-block" *ngIf="mostrarModal" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered">
          <div class="modal-content border-0 shadow-lg">
            <div class="modal-header bg-dark text-white">
              <h5 class="modal-title">
                {{ usuarioForm.id ? 'Editar Usuario' : 'Registrar Nuevo Usuario' }}
              </h5>
              <button type="button" class="btn-close btn-close-white" (click)="cerrarModal()"></button>
            </div>
            <form #usrForm="ngForm" (ngSubmit)="guardar(usrForm)" novalidate>
              <div class="modal-body p-4">
                <div class="alert alert-danger py-2 small" *ngIf="mensajeErrorModal">
                  <i class="bi bi-exclamation-circle-fill me-1"></i>{{ mensajeErrorModal }}
                </div>

                <div class="mb-3">
                  <label class="form-label fw-semibold">Nombre de Usuario *</label>
                  <input
                    type="text"
                    class="form-control"
                    name="username"
                    [(ngModel)]="usuarioForm.username"
                    required
                    minlength="3"
                    maxlength="50"
                    pattern="^[a-zA-Z0-9._-]+$"
                    #usernameField="ngModel"
                    [class.is-invalid]="(usernameField.invalid && (usernameField.touched || usrForm.submitted)) || erroresCampo['username']"
                    placeholder="Ej: jperez"
                  />
                  <div class="invalid-feedback" *ngIf="usernameField.errors?.['required']">El nombre de usuario es obligatorio.</div>
                  <div class="invalid-feedback" *ngIf="usernameField.errors?.['minlength']">Debe tener al menos 3 caracteres.</div>
                  <div class="invalid-feedback" *ngIf="usernameField.errors?.['pattern']">Solo se permiten letras, números, puntos y guiones (sin espacios).</div>
                  <div class="invalid-feedback d-block" *ngIf="erroresCampo['username']">{{ erroresCampo['username'] }}</div>
                </div>

                <div class="mb-3">
                  <label class="form-label fw-semibold">Correo Electrónico *</label>
                  <input
                    type="email"
                    class="form-control"
                    name="email"
                    [(ngModel)]="usuarioForm.email"
                    required
                    email
                    #emailField="ngModel"
                    [class.is-invalid]="(emailField.invalid && (emailField.touched || usrForm.submitted)) || erroresCampo['email']"
                    placeholder="usuario@raee.edu.pe"
                  />
                  <div class="invalid-feedback" *ngIf="emailField.errors?.['required']">El correo electrónico es obligatorio.</div>
                  <div class="invalid-feedback" *ngIf="emailField.errors?.['email']">Ingrese un formato de correo válido.</div>
                  <div class="invalid-feedback d-block" *ngIf="erroresCampo['email']">{{ erroresCampo['email'] }}</div>
                </div>

                <div class="mb-3">
                  <label class="form-label fw-semibold">
                    Contraseña {{ usuarioForm.id ? '(dejar vacío para mantener la actual)' : '*' }}
                  </label>
                  <input
                    type="password"
                    class="form-control"
                    name="password"
                    [(ngModel)]="usuarioForm.password"
                    [required]="!usuarioForm.id"
                    minlength="6"
                    #passField="ngModel"
                    [class.is-invalid]="(passField.invalid && (passField.touched || usrForm.submitted)) || erroresCampo['password']"
                    placeholder="Mínimo 6 caracteres"
                  />
                  <div class="invalid-feedback" *ngIf="passField.errors?.['required']">La contraseña es obligatoria para nuevos usuarios.</div>
                  <div class="invalid-feedback" *ngIf="passField.errors?.['minlength']">La contraseña debe tener al menos 6 caracteres.</div>
                  <div class="invalid-feedback d-block" *ngIf="erroresCampo['password']">{{ erroresCampo['password'] }}</div>
                </div>

                <div class="row g-2 align-items-center">
                  <div class="col-md-7">
                    <label class="form-label fw-semibold">Rol de Acceso *</label>
                    <select class="form-select" name="rol" [(ngModel)]="usuarioForm.rol" required>
                      <option value="ROLE_VENDEDOR">Vendedor (Operaciones CRUD sin eliminación)</option>
                      <option value="ROLE_ADMIN">Administrador (Control total)</option>
                    </select>
                  </div>
                  <div class="col-md-5 pt-4">
                    <div class="form-check form-switch">
                      <input
                        class="form-check-input"
                        type="checkbox"
                        id="activoSwitch"
                        name="activo"
                        [(ngModel)]="usuarioForm.activo"
                        [disabled]="esUsuarioActual(usuarioForm)"
                      />
                      <label class="form-check-label fw-semibold" for="activoSwitch">
                        {{ usuarioForm.activo ? 'Cuenta Activa' : 'Cuenta Inactiva' }}
                      </label>
                    </div>
                  </div>
                </div>
              </div>
              <div class="modal-footer bg-light">
                <button type="button" class="btn btn-secondary" (click)="cerrarModal()" [disabled]="guardando">Cancelar</button>
                <button type="submit" class="btn btn-success px-4" [disabled]="usrForm.invalid || guardando">
                  <span *ngIf="guardando" class="spinner-border spinner-border-sm me-2"></span>
                  {{ usuarioForm.id ? 'Actualizar' : 'Guardar' }}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  `
})
export class UsuariosComponent implements OnInit {
  usuarios: UsuarioGestion[] = [];
  usuariosFiltrados: UsuarioGestion[] = [];

  filtroTexto = '';
  filtroRol = '';
  mensajeExito = '';
  mensajeError = '';
  mensajeErrorModal = '';
  erroresCampo: Record<string, string> = {};
  mostrarModal = false;
  guardando = false;

  usuarioForm: UsuarioGestion = {
    username: '',
    email: '',
    password: '',
    rol: 'ROLE_VENDEDOR',
    activo: true
  };

  constructor(private usuarioService: UsuarioService, public authService: AuthService) {}

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.usuarioService.listar().subscribe({
      next: (data) => {
        this.usuarios = data;
        this.filtrar();
      },
      error: (err) => {
        this.mensajeError = extraerMensajeError(err, 'No se pudo cargar la lista de usuarios.');
      }
    });
  }

  filtrar(): void {
    const q = this.filtroTexto.trim().toLowerCase();
    this.usuariosFiltrados = this.usuarios.filter(u => {
      const matchTexto = !q ||
        u.username.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q);
      const matchRol = !this.filtroRol || u.rol === this.filtroRol;
      return matchTexto && matchRol;
    });
  }

  esUsuarioActual(u: UsuarioGestion): boolean {
    return !!u.username && u.username === this.authService.currentUserValue?.username;
  }

  nuevoRegistro(): void {
    this.usuarioForm = {
      username: '',
      email: '',
      password: '',
      rol: 'ROLE_VENDEDOR',
      activo: true
    };
    this.mensajeErrorModal = '';
    this.erroresCampo = {};
    this.mostrarModal = true;
  }

  editar(u: UsuarioGestion): void {
    this.usuarioForm = { ...u, password: '' };
    this.mensajeErrorModal = '';
    this.erroresCampo = {};
    this.mostrarModal = true;
  }

  cerrarModal(): void {
    this.mostrarModal = false;
    this.mensajeErrorModal = '';
    this.erroresCampo = {};
  }

  guardar(form: NgForm): void {
    if (form.invalid) {
      form.control.markAllAsTouched();
      return;
    }

    this.guardando = true;
    this.mensajeErrorModal = '';
    this.mensajeError = '';
    this.erroresCampo = {};

    const payload: UsuarioGestion = {
      username: this.usuarioForm.username.trim(),
      email: this.usuarioForm.email.trim(),
      rol: this.usuarioForm.rol,
      activo: this.usuarioForm.activo,
      ...(this.usuarioForm.password?.trim() ? { password: this.usuarioForm.password.trim() } : {})
    };

    const operacion = this.usuarioForm.id
      ? this.usuarioService.actualizar(this.usuarioForm.id, payload)
      : this.usuarioService.crear(payload);

    operacion.subscribe({
      next: () => {
        this.guardando = false;
        this.mensajeExito = this.usuarioForm.id
          ? 'Usuario actualizado correctamente.'
          : 'Usuario registrado correctamente (contraseña encriptada con BCrypt).';
        this.mostrarModal = false;
        this.cargarDatos();
      },
      error: (err) => {
        this.guardando = false;
        const parsed = parseApiError(err, 'Error al guardar el usuario.');
        this.mensajeErrorModal = parsed.message;
        this.erroresCampo = parsed.fieldErrors;
      }
    });
  }

  toggleEstado(u: UsuarioGestion): void {
    if (!u.id) return;
    this.mensajeError = '';
    this.mensajeExito = '';
    const nuevoEstado = !u.activo;
    this.usuarioService.cambiarEstado(u.id, nuevoEstado).subscribe({
      next: () => {
        this.mensajeExito = `Usuario '${u.username}' ${nuevoEstado ? 'activado' : 'desactivado'} correctamente.`;
        this.cargarDatos();
      },
      error: (err) => {
        this.mensajeError = extraerMensajeError(err, 'No se pudo cambiar el estado del usuario.');
      }
    });
  }

  eliminar(u: UsuarioGestion): void {
    if (!u.id) return;
    if (confirm(`¿Está seguro de eliminar al usuario '${u.username}'?`)) {
      this.mensajeError = '';
      this.mensajeExito = '';
      this.usuarioService.eliminar(u.id).subscribe({
        next: () => {
          this.mensajeExito = `Usuario '${u.username}' eliminado exitosamente.`;
          this.cargarDatos();
        },
        error: (err) => {
          this.mensajeError = extraerMensajeError(err, 'No se pudo eliminar el usuario.');
        }
      });
    }
  }
}

