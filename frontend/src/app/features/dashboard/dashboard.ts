import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  OnInit,
  signal,
} from '@angular/core';

import {
  takeUntilDestroyed,
} from '@angular/core/rxjs-interop';

import { finalize } from 'rxjs';

import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';

import {
  NgxEchartsDirective,
  provideEchartsCore,
} from 'ngx-echarts';

import * as echarts from 'echarts/core';

import { GaugeChart } from 'echarts/charts';
import { CanvasRenderer } from 'echarts/renderers';

import type { EChartsOption } from 'echarts';

import {
  StatusApi,
  StatusResponse,
} from '../../core/services/status-api';

import { ApiError } from '../../core/http/api-error';

echarts.use([
  GaugeChart,
  CanvasRenderer,
])

@Component({
  selector: 'app-dashboard',
  imports: [
    ButtonModule,
    CardModule,
    NgxEchartsDirective,
  ],
  providers: [
    provideEchartsCore({ echarts})
  ],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Dashboard implements OnInit{

  private readonly api = inject(StatusApi);
  private readonly destroyRef = inject(DestroyRef);
  readonly status = signal<StatusResponse | null>(null);
  readonly loading = signal(false);
  readonly error = signal<ApiError | null>(null);
  readonly connected = computed(
    () => this.status()?.status === 'UP',
  );
  readonly statusLabel = computed(() => {
    if (this.loading()) {
      return 'Verificando conexão...';
    }
    if (this.error()) {
      return 'API indisponível';
    }
    return this.connected()
      ?'API disponível'
      : 'API não confirmada';
  });
  readonly gaugeOptions: EChartsOption = {
    series: [
      {
        type: 'gauge',

        min: 0,
        max: 100,

        progress: {
          show: true,
          width: 18,
        },

        axisLine: {
          lineStyle: {
            width: 18,
            color: [[1, '#e2e8f0']],
          },
        },

        itemStyle: {
          color: '#168477',
        },

        pointer: {
          show: false,
        },

        axisTick: {
          show: false,
        },

        splitLine: {
          show: false,
        },

        axisLabel: {
          show: false,
        },

        detail: {
          valueAnimation: true,
          formatter: '{value}%',
          fontSize: 32,
          offsetCenter: [0, '0%'],
        },

        data: [
          {
            value: 75,
          },
        ],
      },
    ],
  };

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.status.set(null);

    this.api.getStatus()
      .pipe(
        takeUntilDestroyed(this.destroyRef),

        finalize(() => {
          this.loading.set(false);
        }),
      )
      .subscribe({
        next: response => {
          this.status.set(response);
        },

        error: (error: unknown) => {
          this.error.set(
            error instanceof ApiError
              ? error
              : new ApiError(0, {
                detail: 'Falha inesperada da comunicação',
              }),
          );
        },
      });
  }
}
