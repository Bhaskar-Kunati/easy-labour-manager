import { verifyAndExtractSession } from '@/lib/jwt';

jest.mock('jose', () => ({
  jwtVerify: async (token: string, secret: Uint8Array) => {
    if (token === 'valid-admin-token') {
      return { payload: { roles: ['ROLE_ADMIN'], sub: 'admin@example.com' }, protectedHeader: {} };
    }
    if (token === 'valid-customer-token') {
      return { payload: { roles: ['ROLE_CUSTOMER'], sub: 'customer@example.com' }, protectedHeader: {} };
    }
    throw new Error('Invalid signature');
  },
}));

describe('Cryptographic JWT Verification & Security Tests', () => {
  test('Valid signed ADMIN JWT verifies successfully', async () => {
    const result = await verifyAndExtractSession('valid-admin-token');
    expect(result.valid).toBe(true);
    expect(result.role).toBe('ADMIN');
  });

  test('Valid signed CUSTOMER JWT verifies successfully', async () => {
    const result = await verifyAndExtractSession('valid-customer-token');
    expect(result.valid).toBe(true);
    expect(result.role).toBe('CUSTOMER');
  });

  test('Forged or invalid signature JWT is rejected', async () => {
    const result = await verifyAndExtractSession('forged-token');
    expect(result.valid).toBe(false);
  });
});
