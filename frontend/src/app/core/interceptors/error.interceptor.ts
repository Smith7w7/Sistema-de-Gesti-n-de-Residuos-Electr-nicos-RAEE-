import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { parseApiError } from '../utils/error.util';

/**
 * Interceptor global para el manejo centralizado de errores HTTP provenientes de Spring Boot.
 * - Ante 401 en rutas protegidas: cierra la sesión JWT expirada y redirige a /login.
 * - Registra un resumen estructurado del error para diagnóstico y re-emite el error al componente.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const parsed = parseApiError(error);
      const isAuthEndpoint = req.url.includes('/api/auth/login') || req.url.includes('/api/auth/register');

      // Si el token expiró o es inválido en un endpoint protegido, cerrar sesión automáticamente
      if (error.status === 401 && !isAuthEndpoint) {
        authService.logout();
        router.navigate(['/login'], { queryParams: { expired: 'true' } });
      }

      console.error(`[HTTP ${parsed.status}] ${req.method} ${req.url} -> ${parsed.message}`);
      return throwError(() => error);
    })
  );
};

