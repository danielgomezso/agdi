import { Component, inject, signal } from '@angular/core';
import { StatusService } from './status.service';

@Component({
  host: { class: 'brand-page agdi-page' },
  template: `
    <section class="brand-content">
      <img
        class="brand-logo"
        src="brand/agdi-logo.png"
        alt="AGDI, Administrador y Gestor de Gimnasios"
      />
      <h1>Administración</h1>
      @if (statusService.useMock) {
        <p>Modo demostración. Comprobaciones en esta sesión: {{ demoChecks() }}.</p>
      }
      <div class="actions">
        <button class="action" type="button" [disabled]="checking()" (click)="checkStatus()">
          Comprobar servicio
        </button>
        @if (statusService.useMock) {
          <button
            class="action secondary"
            type="button"
            [disabled]="checking()"
            (click)="resetDemo()"
          >
            Reiniciar demo
          </button>
        }
      </div>
      <p role="status">{{ message() }}</p>
    </section>
  `,
})
export class Administration {
  protected readonly statusService = inject(StatusService);
  protected readonly checking = signal(false);
  protected readonly demoChecks = signal(this.statusService.getDemoChecks());
  protected readonly message = signal('');

  protected async checkStatus(): Promise<void> {
    this.checking.set(true);
    this.message.set('Comprobando el servicio…');
    try {
      const { available } = await this.statusService.check();
      this.demoChecks.set(this.statusService.getDemoChecks());
      if (available) {
        this.message.set(
          this.statusService.useMock ? 'Demo disponible.' : 'API y base de datos disponibles.',
        );
      } else {
        this.message.set('El servicio no está disponible.');
      }
    } catch {
      this.message.set('El servicio no está disponible.');
    } finally {
      this.checking.set(false);
    }
  }

  protected resetDemo(): void {
    this.statusService.resetDemo();
    this.demoChecks.set(0);
    this.message.set('Demostración reiniciada.');
  }
}
