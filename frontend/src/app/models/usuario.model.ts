export type RolUsuario = 'ROLE_ADMIN' | 'ROLE_VENDEDOR';

export interface Usuario {
  username: string;
  rol: RolUsuario;
  token?: string;
  type?: string;
}

export interface AuthResponse {
  token: string;
  type: string;
  username: string;
  rol: RolUsuario;
}

export interface UsuarioGestion {
  id?: number;
  username: string;
  email: string;
  rol: RolUsuario;
  activo: boolean;
  password?: string;
}
