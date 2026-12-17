import {
    HttpErrorResponse,
    HttpInterceptorFn,
} from '@angular/common/http';

import { catchError, throwError } from 'rxjs';

import { ApiError, ProblemDetail } from './api-error';

export const apiErrorInterceptor: HttpInterceptorFn = (
    request,
    next,
) => {
    return next(request).pipe(
        catchError((error: unknown) => {
            if (!(error instanceof HttpErrorResponse)) {
                return throwError(() => error);
            }

            const body: unknown = error.error;

            const problem: ProblemDetail = 
                body !== null && typeof body === 'object'
                    ? (body as ProblemDetail)
                    : {};

            const detail = 
                error.status === 0
                ? "Não foi possível conectar ao servidor"
                : error.status >= 500
                 ? "Ocorreu uma falha interna no servidor"
                 : typeof problem.detail === "string"
                    ? problem.detail
                    : "Não foi possível concluir a operação.";
            
            return throwError(
                () =>
                    new ApiError(error.status, {
                        ...problem,
                        detail,
                        status: error.status,
                        requestId:
                            error.headers.get("X-Request-Id") ??
                            problem.requestId,
                    })
            )
        }
    ));
}