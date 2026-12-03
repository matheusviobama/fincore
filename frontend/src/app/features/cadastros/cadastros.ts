import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { TagModule } from 'primeng/tag';
import { Observable, finalize } from 'rxjs';
import { CategoriasApi, ContasApi } from './cadastros.api';
import { formatarBrl, problemaCadastro } from './cadastros-formatacao';
import { Categoria, Conta, contextos, tiposCategoria, tiposConta } from './cadastros.models';

type Registro = Conta | Categoria;

function opcoes(rotulos: Record<string, string>) {
  return Object.entries(rotulos).map(([valor, rotulo]) => ({ valor, rotulo }));
}

function normalizarPesquisa(valor: string): string {
  return valor.trim().toLocaleLowerCase('pt-BR').normalize('NFD').replace(/\p{M}/gu, '');
}

@Component({
  imports: [FormsModule, ReactiveFormsModule, ButtonModule, ConfirmDialogModule, DialogModule, InputTextModule, SelectModule, TagModule],
  providers: [ConfirmationService],
  templateUrl: './cadastros.html',
  styleUrl: './cadastros.scss',
})
export class Cadastros {
  private readonly contasApi = inject(ContasApi);
  private readonly categoriasApi = inject(CategoriasApi);
  private readonly confirmacao = inject(ConfirmationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly contas = inject(ActivatedRoute).snapshot.data['cadastro'] === 'contas';
  private readonly api = this.contas ? this.contasApi : this.categoriasApi;
  protected readonly titulo = this.contas ? 'Contas financeiras' : 'Categorias';
  protected readonly entidade = this.contas ? 'conta' : 'categoria';
  protected readonly contextos = contextos;
  protected readonly opcoesContexto = opcoes(contextos);
  protected readonly opcoesTipo = opcoes(this.contas ? tiposConta : tiposCategoria);
  protected readonly filtroPrincipal = this.contas ? 'Contexto' : 'Tipo';
  protected readonly opcoesFiltro = [
    { valor: '', rotulo: this.contas ? 'Todos os contextos' : 'Todos os tipos' },
    ...(this.contas ? this.opcoesContexto : this.opcoesTipo),
  ];
  protected readonly opcoesStatus = [
    { valor: '', rotulo: 'Todos os status' },
    { valor: 'ativo', rotulo: 'Ativos' },
    { valor: 'inativo', rotulo: 'Inativos' },
  ];

  private readonly registros = signal<Registro[]>([]);
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly modal = signal(false);
  protected readonly selecionado = signal<Registro | null>(null);
  protected readonly erroLista = signal('');
  protected readonly feedback = signal({ mensagem: '', erro: false });
  protected readonly erroFormulario = signal('');
  protected readonly pesquisa = signal('');
  protected readonly filtro = signal('');
  protected readonly status = signal('');
  protected readonly formatarBrl = formatarBrl;

  protected readonly indicadores = computed(() => {
    const registros = this.registros();
    return this.contas ? [
      { rotulo: 'Total de contas', valor: registros.length, icone: 'pi-wallet' },
      { rotulo: 'Contas PF', valor: registros.filter(r => 'contexto' in r && r.contexto === 'PF').length, icone: 'pi-user' },
      { rotulo: 'Contas PJ', valor: registros.filter(r => 'contexto' in r && r.contexto === 'PJ').length, icone: 'pi-building' },
    ] : [
      { rotulo: 'Categorias de receitas', valor: registros.filter(r => r.tipo === 'RECEITA').length, icone: 'pi-arrow-down-left' },
      { rotulo: 'Categorias de despesas', valor: registros.filter(r => r.tipo === 'DESPESA').length, icone: 'pi-arrow-up-right' },
    ];
  });

  protected readonly filtrados = computed(() => {
    const pesquisa = normalizarPesquisa(this.pesquisa());
    const filtro = this.filtro();
    const status = this.status();
    return this.registros().filter(registro =>
      normalizarPesquisa(registro.nome).includes(pesquisa)
      && (!filtro || filtro === ('contexto' in registro ? registro.contexto : registro.tipo))
      && (!status || registro.ativo === (status === 'ativo')),
    );
  });

  protected readonly formulario = this.fb.group({
    nome: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    tipo: this.fb.control<Registro['tipo'] | ''>('', Validators.required),
    contexto: this.fb.control<Conta['contexto'] | ''>('', Validators.required),
    saldoInicial: ['', [
      Validators.required,
      Validators.pattern(/^-?\d{1,17}([,.]\d{1,2})?$/),
    ]],
    dataSaldoInicial: ['', Validators.required],
  });

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.erroLista.set('');
    this.carregando.set(true);
    const lista: Observable<Registro[]> = this.api.listar();
    lista.pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.carregando.set(false)),
    ).subscribe({
      next: registros => this.registros.set(registros),
      error: erro => this.erroLista.set(problemaCadastro(erro).mensagem),
    });
  }

  protected rotuloTipo(registro: Registro): string {
    return 'contexto' in registro ? tiposConta[registro.tipo] : tiposCategoria[registro.tipo];
  }

  protected abrir(registro?: Registro): void {
    this.feedback.set({ mensagem: '', erro: false });
    if (registro) {
      this.executar(this.api.buscar(registro.id), atual => this.prepararFormulario(atual));
      return;
    }
    this.prepararFormulario(null);
  }

  protected salvar(): void {
    if (this.ocupado()) return;
    this.formulario.markAllAsTouched();
    if (this.formulario.invalid) return;

    const { nome, tipo, contexto, saldoInicial, dataSaldoInicial } = this.formulario.getRawValue();
    const editado = this.selecionado();
    const nomeLimpo = nome.trim();
    let operacao: Observable<Registro>;

    if (this.contas) {
      if (!tipo || tipo === 'RECEITA' || tipo === 'DESPESA') return;
      if (editado) {
        operacao = this.contasApi.editar(editado.id, { nome: nomeLimpo, tipo });
      } else {
        if (!contexto) return;
        operacao = this.contasApi.criar({
          nome: nomeLimpo, tipo, contexto, saldoInicial: saldoInicial.replace(',', '.'), dataSaldoInicial,
        });
      }
    } else if (editado) {
      operacao = this.categoriasApi.editar(editado.id, { nome: nomeLimpo });
    } else {
      if (tipo !== 'RECEITA' && tipo !== 'DESPESA') return;
      operacao = this.categoriasApi.criar({ nome: nomeLimpo, tipo });
    }

    this.erroFormulario.set('');
    this.executar(operacao, () => {
      this.modal.set(false);
      this.feedback.set({ mensagem: editado ? 'Alterações salvas.' : 'Cadastro incluído.', erro: false });
      this.carregar();
    });
  }

  protected confirmarStatus(registro: Registro): void {
    const ativo = !registro.ativo;
    const acao = ativo ? 'Ativar' : 'Inativar';
    this.confirmacao.confirm({
      header: `${acao} ${this.entidade}`,
      message: `${acao} “${registro.nome}”?`,
      acceptLabel: acao,
      rejectLabel: 'Cancelar',
      accept: () => {
        this.feedback.set({ mensagem: '', erro: false });
        this.executar(this.api.alterarStatus(registro.id, ativo), () => {
          this.feedback.set({ mensagem: ativo ? 'Cadastro ativado.' : 'Cadastro inativado.', erro: false });
          this.carregar();
        });
      },
    });
  }

  protected mensagemCampo(campo: keyof typeof this.formulario.controls): string {
    const controle = this.formulario.controls[campo];
    if (!controle.touched || !controle.errors) return '';
    if (controle.errors['servidor']) return controle.errors['servidor'];
    if (controle.hasError('maxlength')) return 'Informe até 100 caracteres.';
    if (campo === 'saldoInicial' && controle.hasError('pattern')) {
      return 'Use até 17 dígitos inteiros e duas casas decimais.';
    }
    return 'Preencha este campo.';
  }

  private prepararFormulario(registro: Registro | null): void {
    const conta = registro && 'contexto' in registro ? registro : null;
    this.selecionado.set(registro);
    this.erroFormulario.set('');
    this.formulario.reset({
      nome: registro?.nome ?? '',
      tipo: { value: registro?.tipo ?? '', disabled: !this.contas && !!registro },
      contexto: { value: conta?.contexto ?? '', disabled: !this.contas || !!registro },
      saldoInicial: { value: conta?.saldoInicial.replace('.', ',') ?? '', disabled: !this.contas || !!registro },
      dataSaldoInicial: { value: conta?.dataSaldoInicial ?? '', disabled: !this.contas || !!registro },
    });
    this.modal.set(true);
  }

  private executar(operacao: Observable<Registro>, concluir: (registro: Registro) => void): void {
    if (this.ocupado()) return;
    this.ocupado.set(true);
    operacao.pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.ocupado.set(false)),
    ).subscribe({
      next: concluir,
      error: erro => {
        const problema = problemaCadastro(erro);
        if (!this.modal()) {
          this.feedback.set({ mensagem: problema.mensagem, erro: true });
          return;
        }
        this.erroFormulario.set(problema.mensagem);
        for (const [campo, mensagem] of Object.entries(problema.campos)) {
          const controle: AbstractControl | null = this.formulario.get(campo);
          if (controle?.enabled) controle.setErrors({ ...controle.errors, servidor: mensagem });
        }
      },
    });
  }
}
