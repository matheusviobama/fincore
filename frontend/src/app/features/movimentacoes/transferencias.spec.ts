import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Transferencias } from './transferencias';

const url = '/api/v1/transferencias';

describe('Transferências', () => {
  it('filtra o histórico e mantém a chave ao repetir um envio com falha', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl('/transferencias', Transferencias);
    http.expectOne('/api/v1/contas').flush([
      { id: 1, nome: 'Conta PF', contexto: 'PF', ativo: true },
      { id: 2, nome: 'Conta PJ', contexto: 'PJ', ativo: true },
      { id: 3, nome: 'Conta inativa', contexto: 'PJ', ativo: false },
    ]);
    http.expectOne(url).flush([]);
    expect(componente.ativas().map(conta => conta.id)).toEqual([1, 2]);

    componente.filtros.patchValue({ origemId: 1, destinoId: 2, inicio: '2026-12-01', fim: '2026-12-31' });
    componente.buscar();
    http.expectOne(`${url}?origemId=1&destinoId=2&inicio=2026-12-01&fim=2026-12-31`).flush([]);

    componente.abrir();
    componente.formulario.patchValue({ origemId: 1, destinoId: 2, valor: '12345678901234567,89' });
    componente.salvar();
    const primeira = http.expectOne({ url, method: 'POST' });
    expect(primeira.request.body.valor).toBe('12345678901234567.89');
    const chave = primeira.request.headers.get('Idempotency-Key');
    expect(chave).toMatch(/^[0-9a-f-]{36}$/);
    primeira.flush(null, { status: 503, statusText: 'Unavailable' });
    expect(componente.modal()).toBe(true);

    componente.salvar();
    const tentativa = http.expectOne({ url, method: 'POST' });
    expect(tentativa.request.headers.get('Idempotency-Key')).toBe(chave);
    tentativa.flush({});
    http.expectOne(`${url}?origemId=1&destinoId=2&inicio=2026-12-01&fim=2026-12-31`).flush([]);
    expect(componente.feedback()).toBe('Transferência registrada.');
    http.verify();
  });
});
