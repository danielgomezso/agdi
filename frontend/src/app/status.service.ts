import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../environments/environment';

interface ServiceStatus {
  available: boolean;
}

const demoStorageKey = 'agdi.demo.status-checks';

@Injectable({ providedIn: 'root' })
export class StatusService {
  private readonly http = inject(HttpClient);
  readonly useMock = environment.useMock;

  getDemoChecks(): number {
    return this.useMock ? Number(sessionStorage.getItem(demoStorageKey) || 0) : 0;
  }

  async check(): Promise<ServiceStatus> {
    if (this.useMock) {
      sessionStorage.setItem(demoStorageKey, String(this.getDemoChecks() + 1));
      return { available: true };
    }

    return firstValueFrom(this.http.get<ServiceStatus>('/api/status', { timeout: 5000 }));
  }

  resetDemo(): void {
    if (this.useMock) {
      sessionStorage.removeItem(demoStorageKey);
    }
  }
}
