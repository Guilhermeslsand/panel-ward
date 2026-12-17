import { TestBed } from '@angular/core/testing';

import {
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';

import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { firstValueFrom } from 'rxjs';

import {
  afterEach,
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { StatusApi } from './status-api';

import {
  apiErrorInterceptor,
} from '../http/api-error.interceptor';

import { ApiError } from '../http/api-error';

describe('StatusApi', () => {
  let service: StatusApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(
          withInterceptors([apiErrorInterceptor]),
        ),

        provideHttpClientTesting(),
      ],
    });

    service = TestBed.inject(StatusApi);

    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('should retrieve application status', async () => {
    const result = firstValueFrom(
      service.getStatus(),
    );

    const request = http.expectOne('/api/status');

    expect(request.request.method).toBe('GET');

    request.flush({
      application: 'panel-ward-api',
      status: 'UP',
    });

    await expect(result).resolves.toEqual({
      application: 'panel-ward-api',
      status: 'UP',
    });
  });

  it('should preserve ProblemDetail information', async () => {
    const result = firstValueFrom(
      service.getStatus(),
    );

    const assertion = expect(result).rejects.toMatchObject({
      name: 'ApiError',
      status: 409,
      problem: {
        detail: 'Registro duplicado.',
        requestId: 'test-request-id',
      },
    });

    const request = http.expectOne('/api/status');

    request.flush(
      {
        status: 409,
        detail: 'Registro duplicado.',
      },
      {
        status: 409,
        statusText: 'Conflict',
        headers: {
          'X-Request-Id': 'test-request-id',
        },
      },
    );

    await assertion;
  });

  it('should handle a network failure', async () => {
    const result = firstValueFrom(service.getStatus());

    const assertions = Promise.all([
      expect(result).rejects.toBeInstanceOf(ApiError),

      expect(result).rejects.toHaveProperty('status', 0),

      expect(result).rejects.toHaveProperty(
        'message',
        'Não foi possível conectar ao servidor.',
      ),

      expect(result).rejects.toHaveProperty(
        'name',
        'ApiError',
      ),
    ]);

    const request = http.expectOne('/api/status');

    request.error(new ProgressEvent('error'));

    await assertions;
    });
});