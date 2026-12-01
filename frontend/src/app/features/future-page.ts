import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

@Component({
  template: `
    <h1>{{ title }}</h1>
    <section class="panel">
      <h2>Funcionalidade futura</h2>
      <p class="muted">Esta área será disponibilizada em uma etapa posterior do FinCore.</p>
    </section>
  `,
})
export class FuturePage {
  protected readonly title = inject(ActivatedRoute).snapshot.data['title'];
}
