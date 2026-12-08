import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TagModule } from 'primeng/tag';
import { catchError, debounceTime, finalize, forkJoin, merge, Observable, of, startWith, Subject, switchMap } from 'rxjs';
import { CategoriasApi, ContasApi } from '../cadastros/cadastros.api';
import { formatarBrl, problemaCadastro } from '../cadastros/cadastros-formatacao';
import { Categoria, Conta, contextos } from '../cadastros/cadastros.models';
import { Contexto, Lancamento, LancamentosApi, ListaLancamentos, Status, TipoLancamento } from './lancamentos.api';

const moedaPositiva = /^(?=.*[1-9])[0-9]{1,17}(?:[,.][0-9]{1,2})?$/;

function dataLocal(data = new Date()): string {
  return [data.getFullYear(), data.getMonth() + 1, data.getDate()]
    .map(parte => String(parte).padStart(2, '0')).join('-');
}

@Component({
  selector: 'app-movimentacoes',
  imports: [ReactiveFormsModule, ButtonModule, ConfirmDialogModule, DialogModule, InputTextModule, SelectModule, TagModule],
  providers: [ConfirmationService],
  templateUrl: './movimentacoes.html',
  styleUrl: '../cadastros/cadastros.scss',
})
export class Movimentacoes {
  private readonly api = inject(LancamentosApi);
  private readonly contasApi = inject(ContasApi);
  private readonly categoriasApi = inject(CategoriasApi);
  private readonly confirmar = inject(ConfirmationService);
  private readonly destroy = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private readonly recarregar = new Subject<void>();

  readonly tipo = inject(ActivatedRoute).snapshot.data['tipo'] as TipoLancamento;
  readonly receita = this.tipo === 'RECEITA';
  readonly titulo = this.receita ? 'Receitas' : 'Despesas';
  readonly acaoLiquidar = this.receita ? 'Receber' : 'Pagar';
  readonly formatarBrl = formatarBrl;
  readonly opcoesContexto = Object.entries(contextos).map(([valor, rotulo]) => ({ valor, rotulo }));
  readonly status = {
    PENDENTE: { rotulo: 'Pendente', cor: 'warn' },
    LIQUIDADO: { rotulo: 'Liquidado', cor: 'success' },
    CANCELADO: { rotulo: 'Cancelado', cor: 'secondary' },
  } as const;
  readonly opcoesStatus = Object.entries(this.status).map(([valor, status]) => ({ valor, ...status }));

  readonly filtros = this.fb.group({
    mes: this.fb.nonNullable.control(dataLocal().slice(0, 7)),
    contexto: this.fb.control<Contexto | null>(null),
    categoriaId: this.fb.control<number | null>(null),
    contaId: this.fb.control<number | null>(null),
    status: this.fb.control<Status | null>(null),
    descricao: this.fb.nonNullable.control(''),
  });

