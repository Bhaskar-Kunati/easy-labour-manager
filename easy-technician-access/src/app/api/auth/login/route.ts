import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';
import axios from 'axios';
import { validateCsrf, isMockAuthAllowed } from '@/lib/csrf';

const API_GATEWAY_URL = process.env.NEXT_PUBLIC_API_GATEWAY_URL || 'http://localhost:8080';

export async function POST(request: NextRequest) {
  // CSRF Check
  if (!validateCsrf(request.headers)) {
    return NextResponse.json({ message: 'Forbidden: Invalid CSRF origin' }, { status: 403 });
  }

  try {
    const body = await request.json();
    
    let responseData: any;
    try {
      const backendRes = await axios.post(`${API_GATEWAY_URL}/api/v1/auth/login`, body);
      responseData = backendRes.data;
    } catch (err: any) {
      const isMockEnabled = isMockAuthAllowed(process.env.NODE_ENV, process.env.NEXT_PUBLIC_ENABLE_MOCKS);
      if (!isMockEnabled) {
        return NextResponse.json(
          { message: err.response?.data?.message || 'Authentication service unavailable' },
          { status: err.response?.status || 503 }
        );
      }

      // Fallback mock sign-in strictly for non-production development/testing when explicitly enabled
      if (body.email && body.email.includes('customer')) {
        responseData = { token: 'mock-jwt-customer-token', role: 'CUSTOMER', email: body.email, id: '1' };
      } else if (body.email && body.email.includes('admin')) {
        responseData = { token: 'mock-jwt-admin-token', role: 'ADMIN', email: body.email, id: '99' };
      } else if (body.email && body.email.includes('technician')) {
        responseData = { token: 'mock-jwt-technician-token', role: 'TECHNICIAN', email: body.email, id: '2' };
      } else {
        return NextResponse.json(
          { message: err.response?.data?.message || 'Invalid email or password' },
          { status: err.response?.status || 401 }
        );
      }
    }

    const { token, role, email, id } = responseData;

    const res = NextResponse.json({ success: true, role, email, id });
    
    // Set HttpOnly secure cookie
    res.cookies.set({
      name: 'eta_session',
      value: JSON.stringify({ token, role, email, id, issuedAt: Date.now() }),
      httpOnly: true,
      secure: process.env.NODE_ENV === 'production',
      sameSite: 'lax',
      path: '/',
      maxAge: 60 * 60 * 24 * 7, // 7 days
    });

    return res;
  } catch (error: any) {
    return NextResponse.json({ message: 'Internal Server Error' }, { status: 500 });
  }
}
