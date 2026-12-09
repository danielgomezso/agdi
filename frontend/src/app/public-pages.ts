import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  imports: [RouterLink],
  host: { class: 'brand-page vida-page' },
  template: `
    <section class="brand-content">
      <img class="brand-logo" src="brand/vida-fitness-logo.png" alt="Vida Fitness Gimnasio" />
      <h1>Tu espacio para entrenar</h1>
      <p>Conoce Vida Fitness, el gimnasio ficticio de la demostración de AGDI.</p>
      <a class="action" routerLink="/portal">Ir al portal del cliente</a>
    </section>
  `,
})
export class Landing {}

@Component({
  host: { class: 'brand-page vida-page' },
  template: `
    <section class="brand-content">
      <img class="brand-logo" src="brand/vida-fitness-logo.png" alt="Vida Fitness Gimnasio" />
      <h1>Portal del cliente</h1>
      <p>El portal de Vida Fitness estará disponible en una próxima etapa del proyecto.</p>
    </section>
  `,
})
export class Portal {}
