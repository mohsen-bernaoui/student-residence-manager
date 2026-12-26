import { signal } from '@angular/core';
import { firstValueFrom, Observable } from 'rxjs';
import { errorMessage } from './errors';

/** One change at a time: tracks that it is running and what went wrong. */
export function submitter() {
  const busy = signal(false);
  const problem = signal('');

  async function run<T>(request: Observable<T>): Promise<T | undefined> {
    busy.set(true);
    problem.set('');
    try {
      return await firstValueFrom(request, { defaultValue: null as T });
    } catch (error) {
      problem.set(errorMessage(error));
      return undefined;
    } finally {
      busy.set(false);
    }
  }

  return { busy, problem, run };
}
