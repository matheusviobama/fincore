import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Contexto, Lancamento, Status } from './lancamentos.api';

export interface Cartao {
  id: number;
  identificacao: string;
  contexto: Contexto;
  ativo: boolean;
}

export interface Obrigacao {
  id: number;
  cartaoId: number | null;
  referencia: string | null;
  financiamentoId: number | null;
  numeroParcela: number | null;
  lancamento: Lancamento;
}

interface DadosObrigacao {
  categoriaId: number;
  contaId: number;
}

export interface DadosFatura extends DadosObrigacao {
  referencia: string;
  vencimento: string;
  valor: string;
}

export interface DadosFinanciamento extends DadosObrigacao {
  descricao: string;
  contexto: Contexto;
  valorParcela: string;
  quantidadeParcelas: number;
  proximoVencimento: string;
  demaisVencimentos: string[];
}

export interface Financiamento {
  id: number;
  descricao: string;
  contexto: Contexto;
  valorParcela: string;
  parcelasRestantes: number;
  proximoVencimento: string | null;
  parcelas: Obrigacao[];
}

export interface Projecao {
  mes: string;
  contexto: Contexto;
  valor: string;
}

@Injectable({ providedIn: 'root' })
export class ContasAPagarApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/v1';

  listarCartoes() {
    return this.http.get<Cartao[]>(`${this.url}/cartoes`);
  }

  criarCartao(identificacao: string, contexto: Contexto) {
    return this.http.post<Cartao>(`${this.url}/cartoes`, { identificacao, contexto });
  }

  alterarStatus(cartao: Cartao) {
    return this.http.patch<Cartao>(`${this.url}/cartoes/${cartao.id}/status`, { ativo: !cartao.ativo });
  }

  criarFatura(cartaoId: number, dados: DadosFatura) {
    return this.http.post<Obrigacao>(`${this.url}/cartoes/${cartaoId}/faturas`, dados);
  }

  listarObrigacoes(contexto: Contexto | null, status: Status | null) {
    let params = new HttpParams();
    if (contexto) params = params.set('contexto', contexto);
    if (status) params = params.set('status', status);
    return this.http.get<Obrigacao[]>(`${this.url}/contas-a-pagar`, { params });
  }

  criarFinanciamento(dados: DadosFinanciamento, chave: string) {
    return this.http.post<Financiamento>(`${this.url}/financiamentos`, dados,
      { headers: { 'Idempotency-Key': chave } });
  }

  buscarFinanciamento(id: number) {
    return this.http.get<Financiamento>(`${this.url}/financiamentos/${id}`);
  }

  projetar(inicio: string, contexto: Contexto | null) {
    let params = new HttpParams().set('inicio', inicio);
    if (contexto) params = params.set('contexto', contexto);
    return this.http.get<Projecao[]>(`${this.url}/financiamentos/projecao`, { params });
  }
}
