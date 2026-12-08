import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TagModule } from 'primeng/tag';
import { finalize, forkJoin, Observable } from 'rxjs';
import { CategoriasApi, ContasApi } from '../cadastros/cadastros.api';
import { formatarBrl, problemaCadastro } from '../cadastros/cadastros-formatacao';
import { Categoria, Conta, contextos } from '../cadastros/cadastros.models';
import { Cartao, ContasAPagarApi, Financiamento, Obrigacao, Projecao } from './contas-a-pagar.api';
import { Contexto, LancamentosApi, Status } from './lancamentos.api';
import { dataLocal, exibirData, moedaPositiva } from './movimentacoes-formatacao';

type Modal = 'cartao' | 'fatura' | 'financiamento' | 'pagamento';

@Component({
  selector: 'app-contas-a-pagar',
  imports: [NgTemplateOutlet, ReactiveFormsModule, ButtonModule, DialogModule, InputTextModule, SelectModule, TagModule],
  templateUrl: './contas-a-pagar.html',
  styleUrl: '../cadastros/cadastros.scss',
})
export class ContasAPagar {
  private readonly api = inject(ContasAPagarApi);
  private readonly lancamentosApi = inject(LancamentosApi);
  private readonly contasApi = inject(ContasApi);
  private readonly categoriasApi = inject(CategoriasApi);
  private readonly fb = inject(FormBuilder);
  private readonly destroy = inject(DestroyRef);
  private chaveFinanciamento = '';

  readonly formatarBrl = formatarBrl;
  readonly exibirData = exibirData;
  readonly opcoesContexto = Object.entries(contextos).map(([valor, rotulo]) => ({ valor, rotulo }));
  readonly opcoesStatus = [
    { valor: 'PENDENTE', rotulo: 'Pendente' }, { valor: 'LIQUIDADO', rotulo: 'Pago' },
  ];
  readonly titulos: Record<Modal, string> = {
    cartao: 'Novo cartão', fatura: 'Nova fatura', financiamento: 'Novo financiamento', pagamento: 'Pagar obrigação',
  };

