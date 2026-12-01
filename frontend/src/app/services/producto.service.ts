import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Producto } from '../models/producto.model';
import { PageResponse } from '../models/page-response.model';

export interface ProductoPageQuery {
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
  search?: string;
  estado?: string;
}

@Injectable({
  providedIn: 'root'
})
export class ProductoService {
  private apiUrl = 'http://localhost:8080/api/productos';

  constructor(private http: HttpClient) {}

  listar(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.apiUrl);
  }

  listarPaginado(query: ProductoPageQuery = {}): Observable<PageResponse<Producto>> {
    let params = new HttpParams()
      .set('page', String(query.page ?? 0))
      .set('size', String(query.size ?? 5))
      .set('sortBy', query.sortBy ?? 'id')
      .set('sortDir', query.sortDir ?? 'desc');

    if (query.search && query.search.trim() !== '') {
      params = params.set('search', query.search.trim());
    }
    if (query.estado && query.estado.trim() !== '') {
      params = params.set('estado', query.estado.trim());
    }

    return this.http.get<PageResponse<Producto>>(`${this.apiUrl}/paginado`, { params });
  }

  buscarPorId(id: number): Observable<Producto> {
    return this.http.get<Producto>(`${this.apiUrl}/${id}`);
  }

  crear(producto: Producto): Observable<Producto> {
    return this.http.post<Producto>(this.apiUrl, producto);
  }

  actualizar(id: number, producto: Producto): Observable<Producto> {
    return this.http.put<Producto>(`${this.apiUrl}/${id}`, producto);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  buscarPorEstado(estado: string): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${this.apiUrl}/estado/${estado}`);
  }

  buscarPorCategoria(categoria: string): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${this.apiUrl}/categoria/${categoria}`);
  }
}
