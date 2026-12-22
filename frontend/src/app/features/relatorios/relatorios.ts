import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TagModule } from 'primeng/tag';
import { catchError, map, of, Subject, switchMap } from 'rxjs';
import { Dashboard } from '../dashboard';
import { formatarBrl, problemaCadastro } from '../cadastros/cadastros-formatacao';
import { Contexto, Lancamento } from '../movimentacoes/lancamentos.api';
import { dataLocal, exibirData } from '../movimentacoes/movimentacoes-formatacao';
import { GraficoFinanceiro, SerieFinanceira } from './grafico-financeiro';

interface Mensal {
  mes: string;
  receitasPrevistas: string;
  receitasRecebidas: string;
  despesasPrevistas: string;
  despesasPagas: string;
  resultado: string;
}

interface Categoria {
  id: number;
  nome: string;
  previsto: string;
  pago: string;
}

interface Saldo {
  id: number;
  nome: string;
  contexto: Contexto;
  dataInicial: string;
  inicial: string;
  incluindoDiaInicial: string | null;
  aposDiaInicial: string | null;
}

interface Projecao {
  mes: string;
  aReceber: string;
  aPagar: string;
  faturas: string;
  parcelas: string;
  fluxoProjetado: string;
}

type Situacao = 'VENCIDA' | 'PROXIMA' | 'FUTURA' | 'SEM_VENCIMENTO';

interface Pendencia {
  situacao: Situacao;
  lancamento: Lancamento;
}

interface Relatorio {
  mes: string;
  contexto: Contexto | null;
  referencia: string;
  diasProximos: number;
  mensal: Mensal;
  transferenciasLiquidas: string;
  fluxoCaixa: string;
  saldos: Saldo[];
  categorias: Categoria[];
  evolucao: Mensal[];
  pendencias: { aReceber: string; aPagar: string; vencidas: number; proximas: number; registros: Pendencia[] };
  projecoes: Projecao[];
  empresa: { faturamento: string; recebido: string; despesasPagas: string; tributosPagos: string; resultadoCaixa: string } | null;
}

@Component({
  selector: 'app-relatorios',
  imports: [Dashboard, GraficoFinanceiro, ReactiveFormsModule, RouterLink, ButtonModule, InputTextModule, SelectModule, TagModule],
  templateUrl: './relatorios.html',
  styleUrls: ['../cadastros/cadastros.scss', './relatorios.scss'],
})
export class Relatorios {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);
  private readonly destroy = inject(DestroyRef);
  private readonly solicitar = new Subject<HttpParams>();
  private readonly url = '/api/v1/relatorios';

  readonly dashboard = !!inject(ActivatedRoute).snapshot.data['dashboard'];
  readonly carregando = signal(false);
  readonly relatorio = signal<Relatorio | null>(null);
  readonly erro = signal('');
  readonly csv = signal('');
  readonly exibirData = exibirData;
  readonly contextos: Array<'Consolidado' | Contexto> = ['Consolidado', 'PF', 'PJ'];
  readonly situacoes = {
    VENCIDA: { rotulo: 'Vencida', cor: 'danger' },
    PROXIMA: { rotulo: 'Próxima', cor: 'warn' },
    FUTURA: { rotulo: 'Futura', cor: 'info' },
    SEM_VENCIMENTO: { rotulo: 'Sem vencimento', cor: 'secondary' },
  } as const;

  readonly filtro = this.fb.nonNullable.group({
    mes: [dataLocal().slice(0, 7), Validators.required],
    contexto: this.fb.nonNullable.control<(typeof this.contextos)[number]>('Consolidado'),
    referencia: [dataLocal(), Validators.required],
    diasProximos: [30, [Validators.required, Validators.min(1), Validators.max(365)]],
  });

  readonly totais = computed(() => {
    const r = this.relatorio();
    if (!r) return [];
    return [
      { rotulo: 'Receitas previstas', valor: r.mensal.receitasPrevistas },
      { rotulo: 'Receitas recebidas', valor: r.mensal.receitasRecebidas },
      { rotulo: 'Despesas previstas', valor: r.mensal.despesasPrevistas },
      { rotulo: 'Despesas pagas', valor: r.mensal.despesasPagas },
      { rotulo: 'Resultado realizado do mês', valor: r.mensal.resultado },
      { rotulo: 'Fluxo de caixa do mês', valor: r.fluxoCaixa },
    ];
  });

  readonly rotulosEvolucao = computed(() => this.relatorio()?.evolucao.map(m => exibirData(m.mes)) ?? []);
  readonly rotulosCategorias = computed(() => this.relatorio()?.categorias.map(c => c.nome) ?? []);
  readonly seriesEvolucao = computed<SerieFinanceira[]>(() => {
    const meses = this.relatorio()?.evolucao ?? [];
    return [
      { rotulo: 'Receitas previstas', valores: meses.map(m => m.receitasPrevistas), cor: '#22a69a' },
      { rotulo: 'Receitas recebidas', valores: meses.map(m => m.receitasRecebidas), cor: '#3b82f6' },
      { rotulo: 'Despesas previstas', valores: meses.map(m => m.despesasPrevistas), cor: '#e59c35' },
      { rotulo: 'Despesas pagas', valores: meses.map(m => m.despesasPagas), cor: '#e15873' },
    ];
  });

  readonly seriesCategorias = computed<SerieFinanceira[]>(() => {
    const categorias = this.relatorio()?.categorias ?? [];
    return [
      { rotulo: 'Previsto', valores: categorias.map(c => c.previsto), cor: '#e59c35' },
      { rotulo: 'Pago', valores: categorias.map(c => c.pago), cor: '#e15873' },
    ];
  });

  constructor() {
    this.solicitar.pipe(
      switchMap(params => {
        this.carregando.set(true);
        this.erro.set('');
        this.csv.set('');
        return this.http.get<Relatorio>(this.url, { params }).pipe(catchError((erro: unknown) => {
          this.erro.set(problemaCadastro(erro).mensagem);
          return of(null);
        }), map(relatorio => ({ relatorio, params })));
      }),
      takeUntilDestroyed(this.destroy),
    ).subscribe(({ relatorio, params }) => {
      this.relatorio.set(relatorio);
      this.carregando.set(false);
      if (relatorio) this.csv.set(`${this.url}/csv?${params.toString()}`);
    });
    this.consultar();
  }

  moeda(valor: string | null) { return valor === null ? '—' : formatarBrl(valor); }

  consultar() {
    if (this.filtro.invalid) {
      this.erro.set('Informe o mês, a data de referência e um intervalo de 1 a 365 dias.');
      return;
    }
    const { mes, contexto, referencia, diasProximos } = this.filtro.getRawValue();
    let params = new HttpParams().set('mes', mes).set('referencia', referencia).set('diasProximos', diasProximos);
    if (contexto !== 'Consolidado') params = params.set('contexto', contexto);
    if (this.dashboard) {
      params = params.set('somenteContasAtivas', 'true');
    }
    this.solicitar.next(params);
  }
}
