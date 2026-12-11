import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { branchClock, isoWeekday } from '../../shared/utils/dates';
import { Branch } from '../models/models';

@Injectable()
export class BranchStatus {
  private readonly clock = signal(Date.now());

  constructor() {
    const timer = setInterval(() => this.clock.set(Date.now()), 15_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  isOpen(branch: Branch): boolean {
    const now = branchClock(branch.timeZone, this.clock());
    return (
      !branch.exceptionallyClosed &&
      branch.schedules.some(
        (schedule) =>
          schedule.isoDayOfWeek === isoWeekday(now.date) &&
          schedule.opensAt <= now.time &&
          now.time < schedule.closesAt,
      )
    );
  }
}
