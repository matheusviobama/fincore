import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Routes } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Cadastros } from './cadastros';
import { formatarBrl } from './cadastros-formatacao';
import { Categoria, Conta } from './cadastros.models';

const conta: Conta = {
  id: 1, nome: 'Poupança sintética', contexto: 'PF', tipo: 'POUPANCA',
  saldoInicial: '12345678901234567.89', dataSaldoInicial: '2026-01-01',
  ativo: true, criadoEm: '', atualizadoEm: '',
};
const categoria: Categoria = {
  id: 2, nome: 'Despesa sintética', tipo: 'DESPESA', ativo: false, criadoEm: '', atualizadoEm: '',
};

const routes: Routes = ['contas', 'categorias'].map(path => ({
  path, component: Cadastros, data: { cadastro: path },
}));

describe('Cadastros financeiros', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('preserva todos os dígitos na exibição em BRL', () => {
    expect(formatarBrl('-12345678901234567.89')).toBe('-R$\u00a012.345.678.901.234.567,89');
    expect(formatarBrl('0')).toBe('R$\u00a00,00');
  });

  it('combina pesquisa sem acentos com os cadastros retornados pela API', async () => {
    const harness = await RouterTestingHarness.create('/contas');
    http.expectOne('/api/v1/contas').flush([conta, { ...conta, id: 3, nome: 'Carteira PJ', contexto: 'PJ' }]);
    harness.detectChanges();

    const pagina = harness.routeNativeElement!;
    expect(pagina.textContent).toContain('R$\u00a012.345.678.901.234.567,89');
    expect(pagina.querySelectorAll('tbody tr')).toHaveLength(2);
    const pesquisa = pagina.querySelector<HTMLInputElement>('#pesquisa-cadastro')!;
    pesquisa.value = 'POUPANCA';
    pesquisa.dispatchEvent(new Event('input'));
    harness.detectChanges();

    expect(pagina.querySelectorAll('tbody tr')).toHaveLength(1);
    expect(pagina.querySelector('tbody')?.textContent).toContain(conta.nome);
  });

  it('carrega a categoria pelo ID e envia apenas o nome na edição', async () => {
    const harness = await RouterTestingHarness.create('/categorias');
    http.expectOne('/api/v1/categorias').flush([categoria]);
    harness.detectChanges();

    const pagina = harness.routeNativeElement!;
    pagina.querySelector<HTMLButtonElement>('tbody button')!.click();
    http.expectOne({ method: 'GET', url: '/api/v1/categorias/2' }).flush(categoria);
    harness.detectChanges();

    const nome = pagina.querySelector<HTMLInputElement>('#cadastro-nome')!;
    nome.value = 'Categoria revisada';
    nome.dispatchEvent(new Event('input'));
    pagina.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    const edicao = http.expectOne({ method: 'PUT', url: '/api/v1/categorias/2' });
    expect(edicao.request.body).toEqual({ nome: 'Categoria revisada' });
    edicao.flush({ detail: 'Nome já utilizado.', codigo: 'CADASTRO_DUPLICADO' },
      { status: 409, statusText: 'Conflict' });
    harness.detectChanges();
    expect(pagina.querySelector('form [role="alert"]')?.textContent).toContain('Nome já utilizado.');
  });
});
