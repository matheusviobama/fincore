import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Relatorios } from './relatorios';

const url = '/api/v1/relatorios';
const zero = '0.00';

describe('Relatórios financeiros', () => {
  it('aplica mês, contexto e referência, mantendo valores exatos e o CSV com os mesmos filtros', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl('/relatorios', Relatorios);
    const inicial = http.expectOne(req => req.url === url);
    inicial.flush(null, { status: 503, statusText: 'Unavailable' });

    componente.filtro.patchValue({ mes: '2042-02', contexto: 'PJ', referencia: '2042-02-15', diasProximos: 20 });
    componente.consultar();
    const req = http.expectOne(req => req.url === url);
    expect(req.request.params.get('mes')).toBe('2042-02');
    expect(req.request.params.get('contexto')).toBe('PJ');
    expect(req.request.params.get('referencia')).toBe('2042-02-15');
    expect(req.request.params.get('diasProximos')).toBe('20');

    const valor = '12345678901234567.89';
    req.flush({
      mes: '2042-02', contexto: 'PJ', referencia: '2042-02-15', diasProximos: 20,
      mensal: { mes: '2042-02', receitasPrevistas: valor, receitasRecebidas: zero, despesasPrevistas: zero,
        despesasPagas: zero, resultado: zero },
      transferenciasLiquidas: zero, fluxoCaixa: zero, saldos: [], categorias: [], evolucao: [], projecoes: [],
      pendencias: { aReceber: valor, aPagar: zero, vencidas: 0, proximas: 1, registros: [] }, empresa: null,
    });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('R$\u00a012.345.678.901.234.567,89');
    const link = harness.routeNativeElement?.querySelector('a[download]');
    expect(link?.getAttribute('href')).toBe(url + '/csv?' + req.request.params.toString());
    http.verify();
  });
});
