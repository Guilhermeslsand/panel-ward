import {
    ChangeDetectionStrategy,
    Component,
    inject
} from '@angular/core';

import { ActivatedRoute } from '@angular/router'

import { CardModule } from 'primeng/card';

@Component({
  selector: 'app-coming-soon',
  imports: [CardModule],
  templateUrl: './coming-soon.html',
  styleUrl: './coming-soon.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ComingSoon {
  private readonly route = inject(ActivatedRoute);

    readonly title =
        this.route.snapshot.data['title'] ?? 'Módulo';
}
