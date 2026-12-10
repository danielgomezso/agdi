import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GymApi, Operation } from './core/gym-api';
import { Branch, LandingContent, MembershipPackage } from './core/models';

@Component({
  imports: [RouterLink],
  host: { class: 'brand-page vida-page landing-page' },
  templateUrl: './landing.html',
})
export class Landing {
  private readonly api = inject(GymApi);
  protected readonly content = signal<LandingContent | null>(null);
  protected readonly branches = signal<Branch[]>([]);
  protected readonly packages = signal<MembershipPackage[]>([]);
  protected readonly operation = new Operation();

  constructor() {
    void this.load();
  }

  protected load(): Promise<void> {
    return this.operation.run(async () => {
      const [content, branches, packages] = await Promise.all([
        this.api.landing(),
        this.api.branches(),
        this.api.packages(),
      ]);
      this.content.set(content);
      this.branches.set(branches);
      this.packages.set(packages);
    });
  }
}
