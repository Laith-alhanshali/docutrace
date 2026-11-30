import { HttpErrorResponse } from '@angular/common/http';
import { ApiProblem } from './models';

/** Turns a failed request into a sentence a user can act on. */
export function describeError(err: HttpErrorResponse): string {
  const problem = err.error as ApiProblem | null;
  const fromBackend = typeof problem === 'object' && problem !== null && 'title' in problem;

  if (err.status === 0 || (err.status >= 500 && !fromBackend)) {
    return 'Cannot reach the backend. Is it running?';   // no answer, or the dev proxy answered for it
  }
  if (problem?.errors) {
    return Object.values(problem.errors).join(' · ');   // validation: one message per field
  }
  return problem?.detail ?? `Request failed (${err.status})`;
}