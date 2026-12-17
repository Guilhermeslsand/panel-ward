export interface ProblemDetail {
    type?: string;
    title?: string;
    status?: number;
    detail?: string;
    instance?: string;
    requestId?: string;
    errors?: Record<string, string[]>;
}

export class ApiError extends Error {
    readonly status: number;
    readonly problem: ProblemDetail;

    constructor(status: number, problem: ProblemDetail) {
        super(problem.detail ?? 'Ocorreu um erro na aplicação.');

        this.name = 'ApiError';
        this.status = status;
        this.problem = problem;
    }
}