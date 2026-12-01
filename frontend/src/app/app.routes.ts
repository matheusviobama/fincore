import { Routes } from '@angular/router';
import { Dashboard } from './features/dashboard';
import { FuturePage } from './features/future-page';

export const navigation = [
  { path: 'dashboard', title: 'Dashboard', icon: 'pi-th-large' },
  { path: 'receitas', title: 'Receitas', icon: 'pi-arrow-down-left' },
  { path: 'despesas', title: 'Despesas', icon: 'pi-arrow-up-right' },
  { path: 'contas-a-pagar', title: 'Contas a pagar', icon: 'pi-calendar' },
  { path: 'empresa', title: 'Empresa (PJ)', icon: 'pi-building' },
  { path: 'relatorios', title: 'Relatórios', icon: 'pi-chart-bar' },
  { path: 'configuracoes', title: 'Configurações', icon: 'pi-cog' },
];

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  ...navigation.map(({ path, title }) => ({
    path,
    title: `${title} | FinCore`,
    component: path === 'dashboard' ? Dashboard : FuturePage,
    data: { title },
  })),
  { path: '**', redirectTo: 'dashboard' },
];
