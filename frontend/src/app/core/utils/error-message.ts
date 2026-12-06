import { HttpErrorResponse } from '@angular/common/http';

export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Server is not reachable. Is the backend running on port 8080?';
    }
    const body = err.error;
    if (body?.fieldErrors) {
      return Object.values(body.fieldErrors).join(', ');
    }
    return body?.message ?? 'Something went wrong';
  }
  return 'Something went wrong';
}
