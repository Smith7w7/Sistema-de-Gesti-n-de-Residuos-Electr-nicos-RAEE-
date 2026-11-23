import { HttpErrorResponse } from '@angular/common/http';

export interface BackendErrorResponse {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  validationErrors?: Record<string, string>;
}

export interface ParsedApiError {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
}

/**
 * Interpreta las respuestas de error provenientes de Spring Boot (GlobalExceptionHandler)
 * así como fallos de conectividad de red.
 */
export function parseApiError(err: unknown, fallback = 'Ocurrió un error inesperado al procesar la solicitud.'): ParsedApiError {
  if (err instanceof HttpErrorResponse) {
    // Sin conexión con el backend
    if (err.status === 0) {
      return {
        status: 0,
        message: 'No se pudo conectar con el servidor backend (http://localhost:8080). Verifique que Spring Boot esté en ejecución.',
        fieldErrors: {}
      };
    }

    const body = (err.error && typeof err.error === 'object') ? (err.error as BackendErrorResponse) : null;
    const fieldErrors: Record<string, string> = body?.validationErrors || {};

    // Errores de validación de campos (400 Bad Request)
    if (err.status === 400 && Object.keys(fieldErrors).length > 0) {
      const detalles = Object.entries(fieldErrors)
        .map(([campo, msg]) => `${campo}: ${msg}`)
        .join(' | ');
      return {
        status: 400,
        message: `Errores de validación: ${detalles}`,
        fieldErrors
      };
    }

    if (body?.message) {
      return {
        status: err.status,
        message: body.message,
        fieldErrors
      };
    }

    // Mensajes por código HTTP estándar
    switch (err.status) {
      case 401:
        return { status: 401, message: 'Sesión expirada o credenciales inválidas. Inicie sesión nuevamente.', fieldErrors: {} };
      case 403:
        return { status: 403, message: 'Acceso denegado: no cuenta con los permisos necesarios para esta acción.', fieldErrors: {} };
      case 404:
        return { status: 404, message: 'El recurso solicitado no fue encontrado en el servidor.', fieldErrors: {} };
      case 409:
        return { status: 409, message: 'Conflicto de integridad: el registro ya existe o tiene dependencias activas.', fieldErrors: {} };
      case 500:
        return { status: 500, message: 'Error interno en el servidor backend. Revise los logs de Spring Boot.', fieldErrors: {} };
      default:
        return { status: err.status, message: fallback, fieldErrors: {} };
    }
  }

  return {
    status: -1,
    message: fallback,
    fieldErrors: {}
  };
}

export function extraerMensajeError(err: unknown, fallback?: string): string {
  return parseApiError(err, fallback).message;
}

