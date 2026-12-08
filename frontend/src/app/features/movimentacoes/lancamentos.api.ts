import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { contextos, tiposCategoria } from '../cadastros/cadastros.models';

export type TipoLancamento = keyof typeof tiposCategoria;
export type Contexto = keyof typeof contextos;
export type Status = 'PENDENTE' | 'LIQUIDADO' | 'CANCELADO';

export interface DadosLancamento {
  descricao: string;
  contexto: Contexto;
  categoriaId: number;
  contaId: number | null;
  valorPrevisto: string;
  dataCompetencia: string;
  dataVencimento: string | null;
}

export interface Lancamento extends DadosLancamento {
  id: number;
  tipo: TipoLancamento;
  status: Status;
  categoria: string;
  conta: string | null;
  valorLiquidado: string | null;
  dataLiquidacao: string | null;
  obrigacaoGerenciada?: boolean;
}

export interface ListaLancamentos {
  registros: Lancamento[];
  previsto: string;
  liquidado: string;
  pendente: string;
}

@Injectable({ providedIn: 'root' })
export class LancamentosApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/v1/lancamentos';

  listar(filtros: Record<string, string | number | null>) {
    let params = new HttpParams();
    for (const [chave, valor] of Object.entries(filtros)) {
      if (valor !== null && valor !== '') params = params.set(chave, valor);
    }
    return this.http.get<ListaLancamentos>(this.url, { params });
  }

  salvar(tipo: TipoLancamento, dados: DadosLancamento, id: number | undefined) {
    return id === undefined ? this.http.post<Lancamento>(this.url, { ...dados, tipo })
      : this.http.put<Lancamento>(`${this.url}/${id}`, dados);
  }

  liquidar(id: number, valor: string, dataLiquidacao: string) {
    return this.http.post<Lancamento>(`${this.url}/${id}/liquidar`, { valor, dataLiquidacao });
  }

  cancelar(id: number) {
    return this.http.patch<Lancamento>(`${this.url}/${id}/cancelar`, null);
  }
}
