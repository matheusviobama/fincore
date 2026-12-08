import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Empresa } from './empresa';

describe('Empresa PJ', () => {
  it('envia parâmetros explícitos e valores exatos para estimativa', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl('/empresa', Empresa);
    const mes = componente.mes.value;
    const base = '/api/v1/empresa';
    const responder = () => {
      http.expectOne(base + '?mes=' + mes).flush({
        faturamento: '7000.00', recebido: '0.00', despesasPagas: '0.00', tributosPagos: '0.00',
        resultadoCaixa: '0.00', obrigacoes: [], transferencias: [],
      });
      http.expectOne(base + '/parametros').flush([
        { id: 1, tipo: 'SIMPLES', inicio: mes, fim: mes, identificacao: 'Anexo informado', percentual: '8' },
      ]);
      http.expectOne('/api/v1/contas').flush([]);
      http.expectOne('/api/v1/categorias').flush([]);
    };
    responder();
    componente.abrir('estimativa');
    componente.estimativa.patchValue({
      parametroId: 1, referencia: 'Receita sintética', base: '7000,00', referenciaCalculo: '20000,00',
    });
    harness.detectChanges();
    const formulario = document.getElementById('est-base')?.closest('form');
    expect(formulario).toBeTruthy();
    formulario!.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    const envio = http.expectOne({ method: 'POST', url: base + '/estimativas' });
    expect(envio.request.body).toMatchObject({ mes, parametroId: 1, base: '7000.00', referenciaCalculo: '20000.00' });
    envio.flush({});
    responder();
    expect(harness.routeNativeElement?.textContent).toContain('Estimativas gerenciais');
    http.verify();
  });
});
