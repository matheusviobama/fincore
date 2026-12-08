import { Routes } from '@angular/router';

import { FuturePage } from './features/future-page';

export const navigation = [
  { path: 'dashboard', title: 'Dashboard', icon: 'pi-th-large' },
  { path: 'contas', title: 'Contas financeiras', icon: 'pi-wallet' },
  { path: 'categorias', title: 'Categorias', icon: 'pi-tags' },
  { path: 'receitas', title: 'Receitas', icon: 'pi-arrow-down-left' },
  { path: 'despesas', title: 'Despesas', icon: 'pi-arrow-up-right' },
  { path: 'transferencias', title: 'Transferências', icon: 'pi-arrow-right-arrow-left' },
  { path: 'contas-a-pagar', title: 'Contas a pagar', icon: 'pi-calendar' },
  { path: 'empresa', title: 'Empresa (PJ)', icon: 'pi-building' },
  { path: 'relatorios', title: 'Relatórios', icon: 'pi-chart-bar' },
  { path: 'configuracoes', title: 'Configurações', icon: 'pi-cog' },
];

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  ...navigation.map(({ path, title }) => {
    const route = { path, title: `${title} | FinCore` };
    if (path === 'receitas' || path === 'despesas') {
      return {
        ...route,
        loadComponent: () => import('./features/movimentacoes/movimentacoes').then(m => m.Movimentacoes),
        data: { tipo: path === 'receitas' ? 'RECEITA' : 'DESPESA' },
      };
    }
    if (path === 'dashboard' || path === 'relatorios') {
      return {
        ...route,
        loadComponent: () => import('./features/relatorios/relatorios').then(m => m.Relatorios),
        data: { dashboard: path === 'dashboard' },
      };
    }
    if (path === 'empresa') {
      return { ...route, loadComponent: () => import('./features/empresa/empresa').then(m => m.Empresa) };
    }
    if (path === 'contas-a-pagar') {
      return {
        ...route,
        loadComponent: () => import('./features/movimentacoes/contas-a-pagar').then(m => m.ContasAPagar),
      };
    }
    if (path === 'transferencias') {
      return {
        ...route,
        loadComponent: () => import('./features/movimentacoes/transferencias').then(m => m.Transferencias),
      };
    }
    if (path === 'contas' || path === 'categorias') {
      return {
        ...route,
        loadComponent: () => import('./features/cadastros/cadastros').then(m => m.Cadastros),
        data: { cadastro: path },
      };
    }
    return { ...route, component: FuturePage, data: { title } };
  }),
  { path: '**', redirectTo: 'dashboard' },
];
