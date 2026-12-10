import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'OpenBao Lab',
    loadComponent: () =>
      import('./features/inicio/inicio-page/inicio-page').then((m) => m.InicioPage),
  },
  {
    path: 'selo',
    title: 'Selo e deslacre · OpenBao Lab',
    loadComponent: () => import('./features/selo/selo-page/selo-page').then((m) => m.SeloPage),
  },
  {
    path: 'kv',
    title: 'Segredos versionados (KV v2) · OpenBao Lab',
    loadComponent: () => import('./features/kv/kv-page/kv-page').then((m) => m.KvPage),
  },
  {
    path: 'transit',
    title: 'Criptografia como serviço · OpenBao Lab',
    loadComponent: () =>
      import('./features/transit/transit-page/transit-page').then((m) => m.TransitPage),
  },
  {
    path: 'database',
    title: 'Credenciais dinâmicas · OpenBao Lab',
    loadComponent: () =>
      import('./features/database/database-page/database-page').then((m) => m.DatabasePage),
  },
  {
    path: 'pki',
    title: 'Certificados (PKI) · OpenBao Lab',
    loadComponent: () => import('./features/pki/pki-page/pki-page').then((m) => m.PkiPage),
  },
  {
    path: 'politicas',
    title: 'Políticas e tokens · OpenBao Lab',
    loadComponent: () =>
      import('./features/politicas/politicas-page/politicas-page').then((m) => m.PoliticasPage),
  },
  {
    path: 'approle',
    title: 'AppRole e wrapping · OpenBao Lab',
    loadComponent: () =>
      import('./features/approle/approle-page/approle-page').then((m) => m.AppRolePage),
  },
  {
    path: 'auditoria',
    title: 'Auditoria · OpenBao Lab',
    loadComponent: () =>
      import('./features/auditoria/auditoria-page/auditoria-page').then((m) => m.AuditoriaPage),
  },
  {
    path: 'console',
    title: 'Console da API · OpenBao Lab',
    loadComponent: () =>
      import('./features/console/console-page/console-page').then((m) => m.ConsolePage),
  },
  { path: '**', redirectTo: '' },
];
