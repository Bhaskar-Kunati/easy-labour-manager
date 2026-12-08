import { validateCsrf } from '@/lib/csrf';

describe('CSRF Validation', () => {
  it('should accept matching origin and host', () => {
    const headers = {
      get: (name: string) => {
        if (name === 'origin') return 'http://localhost:3000';
        if (name === 'host') return 'localhost:3000';
        return null;
      },
    };
    expect(validateCsrf(headers)).toBe(true);
  });

  it('should reject mismatched origin and host', () => {
    const headers = {
      get: (name: string) => {
        if (name === 'origin') return 'http://malicious.com';
        if (name === 'host') return 'localhost:3000';
        return null;
      },
    };
    expect(validateCsrf(headers)).toBe(false);
  });

  it('should reject missing origin or host', () => {
    const headers = {
      get: (name: string) => null,
    };
    expect(validateCsrf(headers)).toBe(false);
  });
});