  readonly formulario = this.fb.group({
    descricao: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(200)]),
    contexto: this.fb.control<Contexto | null>(null, Validators.required),
    categoriaId: this.fb.control<number | null>(null, Validators.required),
    contaId: this.fb.control<number | null>(null, Validators.required),
    valorPrevisto: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(moedaPositiva)]),
    dataCompetencia: this.fb.nonNullable.control('', Validators.required),
    dataVencimento: this.fb.nonNullable.control(''),
  });

  readonly liquidacao = this.fb.nonNullable.group({
    valor: ['', [Validators.required, Validators.pattern(moedaPositiva)]],
    dataLiquidacao: ['', Validators.required],
  });

  readonly carregando = signal(true);
  readonly carregandoCadastros = signal(true);
  readonly ocupado = signal(false);
  readonly erroLista = signal('');
  readonly erroCadastros = signal('');
  readonly erroModal = signal('');
  readonly feedback = signal('');
  readonly erroAcao = signal('');
  readonly lista = signal<ListaLancamentos | null>(null);
  readonly contas = signal<Conta[]>([]);
  readonly categorias = signal<Categoria[]>([]);
  readonly modal = signal<'edicao' | 'liquidacao' | null>(null);
  readonly selecionado = signal<Lancamento | undefined>(undefined);

  readonly contextoFiltro = toSignal(this.filtros.controls.contexto.valueChanges, { initialValue: null });
  readonly contextoEdicao = toSignal(this.formulario.controls.contexto.valueChanges, { initialValue: null });
  readonly contasFiltro = computed(() => this.contas().filter(conta =>
    !this.contextoFiltro() || conta.contexto === this.contextoFiltro()));
  readonly contasEdicao = computed(() => this.contas().filter(conta =>
    conta.ativo && conta.contexto === this.contextoEdicao()));
  readonly categoriasAtivas = computed(() => this.categorias().filter(categoria => categoria.ativo));

  constructor() {
    this.carregarCadastros();
    this.filtros.controls.contexto.valueChanges.pipe(takeUntilDestroyed(this.destroy)).subscribe(() => {
      this.filtros.controls.contaId.setValue(null);
    });
    merge(this.filtros.valueChanges.pipe(debounceTime(200)), this.recarregar).pipe(
      startWith(undefined),
      switchMap(() => {
        this.carregando.set(true);
        this.erroLista.set('');
        const { mes, ...filtros } = this.filtros.getRawValue();
        const [ano, numeroMes] = mes.split('-').map(Number);
        const inicio = mes ? `${mes}-01` : null;
        const fim = mes ? dataLocal(new Date(ano, numeroMes, 0)) : null;
        return this.api.listar({ ...filtros, tipo: this.tipo, inicio, fim }).pipe(
          catchError((erro: unknown) => {
            this.erroLista.set(problemaCadastro(erro).mensagem);
            return of(null);
          }),
        );
      }),
      takeUntilDestroyed(this.destroy),
    ).subscribe(lista => {
      this.lista.set(lista);
      this.carregando.set(false);
    });
  }

  carregarCadastros() {
    this.carregandoCadastros.set(true);
    this.erroCadastros.set('');
    forkJoin([this.contasApi.listar(), this.categoriasApi.listar()]).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => this.carregandoCadastros.set(false)),
    ).subscribe({
      next: ([contas, categorias]) => {
        this.contas.set(contas);
        this.categorias.set(categorias.filter(categoria => categoria.tipo === this.tipo));
      },
      error: () => this.erroCadastros.set('Não foi possível carregar as contas e categorias.'),
    });
  }

  atualizarLista() {
    this.recarregar.next();
  }

  abrirEdicao(registro?: Lancamento) {
    this.selecionado.set(registro);
    this.formulario.reset({
      descricao: registro?.descricao ?? '',
      contexto: registro?.contexto ?? null,
      categoriaId: this.categoriasAtivas().find(c => c.id === registro?.categoriaId)?.id ?? null,
      contaId: this.contas().find(c => c.ativo && c.id === registro?.contaId)?.id ?? null,
      valorPrevisto: registro?.valorPrevisto ?? '',
      dataCompetencia: registro?.dataCompetencia ?? '',
      dataVencimento: registro?.dataVencimento ?? '',
    });
    this.erroModal.set('');
    this.modal.set('edicao');
  }

  salvar() {
    if (this.ocupado()) return;
    this.formulario.markAllAsTouched();
    const dados = this.formulario.getRawValue();
    const { contexto, categoriaId, contaId } = dados;
    if (this.formulario.invalid || !contexto || !categoriaId || !contaId) {
      this.erroModal.set('Preencha os campos obrigatórios e informe um valor positivo com até duas casas decimais.');
      return;
    }
    this.executar(this.api.salvar(this.tipo, {
      ...dados, contexto, categoriaId, contaId, dataVencimento: dados.dataVencimento || null,
      valorPrevisto: dados.valorPrevisto.replace(',', '.'),
    }, this.selecionado()?.id), 'Lançamento salvo.');
  }

  abrirLiquidacao(registro: Lancamento) {
    this.selecionado.set(registro);
    this.liquidacao.reset({ valor: registro.valorPrevisto, dataLiquidacao: dataLocal() });
    this.erroModal.set('');
    this.modal.set('liquidacao');
  }

  liquidar() {
    const registro = this.selecionado();
    if (this.ocupado() || !registro) return;
    if (this.liquidacao.invalid) {
      this.erroModal.set('Informe a data efetiva e um valor positivo com até duas casas decimais.');
      return;
    }
    const { valor, dataLiquidacao } = this.liquidacao.getRawValue();
    this.executar(this.api.liquidar(registro.id, valor.replace(',', '.'), dataLiquidacao), 'Liquidação registrada.');
  }

  cancelar(registro: Lancamento) {
    this.confirmar.confirm({
      header: 'Cancelar lançamento',
      message: `Cancelar “${registro.descricao}”?`,
      rejectLabel: 'Voltar',
      acceptLabel: 'Confirmar cancelamento',
      accept: () => this.executar(this.api.cancelar(registro.id), 'Lançamento cancelado.'),
    });
  }

  private executar(operacao: Observable<Lancamento>, mensagem: string) {
    if (this.ocupado()) return;
    this.erroModal.set('');
    this.erroAcao.set('');
    this.feedback.set('');
    this.ocupado.set(true);
    operacao.pipe(takeUntilDestroyed(this.destroy), finalize(() => this.ocupado.set(false))).subscribe({
      next: () => {
        this.modal.set(null);
        this.feedback.set(mensagem);
        this.atualizarLista();
      },
      error: (erro: unknown) => (this.modal() ? this.erroModal : this.erroAcao).set(problemaCadastro(erro).mensagem),
    });
  }
}
