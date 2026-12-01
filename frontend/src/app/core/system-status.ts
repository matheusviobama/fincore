import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, timeout } from 'rxjs';

export interface SystemStatus {
  application: string;
  status: 'UP' | 'DEGRADED';
  databaseAvailable: boolean;
}

@Injectable({ providedIn: 'root' })
export class SystemStatusApi {
  private readonly http = inject(HttpClient);

  check(): Observable<SystemStatus> {
    return this.http.get<SystemStatus>('/api/v1/system/status').pipe(timeout(5000));
  }
}
