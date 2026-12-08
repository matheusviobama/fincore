import { HttpClient } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { finalize, forkJoin, Observable } from 'rxjs';
import { CategoriasApi, ContasApi } from '../cadastros/cadastros.api';
import { formatarBrl, problemaCadastro } from '../cadastros/cadastros-formatacao';
import { Categoria, Conta } from '../cadastros/cadastros.models';
import { Lancamento, LancamentosApi } from '../movimentacoes/lancamentos.api';
import { dataLocal, exibirData } from '../movimentacoes/movimentacoes-formatacao';

type Tipo = 'SIMPLES' | 'INSS' | 'PRO_LABORE';
type Modal = 'parametro' | 'proLabore' | 'tributo' | 'estimativa' | 'apuracao' | 'pagamento';

interface Parametro {
  id: number;
  tipo: Tipo;
  identificacao: string;
  inicio: string;
  fim: string;
  percentual: string;
}

interface Obrigacao {
  id: number;
  tipo: Tipo;
  referencia: string;
  base: string | null;
  estimado: string | null;
  apurado: string | null;
  pago: string | null;
  pendente: string | null;
  despesa: Lancamento | null;
}

interface Transferencia {
  id: number;
  origem: Pick<Conta, 'nome' | 'contexto'>;
  destino: Pick<Conta, 'nome' | 'contexto'>;
  valor: string;
  dataTransferencia: string;
}

interface MesEmpresa {
  faturamento: string;
  recebido: string;
  despesasPagas: string;
  tributosPagos: string;
  resultadoCaixa: string;
  obrigacoes: Obrigacao[];
  transferencias: Transferencia[];
}

const base = '/api/v1/empresa';
const decimal = (valor: string) => valor.trim().replace(',', '.');

