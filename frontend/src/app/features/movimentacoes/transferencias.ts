import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { catchError, finalize, of, startWith, Subject, switchMap } from 'rxjs';
import { ContasApi } from '../cadastros/cadastros.api';
import { formatarBrl, problemaCadastro } from '../cadastros/cadastros-formatacao';
import { Conta } from '../cadastros/cadastros.models';
import { dataLocal, exibirData, moedaPositiva } from './movimentacoes-formatacao';

type ContaTransferencia = Pick<Conta, 'id' | 'nome' | 'contexto'>;

interface Transferencia {
  id: number;
  origem: ContaTransferencia;
  destino: ContaTransferencia;
  valor: string;
  dataTransferencia: string;
  descricao: string | null;
}

@Component({
  selector: 'app-transferencias',
  imports: [ReactiveFormsModule, RouterLink, ButtonModule, DialogModule, InputTextModule, SelectModule],
  templateUrl: './transferencias.html',
  styleUrl: '../cadastros/cadastros.scss',
})
export class Transferencias {
  private readonly contasApi = inject(ContasApi);
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);
  private readonly destroy = inject(DestroyRef);
  private readonly recarregar = new Subject<void>();
  private readonly url = '/api/v1/transferencias';
  private chave = '';

  readonly formatarBrl = formatarBrl;
  readonly exibirData = exibirData;
  readonly contas = signal<Conta[]>([]);
  readonly opcoes = computed(() => this.contas().map(conta => ({ ...conta, rotulo: `${conta.nome} (${conta.contexto})` })));
  readonly ativas = computed(() => this.opcoes().filter(conta => conta.ativo));
  readonly lista = signal<Transferencia[]>([]);
  readonly carregando = signal(true);
  readonly carregandoContas = signal(true);
  readonly ocupado = signal(false);
  readonly modal = signal(false);
  readonly erroContas = signal('');
  readonly erroLista = signal('');
  readonly erroModal = signal('');
  readonly feedback = signal('');

  readonly filtros = this.fb.group({
    origemId: this.fb.control<number | null>(null),
    destinoId: this.fb.control<number | null>(null),
    inicio: this.fb.nonNullable.control(''),
    fim: this.fb.nonNullable.control(''),
  });

  readonly formulario = this.fb.group({
    origemId: this.fb.control<number | null>(null, Validators.required),
    destinoId: this.fb.control<number | null>(null, Validators.required),
    descricao: this.fb.nonNullable.control('', Validators.maxLength(200)),
    valor: this.fb.nonNullable.control('', [Validators.required, Validators.pattern(moedaPositiva)]),
    dataTransferencia: this.fb.nonNullable.control('', Validators.required),
  });

  constructor() {
    this.carregarContas();
    this.recarregar.pipe(startWith(undefined), switchMap(() => {
      this.carregando.set(true);
      this.erroLista.set('');
      let params = new HttpParams();
      for (const [nome, valor] of Object.entries(this.filtros.getRawValue())) {
        if (valor !== null && valor !== '') params = params.set(nome, valor);
      }
      return this.http.get<Transferencia[]>(this.url, { params }).pipe(catchError((erro: unknown) => {
        this.erroLista.set(problemaCadastro(erro).mensagem);
        return of([]);
      }));
    }), takeUntilDestroyed(this.destroy)).subscribe(lista => {
      this.lista.set(lista);
      this.carregando.set(false);
    });
  }

  carregarContas() {
    this.carregandoContas.set(true);
    this.erroContas.set('');
    this.contasApi.listar().pipe(takeUntilDestroyed(this.destroy),
      finalize(() => this.carregandoContas.set(false))).subscribe({
      next: contas => this.contas.set(contas),
      error: () => this.erroContas.set('Não foi possível carregar as contas.'),
    });
  }

  buscar() {
    this.recarregar.next();
  }

  abrir() {
    this.formulario.reset({ dataTransferencia: dataLocal() });
    this.chave = globalThis.crypto.randomUUID();
    this.erroModal.set('');
    this.modal.set(true);
  }

  salvar() {
    if (this.ocupado()) return;
    const dados = this.formulario.getRawValue();
    if (this.formulario.invalid || dados.origemId === dados.destinoId) {
      this.erroModal.set('Informe contas distintas, uma data e um valor positivo com até duas casas decimais.');
      return;
    }
    this.ocupado.set(true);
    this.feedback.set('');
    this.erroModal.set('');
    this.http.post<Transferencia>(this.url, { ...dados, valor: dados.valor.replace(',', '.') },
      { headers: { 'Idempotency-Key': this.chave } }).pipe(
        takeUntilDestroyed(this.destroy), finalize(() => this.ocupado.set(false)),
      ).subscribe({
        next: () => {
          this.modal.set(false);
          this.feedback.set('Transferência registrada.');
          this.buscar();
        },
        error: (erro: unknown) => this.erroModal.set(problemaCadastro(erro).mensagem),
      });
  }
}
