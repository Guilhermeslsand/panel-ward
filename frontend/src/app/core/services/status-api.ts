import { HttpClient } from "@angular/common/http";

import {
    Inject,
    inject,
    Injectable,
} from '@angular/core';

import { Observable } from 'rxjs';

export interface StatusResponse {
    application: string;
    status: string;
}

@Injectable({
    providedIn: 'root',
})
export class StatusApi {
    private readonly http = inject(HttpClient);

    getStatus(): Observable<StatusResponse> {
        return this.http.get<StatusResponse>('/api/status');
    }
}