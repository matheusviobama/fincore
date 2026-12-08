import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Cartao, Obrigacao } from './contas-a-pagar.api';
import { ContasAPagar } from './contas-a-pagar';

const base = '/api/v1';
const cartao: Cartao = { id: 1, identificacao: 'Cartão sintético', contexto: 'PJ', ativo: true };
const fatura: Obrigacao = {
  id: 2, cartaoId: 1, referencia: '2026-12', financiamentoId: null, numeroParcela: null,
  lancamento: {
    id: 3, tipo: 'DESPESA', descricao: 'Fatura sintética', contexto: 'PJ', categoriaId: 5,
    categoria: 'Categoria sintética', contaId: 7, conta: 'Conta sintética PJ', status: 'PENDENTE',
    valorPrevisto: '12345678901234567.89', dataCompetencia: '2026-12-01', dataVencimento: '2027-01-10',
    dataLiquidacao: null, valorLiquidado: null, obrigacaoGerenciada: true,
  },
};

describe('Contas a pagar', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function responderCarga(obrigacoes: Obrigacao[] = []) {
    http.expectOne(`${base}/cartoes`).flush([cartao]);
    http.expectOne(`${base}/contas`).flush([
      { id: 7, nome: 'Conta sintética PJ', contexto: 'PJ', ativo: true },
      { id: 8, nome: 'Conta sintética PF', contexto: 'PF', ativo: true },
      { id: 9, nome: 'Conta inativa', contexto: 'PJ', ativo: false },
    ]);
    http.expectOne(`${base}/categorias`).flush([
      { id: 5, nome: 'Despesa sintética', tipo: 'DESPESA', ativo: true },
      { id: 6, nome: 'Receita sintética', tipo: 'RECEITA', ativo: true },
    ]);
    http.expectOne(req => req.url === `${base}/contas-a-pagar`).flush(obrigacoes);
    const projecao = http.expectOne(req => req.url === `${base}/financiamentos/projecao`);
    expect(projecao.request.params.get('inicio')).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    projecao.flush([{ mes: '2027-04', contexto: 'PJ', valor: '150.00' }]);
  }

  async function abrir() {
    const harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl('/contas-a-pagar', ContasAPagar);
    responderCarga([fatura]);
    harness.detectChanges();
    return { harness, componente };
  }

  it('registra fatura com cadastros compatíveis e envia o pagamento à liquidação da despesa', async () => {
    const { componente, harness } = await abrir();
    expect(harness.routeNativeElement?.textContent).toContain('R$\u00a012.345.678.901.234.567,89');
    componente.abrirFatura(cartao);
    harness.detectChanges();
    expect(componente.contasCompativeis().map(conta => conta.id)).toEqual([7]);
    expect(componente.categorias().map(categoria => categoria.id)).toEqual([5]);
    componente.vinculos.setValue({ contaId: 7, categoriaId: 5 });
    componente.faturaForm.setValue({ referencia: '2026-12', vencimento: '2027-01-10', valor: '100,15' });
    componente.salvarFatura();
    const cadastro = http.expectOne({ method: 'POST', url: `${base}/cartoes/1/faturas` });
    expect(cadastro.request.body).toEqual({
      referencia: '2026-12', vencimento: '2027-01-10', valor: '100.15', contaId: 7, categoriaId: 5,
    });
    cadastro.flush(fatura);
    responderCarga([fatura]);

    componente.abrirPagamento(fatura);
    harness.detectChanges();
    componente.pagamentoForm.setValue({ valor: '99,90', dataLiquidacao: '2027-01-10' });
    componente.pagar();
    const pagamento = http.expectOne({ method: 'POST', url: `${base}/lancamentos/3/liquidar` });
    expect(pagamento.request.body).toEqual({ valor: '99.90', dataLiquidacao: '2027-01-10' });
    pagamento.flush({ ...fatura.lancamento, status: 'LIQUIDADO', valorLiquidado: '99.90' });
    responderCarga();
    expect(componente.feedback()).toBe('Pagamento registrado.');
  });

  it('gera parcelas com as datas informadas e preserva precisão e chave após falha', async () => {
    const { componente, harness } = await abrir();
    componente.abrirFinanciamento();
    componente.financiamentoForm.patchValue({
      descricao: 'Contrato sintético', contexto: 'PJ', valorParcela: '250,25',
      quantidadeParcelas: 3, proximoVencimento: '2027-01-31',
    });
    componente.financiamentoForm.controls.demaisVencimentos.setValue(['2027-02-28', '2027-03-31']);
    componente.vinculos.setValue({ contaId: 7, categoriaId: 5 });
    harness.detectChanges();
    componente.salvarFinanciamento();
    const url = `${base}/financiamentos`;
    const req = http.expectOne({ method: 'POST', url });
    expect(req.request.body).toMatchObject({
      valorParcela: '250.25', quantidadeParcelas: 3, proximoVencimento: '2027-01-31',
      demaisVencimentos: ['2027-02-28', '2027-03-31'],
    });
    const chave = req.request.headers.get('Idempotency-Key');
    expect(chave).toBeTruthy();
    req.flush({ detail: 'Falha sintética.' }, { status: 503, statusText: 'Unavailable' });
    componente.salvarFinanciamento();
    const repeticao = http.expectOne({ method: 'POST', url });
    expect(repeticao.request.headers.get('Idempotency-Key')).toBe(chave);
    repeticao.flush({ id: 4 });
    responderCarga();
    expect(componente.feedback()).toBe('Financiamento cadastrado.');
  });
});
