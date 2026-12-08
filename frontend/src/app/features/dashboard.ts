import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonModule } from 'primeng/button';
import { SystemStatus, SystemStatusApi } from '../core/system-status';

@Component({
  selector: 'app-status-sistema',
  imports: [ButtonModule, DatePipe],
  template: `

    <section class="panel" aria-labelledby="system-title">
      <div class="panel-heading">
        <h2 id="system-title">Status do sistema</h2>
        <p-button label="Verificar conexão" icon="pi pi-refresh" severity="secondary"
          [outlined]="true" [disabled]="loading()" (onClick)="refresh()" />
      </div>
      <div aria-live="polite">
        <dl class="checks">
          <div><dt><i class="pi pi-server" aria-hidden="true"></i> Backend</dt>
            <dd [class.available]="result() !== null">{{ loading() ? 'Verificando…' : result() ? 'Conectado' : 'Sem comunicação' }}</dd></div>
          <div><dt><i class="pi pi-database" aria-hidden="true"></i> Banco de dados</dt>
            <dd [class.available]="result()?.databaseAvailable">{{ loading() ? 'Verificando…' : result() ? (result()?.databaseAvailable ? 'Disponível' : 'Indisponível') : 'Não verificado' }}</dd></div>
        </dl>
        @if (checkedAt(); as time) {
          <p class="muted">Última verificação às {{ time | date:'shortTime' }}</p>
        }
      </div>
    </section>
  `,
})
export class Dashboard {
  private readonly api = inject(SystemStatusApi);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly loading = signal(false);
  protected readonly result = signal<SystemStatus | null>(null);
  protected readonly checkedAt = signal<Date | null>(null);

  constructor() {
    this.refresh();
  }

  protected refresh(): void {
    this.loading.set(true);
    this.api.check().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (result) => this.finish(result),
      error: () => this.finish(null),
    });
  }

  private finish(result: SystemStatus | null): void {
    this.result.set(result);
    this.checkedAt.set(new Date());
    this.loading.set(false);
  }
}
