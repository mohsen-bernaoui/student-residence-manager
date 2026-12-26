import { provideHttpClient, withInterceptors, HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Auth, authInterceptor } from './auth';

describe('authInterceptor', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'sign-in', children: [] }]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(Auth).start({
      token: 'abc',
      user: { id: 1, email: 'a@b.c', name: 'A', role: 'STUDENT' },
    });
  });

  const header = (url: string) => {
    TestBed.inject(HttpClient).get(url).subscribe();
    return TestBed.inject(HttpTestingController).expectOne(url).request.headers.get('Authorization');
  };

  it('sends the token to our API', () => {
    expect(header('/api/me')).toBe('Bearer abc');
  });

  it('keeps the token away from other places and from sign-in itself', () => {
    expect(header('https://example.com/api/me')).toBeNull();
    expect(header('/api/auth/login')).toBeNull();
  });

  it('signs out when the server says the session ended', () => {
    TestBed.inject(HttpClient).get('/api/me').subscribe({ error: () => undefined });
    TestBed.inject(HttpTestingController)
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(Auth).user()).toBeNull();
  });
});
