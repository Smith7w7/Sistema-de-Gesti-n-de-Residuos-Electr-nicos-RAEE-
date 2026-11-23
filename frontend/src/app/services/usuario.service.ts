import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UsuarioGestion } from '../models/usuario.model';

@Injectable({
  providedIn: 'root'
})
export class UsuarioService {
  private apiUrl = 'http://localhost:8080/api/usuarios';

  constructor(private http: HttpClient) {}

  listar(): Observable<UsuarioGestion[]> {
    return this.http.get<UsuarioGestion[]>(this.apiUrl);
  }

  obtenerPerfil(): Observable<UsuarioGestion> {
    return this.http.get<UsuarioGestion>(`${this.apiUrl}/me`);
  }

  buscarPorId(id: number): Observable<UsuarioGestion> {
    return this.http.get<UsuarioGestion>(`${this.apiUrl}/${id}`);
  }

  crear(usuario: UsuarioGestion): Observable<UsuarioGestion> {
    return this.http.post<UsuarioGestion>(this.apiUrl, usuario);
  }

  actualizar(id: number, usuario: UsuarioGestion): Observable<UsuarioGestion> {
    return this.http.put<UsuarioGestion>(`${this.apiUrl}/${id}`, usuario);
  }

  cambiarEstado(id: number, activo: boolean): Observable<UsuarioGestion> {
    return this.http.patch<UsuarioGestion>(`${this.apiUrl}/${id}/estado`, { activo });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}

