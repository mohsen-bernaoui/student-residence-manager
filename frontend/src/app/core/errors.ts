import { HttpErrorResponse } from '@angular/common/http';

/** The API answers with problem details; show its sentence, or say what to do if it never answered. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Cannot reach the server. Check your connection and try again.';
    }
    const detail = (error.error as { detail?: string } | null)?.detail;
    if (detail) {
      return detail;
    }
  }
  return 'Something went wrong. Try again.';
}

export function fieldErrors(error: unknown): Record<string, string> {
  const body = error instanceof HttpErrorResponse ? error.error : null;
  return (body as { errors?: Record<string, string> } | null)?.errors ?? {};
}