  readonly cartoes = signal<Cartao[]>([]);
  readonly contas = signal<Conta[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly obrigacoes = signal<Obrigacao[]>([]);
  readonly projecoes = signal<Projecao[]>([]);
  readonly financiamento = signal<Financiamento | null>(null);
  readonly cartaoSelecionado = signal<Cartao | null>(null);
  readonly pagarSelecionado = signal<Obrigacao | null>(null);
  readonly modal = signal<Modal | null>(null);
  readonly carregando = signal(false);
  readonly ocupado = signal(false);
  readonly erro = signal('');
  readonly erroModal = signal('');
  readonly feedback = signal('');

  readonly filtro = this.fb.group({
    contexto: this.fb.control<Contexto | null>(null),
    status: this.fb.control<Status | null>(null),
    inicio: this.fb.nonNullable.control(dataLocal(), Validators.required),
  });

  readonly cartaoForm = this.fb.group({
    identificacao: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100)]),
    contexto: this.fb.control<Contexto | null>(null, Validators.required),
  });

  readonly vinculos = this.fb.group({
    categoriaId: this.fb.control<number | null>(null, Validators.required),
    contaId: this.fb.control<number | null>(null, Validators.required),
  });

  readonly faturaForm = this.fb.nonNullable.group({
    referencia: ['', Validators.required],
    vencimento: ['', Validators.required],
    valor: ['', [Validators.required, Validators.pattern(moedaPositiva)]],
  });

  readonly financiamentoForm = this.fb.group({
    descricao: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(160)]),
    contexto: this.fb.control<Contexto | null>(null, Validators.required),
    valorParcela: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(moedaPositiva)]),
    quantidadeParcelas: this.fb.nonNullable.control(1, [Validators.required, Validators.min(1), Validators.max(1200)]),
    proximoVencimento: this.fb.nonNullable.control('', Validators.required),
    demaisVencimentos: this.fb.nonNullable.array<string>([]),
  });

  readonly pagamentoForm = this.fb.nonNullable.group({
    valor: ['', [Validators.required, Validators.pattern(moedaPositiva)]],
    dataLiquidacao: ['', Validators.required],
  });

  private readonly contextoFinanciamento = toSignal(this.financiamentoForm.controls.contexto.valueChanges,
    { initialValue: null });
  readonly contasCompativeis = computed(() => {
    const contexto = this.modal() === 'fatura' ? this.cartaoSelecionado()?.contexto : this.contextoFinanciamento();
    return this.contas().filter(conta => conta.ativo && conta.contexto === contexto);
  });

  constructor() {
    this.financiamentoForm.controls.quantidadeParcelas.valueChanges.pipe(takeUntilDestroyed(this.destroy))
      .subscribe(quantidade => this.ajustarVencimentos(quantidade));
    this.carregar();
  }

  carregar() {
    if (this.carregando()) return;
    const filtro = this.filtro.getRawValue();
    if (this.filtro.invalid) {
      this.erro.set('Informe a data inicial da projeção.');
      return;
    }
    this.erro.set('');
    this.carregando.set(true);
    forkJoin({
      cartoes: this.api.listarCartoes(),
      contas: this.contasApi.listar(),
      categorias: this.categoriasApi.listar(),
      obrigacoes: this.api.listarObrigacoes(filtro.contexto, filtro.status),
      projecoes: this.api.projetar(filtro.inicio, filtro.contexto),
    }).pipe(takeUntilDestroyed(this.destroy), finalize(() => this.carregando.set(false))).subscribe({
      next: dados => {
        this.cartoes.set(dados.cartoes);
        this.contas.set(dados.contas);
        this.categorias.set(dados.categorias.filter(categoria => categoria.ativo && categoria.tipo === 'DESPESA'));
        this.obrigacoes.set(dados.obrigacoes);
        this.projecoes.set(dados.projecoes);
      },
      error: (erro: unknown) => this.erro.set(problemaCadastro(erro).mensagem),
    });
  }

  abrirCartao() {
    this.cartaoForm.reset();
    this.abrir('cartao');
  }

  abrirFatura(cartao: Cartao) {
    this.cartaoSelecionado.set(cartao);
    this.vinculos.reset();
    this.faturaForm.reset({ referencia: dataLocal().slice(0, 7) });
    this.abrir('fatura');
  }

  abrirFinanciamento() {
    this.financiamentoForm.controls.demaisVencimentos.clear();
    this.financiamentoForm.reset();
    this.vinculos.reset();
    this.chaveFinanciamento = crypto.randomUUID();
    this.abrir('financiamento');
  }

  abrirPagamento(obrigacao: Obrigacao) {
    this.pagarSelecionado.set(obrigacao);
    this.pagamentoForm.reset({ valor: obrigacao.lancamento.valorPrevisto, dataLiquidacao: dataLocal() });
    this.abrir('pagamento');
  }

  fechar() {
    if (!this.ocupado()) this.modal.set(null);
  }

  alterarStatus(cartao: Cartao) {
    this.executar(this.api.alterarStatus(cartao), cartao.ativo ? 'Cartão inativado.' : 'Cartão ativado.');
  }

  verFinanciamento(id: number) {
    this.api.buscarFinanciamento(id).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: contrato => this.financiamento.set(contrato),
      error: (erro: unknown) => this.erro.set(problemaCadastro(erro).mensagem),
    });
  }

  salvarCartao() {
    const dados = this.cartaoForm.getRawValue();
    if (this.cartaoForm.invalid || !dados.contexto) {
      this.erroModal.set('Informe a identificação e o contexto do cartão.');
      return;
    }
    this.executar(this.api.criarCartao(dados.identificacao, dados.contexto), 'Cartão cadastrado.');
  }

  salvarFatura() {
    const cartao = this.cartaoSelecionado();
    const { categoriaId, contaId } = this.vinculos.getRawValue();
    const dados = this.faturaForm.getRawValue();
    if (!cartao || !categoriaId || !contaId || this.faturaForm.invalid) {
      this.erroModal.set('Informe referência, vencimento, valor positivo, categoria e conta.');
      return;
    }
    this.executar(this.api.criarFatura(cartao.id, { ...dados, categoriaId, contaId,
      valor: dados.valor.replace(',', '.') }), 'Fatura registrada.');
  }

  salvarFinanciamento() {
    const dados = this.financiamentoForm.getRawValue();
    const { categoriaId, contaId } = this.vinculos.getRawValue();
    if (this.financiamentoForm.invalid || !dados.contexto || !categoriaId || !contaId) {
      this.erroModal.set('Preencha os campos, incluindo os vencimentos de todas as parcelas.');
      return;
    }
    this.executar(this.api.criarFinanciamento({ ...dados, contexto: dados.contexto, categoriaId, contaId,
      valorParcela: dados.valorParcela.replace(',', '.') }, this.chaveFinanciamento), 'Financiamento cadastrado.');
  }

  pagar() {
    const obrigacao = this.pagarSelecionado();
    const { valor, dataLiquidacao } = this.pagamentoForm.getRawValue();
    if (!obrigacao || this.pagamentoForm.invalid) {
      this.erroModal.set('Informe a data efetiva e o valor positivo da quitação integral.');
      return;
    }
    this.executar(this.lancamentosApi.liquidar(obrigacao.lancamento.id, valor.replace(',', '.'), dataLiquidacao),
      'Pagamento registrado.');
  }

  private ajustarVencimentos(quantidade: number) {
    const datas = this.financiamentoForm.controls.demaisVencimentos;
    const novas = Number.isInteger(quantidade) && quantidade > 0 && quantidade <= 1200 ? quantidade - 1 : 0;
    while (datas.length > novas) datas.removeAt(datas.length - 1);
    while (datas.length < novas) datas.push(this.fb.nonNullable.control('', Validators.required));
  }

  private abrir(modal: Modal) {
    this.erroModal.set('');
    this.modal.set(modal);
  }

  private executar(requisicao: Observable<unknown>, sucesso: string) {
    if (this.ocupado()) return;
    this.feedback.set('');
    this.erro.set('');
    this.erroModal.set('');
    this.ocupado.set(true);
    requisicao.pipe(takeUntilDestroyed(this.destroy), finalize(() => this.ocupado.set(false))).subscribe({
      next: () => {
        this.modal.set(null);
        this.feedback.set(sucesso);
        this.financiamento.set(null);
        this.carregar();
      },
      error: (erro: unknown) => (this.modal() ? this.erroModal : this.erro).set(problemaCadastro(erro).mensagem),
    });
  }
}
