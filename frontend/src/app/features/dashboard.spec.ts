import { LOCALE_ID } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  beforeEach(() => {
    registerLocaleData(localePt, 'pt-BR');
    TestBed.configureTestingModule({
      providers: [
        { provide: LOCALE_ID, useValue: 'pt-BR' },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
  });

  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('exibe o backend conectado e o banco disponível', () => {
    const fixture = TestBed.createComponent(Dashboard);
    const request = TestBed.inject(HttpTestingController).expectOne('/api/v1/system/status');
    expect(request.request.method).toBe('GET');
    request.flush({ application: 'FinCore', status: 'UP', databaseAvailable: true });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Conectado');
    expect(fixture.nativeElement.textContent).toContain('Disponível');
  });

  it('distingue banco indisponível de falha de comunicação', () => {
    const fixture = TestBed.createComponent(Dashboard);
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/v1/system/status')
      .flush({ application: 'FinCore', status: 'DEGRADED', databaseAvailable: false });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Indisponível');
    fixture.nativeElement.querySelector('button').click();
    http.expectOne('/api/v1/system/status').flush('', { status: 503, statusText: 'Unavailable' });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Sem comunicação');
    expect(fixture.nativeElement.textContent).toContain('Não verificado');
  });
});
