import { Routes } from '@angular/router';

const futureModules = [
    { path: 'targets', title: 'Metas anuais'},
    { path: 'speakers', title: 'Discursantes'},
    { path: 'sacraments', title: 'Frequência sacramental'},
    { path: 'baptisms', title: 'Batismos'},
    {
        path: 'participating',
        title:'Membros participantes',
    },
    {
        path: 'returning',
        title: 'Membros retornando',
    },
    {
        path: 'recommendations',
        title: 'Recomendações para o templo',
    },
    { path: 'fastings', title: 'Jejum'},
];

export const routes: Routes = [
    {
        path:'',
        redirectTo: 'dashboard',
        pathMatch: 'full',
    },

    {
        path: 'dashboard',
        title: 'Visão geral',
        
        loadComponent: () =>
            import('./features/dashboard/dashboard')
            .then(module => module.Dashboard),
    },

    ...futureModules.map(module => ({
        path: module.path,
        title: `${module.title}`,
        data: { title: module.title },

        loadComponent: () => 
            import('./shared/ui/coming-soon/coming-soon')
            .then(component => component.ComingSoon),
    })),

    {
        path: '*',
        redirectTo: 'dashboard',
    },
];
