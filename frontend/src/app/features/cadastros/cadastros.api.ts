import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Categoria, CategoriaEdicao, CategoriaInclusao, Conta, ContaEdicao, ContaInclusao } from './cadastros.models';

abstract class CadastroApi<Registro, Inclusao, Edicao> {
  private readonly http = inject(HttpClient);

  constructor(private readonly url: string) {}

  listar() {
    return this.http.get<Registro[]>(this.url);
  }

  buscar(id: number) {
    return this.http.get<Registro>(`${this.url}/${id}`);
  }

  criar(dados: Inclusao) {
    return this.http.post<Registro>(this.url, dados);
  }

  editar(id: number, dados: Edicao) {
    return this.http.put<Registro>(`${this.url}/${id}`, dados);
  }

  alterarStatus(id: number, ativo: boolean) {
    return this.http.patch<Registro>(`${this.url}/${id}/${ativo ? 'ativar' : 'inativar'}`, null);
  }
}

@Injectable({ providedIn: 'root' })
export class ContasApi extends CadastroApi<Conta, ContaInclusao, ContaEdicao> {
  constructor() {
    super('/api/v1/contas');
  }
}

@Injectable({ providedIn: 'root' })
export class CategoriasApi extends CadastroApi<Categoria, CategoriaInclusao, CategoriaEdicao> {
  constructor() {
    super('/api/v1/categorias');
  }
}
