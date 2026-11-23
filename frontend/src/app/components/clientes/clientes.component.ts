import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { ClienteService } from '../../services/cliente.service';
import { AuthService } from '../../core/services/auth.service';
import { Cliente } from '../../models/cliente.model';
import { extraerMensajeError, parseApiError } from '../../core/utils/error.util';

@Component({
  selector: 'app-clientes',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center mb-4">
        <div>
          <h2 class="fw-bold mb-1">Directorio de Clientes</h2>
          <p class="text-muted mb-0">Gestión de personas naturales y empresas aliadas.</p>
        </div>
        <button class="btn btn-success d-flex align-items-center gap-2" (click)="nuevoRegistro()">
          <i class="bi bi-person-plus"></i> Registrar Cliente
        </button>
      </div>

      <!-- Barra de búsqueda -->
      <div class="custom-card mb-4">
        <div class="card-body p-3">
          <div class="row g-2 align-items-center">
            <div class="col-md-6">
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-search"></i></span>
                <input
                  type="text"
                  class="form-control"
                  placeholder="Buscar por nombre, DNI/RUC o correo..."
                  [(ngModel)]="filtroTexto"
                  (input)="filtrar()"
                />
              </div>
            </div>
            <div class="col-md-4">
              <select class="form-select" [(ngModel)]="filtroTipo" (change)="filtrar()">
                <option value="">Todos los Tipos</option>
                <option value="NATURAL">Persona Natural</option>
                <option value="JURIDICO">Persona Jurídica</option>
              </select>
            </div>
            <div class="col-md-2 text-end text-muted small">
              Total: <strong>{{ clientesFiltrados.length }}</strong> clientes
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

      <!-- Tabla de Clientes -->
      <div class="custom-card">
        <div class="table-responsive">
          <table class="table table-hover align-middle mb-0">
            <thead class="table-light">
              <tr>
                <th>ID</th>
                <th>Nombre / Razón Social</th>
                <th>DNI / RUC</th>
                <th>Tipo</th>
                <th>Contacto (Email / Tel.)</th>
                <th class="text-end">Acciones</th>
              </tr>
            </thead>
            <tbody>
              <tr *ngFor="let c of clientesFiltrados">
                <td><span class="text-muted small">#{{ c.id }}</span></td>
                <td>
                  <div class="fw-semibold">{{ c.nombre }}</div>
                </td>
                <td><code>{{ c.identificacion }}</code></td>
                <td>
                  <span class="badge" [ngClass]="c.tipo === 'NATURAL' ? 'bg-primary' : 'bg-info text-dark'">
                    {{ c.tipo }}
                  </span>
                </td>
                <td>
                  <div class="small"><i class="bi bi-envelope me-1 text-muted"></i>{{ c.email || 'Sin correo' }}</div>
                  <div class="small text-muted"><i class="bi bi-telephone me-1"></i>{{ c.telefono || 'Sin teléfono' }}</div>
                </td>
                <td class="text-end">
                  <div class="btn-group btn-group-sm">
                    <button class="btn btn-outline-secondary" (click)="editar(c)" title="Editar">
                      <i class="bi bi-pencil"></i>
                    </button>
                    <button
                      *ngIf="authService.isAdmin()"
                      class="btn btn-outline-danger"
                      (click)="eliminar(c.id!)"
                      title="Eliminar (Sólo Admin)"
                    >
                      <i class="bi bi-trash"></i>
                    </button>
                  </div>
                </td>
              </tr>
              <tr *ngIf="clientesFiltrados.length === 0">
                <td colspan="6" class="text-center py-4 text-muted">
                  No se encontraron clientes con los criterios ingresados.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Modal con Formulario y Validaciones -->
      <div class="modal-backdrop fade show" *ngIf="mostrarModal"></div>
      <div class="modal fade show d-block" *ngIf="mostrarModal" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered">
          <div class="modal-content border-0 shadow-lg">
            <div class="modal-header bg-dark text-white">
              <h5 class="modal-title">
                {{ clienteForm.id ? 'Editar Cliente' : 'Registrar Nuevo Cliente' }}
              </h5>
              <button type="button" class="btn-close btn-close-white" (click)="cerrarModal()"></button>
            </div>
            <form #cliForm="ngForm" (ngSubmit)="guardar(cliForm)" novalidate>
              <div class="modal-body p-4">
                <div class="alert alert-danger py-2 small" *ngIf="mensajeErrorModal">
                  <i class="bi bi-exclamation-circle-fill me-1"></i>{{ mensajeErrorModal }}
                </div>

                <div class="mb-3">
                  <label class="form-label fw-semibold">Nombre Completo o Razón Social *</label>
                  <input
                    type="text"
                    class="form-control"
                    name="nombre"
                    [(ngModel)]="clienteForm.nombre"
                    required
                    minlength="2"
                    maxlength="120"
                    #nombre="ngModel"
                    [class.is-invalid]="(nombre.invalid && (nombre.touched || cliForm.submitted)) || erroresCampo['nombre']"
                    placeholder="Ej: Carlos Mendoza o Tech SAC"
                  />
                  <div class="invalid-feedback" *ngIf="nombre.errors?.['required']">El nombre es obligatorio.</div>
                  <div class="invalid-feedback" *ngIf="nombre.errors?.['minlength']">Debe tener al menos 2 caracteres.</div>
                  <div class="invalid-feedback d-block" *ngIf="erroresCampo['nombre']">{{ erroresCampo['nombre'] }}</div>
                </div>

                <div class="row g-2 mb-3">
                  <div class="col-md-6">
                    <label class="form-label fw-semibold">DNI / RUC (8-11 dígitos) *</label>
                    <input
                      type="text"
                      class="form-control"
                      name="identificacion"
                      [(ngModel)]="clienteForm.identificacion"
                      required
                      minlength="8"
                      maxlength="11"
                      pattern="^[0-9]{8,11}$"
                      #identificacion="ngModel"
                      [class.is-invalid]="(identificacion.invalid && (identificacion.touched || cliForm.submitted)) || erroresCampo['identificacion']"
                      placeholder="Ej: 72345678"
                    />
                    <div class="invalid-feedback" *ngIf="identificacion.errors?.['required']">La identificación es obligatoria.</div>
                    <div class="invalid-feedback" *ngIf="identificacion.errors?.['pattern'] || identificacion.errors?.['minlength']">
                      Debe contener entre 8 y 11 dígitos numéricos.
                    </div>
                    <div class="invalid-feedback d-block" *ngIf="erroresCampo['identificacion']">{{ erroresCampo['identificacion'] }}</div>
                  </div>
                  <div class="col-md-6">
                    <label class="form-label fw-semibold">Tipo de Cliente *</label>
                    <select class="form-select" name="tipo" [(ngModel)]="clienteForm.tipo" required>
                      <option value="NATURAL">Persona Natural</option>
                      <option value="JURIDICO">Persona Jurídica (Empresa)</option>
                    </select>
                  </div>
                </div>

                <div class="row g-2">
                  <div class="col-md-6">
                    <label class="form-label fw-semibold">Correo Electrónico</label>
                    <input
                      type="email"
                      class="form-control"
                      name="email"
                      [(ngModel)]="clienteForm.email"
                      email
                      #email="ngModel"
                      [class.is-invalid]="(email.invalid && (email.touched || cliForm.submitted)) || erroresCampo['email']"
                      placeholder="nombre@empresa.com"
                    />
                    <div class="invalid-feedback" *ngIf="email.errors?.['email']">Formato de correo electrónico no válido.</div>
                    <div class="invalid-feedback d-block" *ngIf="erroresCampo['email']">{{ erroresCampo['email'] }}</div>
                  </div>
                  <div class="col-md-6">
                    <label class="form-label fw-semibold">Teléfono</label>
                    <input
                      type="text"
                      class="form-control"
                      name="telefono"
                      [(ngModel)]="clienteForm.telefono"
                      pattern="^[0-9+() -]*$"
                      maxlength="20"
                      #telefono="ngModel"
                      [class.is-invalid]="(telefono.invalid && (telefono.touched || cliForm.submitted)) || erroresCampo['telefono']"
                      placeholder="987654321"
                    />
                    <div class="invalid-feedback" *ngIf="telefono.errors?.['pattern']">Solo se permiten números, espacios o guiones.</div>
                    <div class="invalid-feedback d-block" *ngIf="erroresCampo['telefono']">{{ erroresCampo['telefono'] }}</div>
                  </div>
                </div>
              </div>
              <div class="modal-footer bg-light">
                <button type="button" class="btn btn-secondary" (click)="cerrarModal()" [disabled]="guardando">Cancelar</button>
                <button type="submit" class="btn btn-success px-4" [disabled]="cliForm.invalid || guardando">
                  <span *ngIf="guardando" class="spinner-border spinner-border-sm me-2"></span>
                  {{ clienteForm.id ? 'Actualizar' : 'Guardar' }}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  `
})
export class ClientesComponent implements OnInit {
  clientes: Cliente[] = [];
  clientesFiltrados: Cliente[] = [];
  filtroTexto = '';
  filtroTipo = '';

  mensajeExito = '';
  mensajeError = '';
  mensajeErrorModal = '';
  erroresCampo: Record<string, string> = {};
  mostrarModal = false;
  guardando = false;

  clienteForm: Cliente = { nombre: '', identificacion: '', tipo: 'NATURAL' };

  constructor(private clienteService: ClienteService, public authService: AuthService) {}

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.clienteService.listar().subscribe({
      next: (data) => {
        this.clientes = data;
        this.filtrar();
      },
      error: (err) => {
        this.mensajeError = extraerMensajeError(err, 'No se pudo cargar el directorio de clientes.');
      }
    });
  }

  filtrar(): void {
    const q = this.filtroTexto.trim().toLowerCase();
    this.clientesFiltrados = this.clientes.filter(c => {
      const matchTexto = !q ||
        c.nombre.toLowerCase().includes(q) ||
        c.identificacion.toLowerCase().includes(q) ||
        (c.email && c.email.toLowerCase().includes(q));
      const matchTipo = !this.filtroTipo || c.tipo === this.filtroTipo;
      return matchTexto && matchTipo;
    });
  }

  nuevoRegistro(): void {
    this.clienteForm = { nombre: '', identificacion: '', tipo: 'NATURAL' };
    this.mensajeErrorModal = '';
    this.erroresCampo = {};
    this.mostrarModal = true;
  }

  editar(c: Cliente): void {
    this.clienteForm = { ...c };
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

    const operacion = this.clienteForm.id
      ? this.clienteService.actualizar(this.clienteForm.id, this.clienteForm)
      : this.clienteService.crear(this.clienteForm);

    operacion.subscribe({
      next: () => {
        this.guardando = false;
        this.mensajeExito = this.clienteForm.id
          ? 'Cliente actualizado correctamente.'
          : 'Cliente registrado correctamente en la base de datos.';
        this.mostrarModal = false;
        this.cargarDatos();
      },
      error: (err) => {
        this.guardando = false;
        const parsed = parseApiError(err, 'Error al guardar el cliente.');
        this.mensajeErrorModal = parsed.message;
        this.erroresCampo = parsed.fieldErrors;
      }
    });
  }

  eliminar(id: number): void {
    if (confirm('¿Desea eliminar el cliente seleccionado?')) {
      this.mensajeError = '';
      this.mensajeExito = '';
      this.clienteService.eliminar(id).subscribe({
        next: () => {
          this.mensajeExito = 'Cliente eliminado exitosamente.';
          this.cargarDatos();
        },
        error: (err) => {
          this.mensajeError = extraerMensajeError(err, 'No se pudo eliminar el cliente (puede tener ventas asociadas).');
        }
      });
    }
  }
}
