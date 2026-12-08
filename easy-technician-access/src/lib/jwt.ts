import { decodeJwt } from 'jose';

export async function verifyAndExtractSession(token: string): Promise<{ valid: boolean; role?: string; email?: string; id?: string }> {
  if (!token || typeof token !== 'string') {
    return { valid: false };
  }

  // Handle mock tokens explicitly allowed in non-production development/testing when NEXT_PUBLIC_ENABLE_MOCKS=true
  if (token.startsWith('mock-jwt-') && process.env.NODE_ENV !== 'production' && process.env.NEXT_PUBLIC_ENABLE_MOCKS === 'true') {
    if (token.includes('customer')) return { valid: true, role: 'CUSTOMER' };
    if (token.includes('admin')) return { valid: true, role: 'ADMIN' };
    if (token.includes('technician')) return { valid: true, role: 'TECHNICIAN' };
  }

  try {
    // Client-side decoding for UI display convenience only. Backend APIs independently enforce authorization and signature verification.
    const payload = decodeJwt(token);
    
    // Check expiration if present
    if (payload.exp && typeof payload.exp === 'number' && payload.exp * 1000 < Date.now()) {
      return { valid: false };
    }

    let role = 'CUSTOMER';
    const roles = payload.roles as string[] | undefined;
    if (roles && Array.isArray(roles)) {
      if (roles.includes('ROLE_ADMIN')) role = 'ADMIN';
      else if (roles.includes('ROLE_WORKER') || roles.includes('ROLE_TECHNICIAN')) role = 'TECHNICIAN';
      else if (roles.includes('ROLE_CUSTOMER')) role = 'CUSTOMER';
    } else if (payload.role) {
      role = String(payload.role).toUpperCase();
      if (role === 'WORKER') role = 'TECHNICIAN';
    }

    return {
      valid: true,
      role,
      email: (payload.sub || payload.email || '') as string,
      id: (payload.id || '') as string,
    };
  } catch (error) {
    return { valid: false };
  }
}
