import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Lancamento, TipoLancamento } from './lancamentos.api';
import { Movimentacoes } from './movimentacoes';

const url = '/api/v1/lancamentos';
const valor = '12345678901234567.89';

const despesa: Lancamento = {
  id: 10, tipo: 'DESPESA', descricao: 'Registro sintético', contexto: 'PF', categoriaId: 3,
  categoria: 'Despesa de teste', contaId: 1, conta: 'Conta PF', status: 'PENDENTE', valorPrevisto: valor,
  dataCompetencia: '2026-10-20', dataVencimento: '2026-10-25', dataLiquidacao: null, valorLiquidado: null,
};

describe('Movimentações financeiras', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes)],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function responderLista(tipo: TipoLancamento, registros: Lancamento[] = []) {
    const req = http.expectOne(r => r.url === url && r.method === 'GET');
    expect(req.request.params.get('tipo')).toBe(tipo);
    req.flush({
      registros, previsto: registros.length ? valor : '0.00', liquidado: '0.00',
      pendente: registros.length ? valor : '0.00',
    });
    return req.request.params;
  }

  async function abrir(tipo: TipoLancamento = 'DESPESA') {
    const rota = tipo === 'DESPESA' ? '/despesas' : '/receitas';
    const harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl(rota, Movimentacoes);
    http.expectOne('/api/v1/contas').flush([
      { id: 1, nome: 'Conta PF', contexto: 'PF', ativo: true },
      { id: 2, nome: 'Conta PJ', contexto: 'PJ', ativo: true },
      { id: 5, nome: 'Conta inativa', contexto: 'PF', ativo: false },
    ]);
    http.expectOne('/api/v1/categorias').flush([
      { id: 3, nome: 'Despesa de teste', tipo: 'DESPESA', ativo: true },
      { id: 4, nome: 'Receita de teste', tipo: 'RECEITA', ativo: true },
      { id: 6, nome: 'Categoria inativa', tipo, ativo: false },
    ]);
    const params = responderLista(tipo, tipo === 'DESPESA' ? [despesa] : []);
    harness.detectChanges();
    return { harness, componente, params };
  }

  it('carrega despesas e exibe valores do servidor sem perda decimal', async () => {
    const { harness, params } = await abrir();
    expect(params.get('inicio')).toMatch(/^\d{4}-\d{2}-01$/);
    expect(params.get('fim')).toMatch(/^\d{4}-\d{2}-(28|29|30|31)$/);
    expect(harness.routeNativeElement?.textContent).toContain('R$\u00a012.345.678.901.234.567,89');
    expect(harness.routeNativeElement?.querySelector('tbody')?.textContent).toContain('Registro sintético');
  });

  it('carrega receitas e envia os filtros combinados à API', async () => {
    const { componente, harness } = await abrir('RECEITA');
    componente.filtros.patchValue({
      mes: '2024-02', contexto: 'PJ', categoriaId: 4, contaId: 2, status: 'PENDENTE', descricao: 'Teste',
    });
    await new Promise(resolve => setTimeout(resolve, 250));
    const params = responderLista('RECEITA');
    expect(Object.fromEntries(params.keys().map(chave => [chave, params.get(chave)]))).toEqual({
      tipo: 'RECEITA', inicio: '2024-02-01', fim: '2024-02-29', contexto: 'PJ',
      categoriaId: '4', contaId: '2', status: 'PENDENTE', descricao: 'Teste',
    });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Nenhum lançamento');
  });

  it('usa cadastros ativos compatíveis e envia decimal textual na inclusão e edição', async () => {
    const { componente } = await abrir();
    componente.abrirEdicao();
    componente.formulario.setValue({
      descricao: despesa.descricao, contexto: 'PF', categoriaId: 3, contaId: 1,
      valorPrevisto: valor.replace('.', ','), dataCompetencia: despesa.dataCompetencia, dataVencimento: '',
    });
    expect(componente.contasEdicao().map(c => c.id)).toEqual([1]);
    expect(componente.categoriasAtivas().map(c => c.id)).toEqual([3]);
    componente.salvar();
    const inclusao = http.expectOne({ method: 'POST', url });
    expect(inclusao.request.body).toMatchObject({ tipo: 'DESPESA', valorPrevisto: valor, dataVencimento: null });
    inclusao.flush(despesa);
    responderLista('DESPESA', [despesa]);

    componente.abrirEdicao(despesa);
    componente.formulario.controls.descricao.setValue('Registro alterado');
    componente.salvar();
    const edicao = http.expectOne({ method: 'PUT', url: `${url}/10` });
    expect(edicao.request.body.descricao).toBe('Registro alterado');
    edicao.flush(despesa);
    responderLista('DESPESA');
  });

  it('envia valor e data efetivos e mantém o modal aberto se a API rejeitar a liquidação', async () => {
    const { componente } = await abrir();
    componente.abrirLiquidacao(despesa);
    componente.liquidacao.setValue({ valor: '89,50', dataLiquidacao: '2026-11-01' });
    componente.liquidar();
    const req = http.expectOne({ method: 'POST', url: `${url}/10/liquidar` });
    expect(req.request.body).toEqual({ valor: '89.50', dataLiquidacao: '2026-11-01' });
    req.flush({ detail: 'Lançamento encerrado.' }, { status: 409, statusText: 'Conflict' });
    expect(componente.erroModal()).toBe('Lançamento encerrado.');
    expect(componente.modal()).toBe('liquidacao');

    componente.liquidar();
    http.expectOne({ method: 'POST', url: `${url}/10/liquidar` }).flush({ ...despesa, status: 'LIQUIDADO' });
    responderLista('DESPESA');
    expect(componente.modal()).toBeNull();
    expect(componente.feedback()).toBe('Liquidação registrada.');
  });
});
