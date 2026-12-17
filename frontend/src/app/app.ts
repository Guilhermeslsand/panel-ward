import { 
  Component, 
  signal,
  ChangeDetectionStrategy,
} from '@angular/core';

import {
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
} from '@angular/router';


@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  readonly menuOpen = signal(false);

  readonly navigation = [
    {
      label: 'Visão geral',
      route: 'dashboard',
      icon:'pi-chart-pie',
    },
    {
      label: 'Metas anuais',
      route: '/targets',
      icon: 'pi-flag',
    },
    {
      label: 'Discursantes',
      route: '/speakers',
      icon: 'pi-megaphone',
    },
    {
      label: 'Sacramental',
      route: '/sacraments',
      icon: 'pi-calendar',
    },
    {
      label: 'Batismos',
      route: '/baptisms',
      icon: 'pi-users',
    },
    {
      label: 'Membros participantes',
      route: '/participating',
      icon: 'pi-user',
    },
    {
      label: 'Membros retornando',
      route: '/returning',
      icon: 'pi-refresh',
    },
    {
      label: 'Recomendações',
      route: '/recommendations',
      icon: 'pi-id-card',
    },
    {
      label: 'Ofertas de jejum',
      route: '/fastings',
      icon: 'pi-wallet',
    },
  ];

  toggleMenu(): void {
    this.menuOpen.update(open => !open);
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }
}
