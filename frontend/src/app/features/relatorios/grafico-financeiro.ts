import { DOCUMENT } from '@angular/common';
import { Component, effect, ElementRef, inject, input, viewChild } from '@angular/core';
import Chart from 'chart.js/auto';
import { formatarBrl } from '../cadastros/cadastros-formatacao';

export interface SerieFinanceira {
  rotulo: string;
  valores: string[];
  cor: string;
}

@Component({
  selector: 'app-grafico-financeiro',
  template: '<div class="grafico"><canvas #canvas aria-hidden="true"></canvas></div>',
  styles: ['.grafico { position: relative; height: 18rem; margin-block: 1rem; }'],
})
export class GraficoFinanceiro {
  readonly rotulos = input.required<string[]>();
  readonly series = input.required<SerieFinanceira[]>();
  readonly tipo = input<'bar' | 'line'>('bar');

  private readonly documento = inject(DOCUMENT);
  private readonly canvas = viewChild<ElementRef<HTMLCanvasElement>>('canvas');

  constructor() {
    effect(limpar => {
      const elemento = this.canvas()?.nativeElement;
      const rotulos = this.rotulos();
      const series = this.series();
      const tipo = this.tipo();
      if (!elemento || !rotulos.length || !this.documento.defaultView) return;
      const janela = this.documento.defaultView;
      const contexto = elemento.getContext('2d');
      if (!contexto) return;

      const grafico = new Chart(contexto, {
        type: tipo,
        data: {
          labels: rotulos,
          datasets: series.map(serie => ({
            label: serie.rotulo, borderColor: serie.cor, backgroundColor: serie.cor,
            data: serie.valores.map(valor => Number(valor)),
          })),
        },
        options: {
          responsive: true, maintainAspectRatio: false, animation: false,
          plugins: { tooltip: { callbacks: {
            label: item => `${series[item.datasetIndex].rotulo}: ${formatarBrl(series[item.datasetIndex].valores[item.dataIndex])}`,
          } } },
          scales: { x: {}, y: { beginAtZero: true } },
        },
      });

      const aplicarTema = () => {
        const css = janela.getComputedStyle(this.documento.documentElement);
        const texto = css.getPropertyValue('--muted').trim();
        const grade = css.getPropertyValue('--border').trim();
        grafico.options.color = texto;
        grafico.options.scales = {
          x: { ticks: { color: texto }, grid: { color: grade } },
          y: { beginAtZero: true, ticks: { color: texto }, grid: { color: grade } },
        };
        grafico.update('none');
      };

      aplicarTema();
      const observador = new MutationObserver(aplicarTema);
      observador.observe(this.documento.documentElement, { attributes: true, attributeFilter: ['class'] });
      limpar(() => {
        observador.disconnect();
        grafico.destroy();
      });
    });
  }
}