@Component({
  selector: 'app-empresa',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, DialogModule, InputTextModule, SelectModule],
  templateUrl: './empresa.html',
  styleUrl: '../cadastros/cadastros.scss',
})
export class Empresa {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);
  private readonly destroy = inject(DestroyRef);
  private readonly lancamentos = inject(LancamentosApi);
  private readonly contasApi = inject(ContasApi);
  private readonly categoriasApi = inject(CategoriasApi);

  readonly mes = this.fb.nonNullable.control(dataLocal().slice(0, 7), Validators.required);
  readonly dados = signal<MesEmpresa | null>(null);
  readonly parametros = signal<Parametro[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly contas = signal<Conta[]>([]);
  readonly selecionada = signal<Obrigacao | null>(null);
  readonly emConsulta = signal(false);
  readonly ocupado = signal(false);
  readonly erro = signal('');
  readonly erroModal = signal('');
  readonly feedback = signal('');
  readonly modal = signal<Modal | null>(null);
  readonly exibirData = exibirData;
  readonly tipos = ['SIMPLES', 'INSS'];
  readonly rotulos: Record<Tipo, string> = { SIMPLES: 'Simples Nacional', INSS: 'INSS', PRO_LABORE: 'Pró-labore' };
  readonly titulos: Record<Modal, string> = {
    parametro: 'Novo parâmetro tributário', proLabore: 'Registrar pró-labore',
    tributo: 'Registrar tributo sem estimativa', estimativa: 'Estimar tributo', apuracao: 'Confirmar valor', pagamento: 'Pagar obrigação',
  };

  readonly parametro = this.fb.nonNullable.group({
    tipo: ['SIMPLES', Validators.required], identificacao: ['', Validators.required],
    inicio: ['', Validators.required], fim: ['', Validators.required],
    percentual: ['', Validators.required], deducao: ['0', Validators.required],
    faixaInicial: ['0', Validators.required], faixaFinal: ['', Validators.required],
  });
  readonly proLabore = this.fb.nonNullable.group({ referencia: ['', Validators.required], bruto: ['', Validators.required] });
  readonly tributo = this.fb.nonNullable.group({
    tipo: ['SIMPLES', Validators.required], referencia: ['', Validators.required],
  });
  readonly estimativa = this.fb.group({
    parametroId: this.fb.control<number | null>(null, Validators.required),
    referencia: this.fb.nonNullable.control(''), base: this.fb.nonNullable.control(''),
    proLaboreId: this.fb.control<number | null>(null),
    referenciaCalculo: this.fb.nonNullable.control('', Validators.required),
  });
  readonly apuracao = this.fb.group({
    valor: this.fb.nonNullable.control('', Validators.required), categoriaId: this.fb.control<number | null>(null),
    contaId: this.fb.control<number | null>(null), vencimento: this.fb.nonNullable.control(''),
  });
  readonly pagamento = this.fb.nonNullable.group({ valor: ['', Validators.required], data: ['', Validators.required] });

  readonly proLabores = computed(() => this.dados()?.obrigacoes.filter(item => item.tipo === 'PRO_LABORE') ?? []);
  readonly mesConsultado = signal('');
  readonly vigentes = computed(() => this.parametros().filter(p => p.inicio <= this.mesConsultado() && p.fim >= this.mesConsultado()));

  constructor() { this.carregar(); }

  tipoEstimativa() {
    return this.vigentes().find(p => p.id === this.estimativa.controls.parametroId.value)?.tipo;
  }

  moeda(valor: string | null) { return valor === null ? '—' : formatarBrl(valor); }

  carregar() {
    if (this.emConsulta() || this.mes.invalid) return;
    const mes = this.mes.getRawValue();
    this.emConsulta.set(true);
    this.erro.set('');
    forkJoin({
      dados: this.http.get<MesEmpresa>(base, { params: { mes } }),
      parametros: this.http.get<Parametro[]>(base + '/parametros'),
      contas: this.contasApi.listar(),
      categorias: this.categoriasApi.listar(),
    }).pipe(takeUntilDestroyed(this.destroy), finalize(() => this.emConsulta.set(false))).subscribe({
      next: resultado => {
        this.dados.set(resultado.dados);
        this.parametros.set(resultado.parametros);
        this.mesConsultado.set(mes);
        this.contas.set(resultado.contas.filter(conta => conta.ativo && conta.contexto === 'PJ'));
        this.categorias.set(resultado.categorias.filter(categoria => categoria.ativo && categoria.tipo === 'DESPESA'));
      },
      error: (falha: unknown) => this.erro.set(problemaCadastro(falha).mensagem),
    });
  }

  abrir(modal: Modal, registro: Obrigacao | null = null) {
    this.selecionada.set(registro);
    this.erroModal.set('');
    this.parametro.reset({ inicio: this.mesConsultado(), fim: this.mesConsultado() });
    this.proLabore.reset();
    this.tributo.reset();
    this.estimativa.reset();
    this.apuracao.reset();
    this.pagamento.reset({ valor: registro?.apurado ?? '', data: dataLocal() });
    this.modal.set(modal);
  }

  fechar() {
    if (!this.ocupado()) this.modal.set(null);
  }

  salvar() {
    const mes = this.mesConsultado();
    const registro = this.selecionada();
    const modal = this.modal();
    let requisicao: Observable<unknown> | undefined;

    switch (modal) {
      case 'parametro': {
        const p = this.parametro.getRawValue();
        if (this.parametro.valid) requisicao = this.http.post(base + '/parametros', {
          ...p, percentual: decimal(p.percentual), deducao: p.tipo === 'INSS' ? '0' : decimal(p.deducao),
          faixaInicial: p.tipo === 'INSS' ? '0' : decimal(p.faixaInicial), faixaFinal: decimal(p.faixaFinal),
        });
        break;
      }
      case 'proLabore': {
        const p = this.proLabore.getRawValue();
        if (this.proLabore.valid) requisicao = this.http.post(base + '/pro-labore', { ...p, mes, bruto: decimal(p.bruto) });
        break;
      }
      case 'tributo': {
        if (this.tributo.valid) requisicao = this.http.post(base + '/tributos', { mes, ...this.tributo.getRawValue() });
        break;
      }
      case 'estimativa': {
        const e = this.estimativa.getRawValue();
        const tipo = this.parametros().find(p => p.id === e.parametroId)?.tipo;
        if (this.estimativa.valid && (tipo === 'INSS' ? e.proLaboreId : e.base && e.referencia)) {
          requisicao = this.http.post(base + '/estimativas', {
            mes, parametroId: e.parametroId, referencia: tipo === 'SIMPLES' ? e.referencia : null,
            proLaboreId: tipo === 'INSS' ? e.proLaboreId : null,
            base: tipo === 'SIMPLES' ? decimal(e.base) : null, referenciaCalculo: decimal(e.referenciaCalculo),
          });
        }
        break;
      }
      case 'apuracao': {
        const a = this.apuracao.getRawValue();
        if (this.apuracao.valid && registro) requisicao = this.http.post(base + '/obrigacoes/' + registro.id + '/apurar', {
          ...a, valor: decimal(a.valor), vencimento: a.vencimento || null,
        });
        break;
      }
      case 'pagamento': {
        const p = this.pagamento.getRawValue();
        if (this.pagamento.valid && registro?.despesa) {
          requisicao = this.lancamentos.liquidar(registro.despesa.id, decimal(p.valor), p.data);
        }
        break;
      }
    }

    if (!requisicao) {
      this.erroModal.set('Dados insuficientes. Preencha os campos exigidos para a operação.');
      return;
    }
    if (this.ocupado()) return;
    this.ocupado.set(true);
    this.erroModal.set('');
    requisicao.pipe(takeUntilDestroyed(this.destroy), finalize(() => this.ocupado.set(false))).subscribe({
      next: () => {
        this.modal.set(null);
        this.feedback.set('Registro salvo.');
        this.carregar();
      },
      error: (falha: unknown) => this.erroModal.set(problemaCadastro(falha).mensagem),
    });
  }
}
