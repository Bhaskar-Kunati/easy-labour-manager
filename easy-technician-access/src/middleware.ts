import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';
import { verifyAndExtractSession } from '@/lib/jwt';

export async function middleware(request: NextRequest) {
  const sessionCookie = request.cookies.get('eta_session')?.value;
  const path = request.nextUrl.pathname;

  const isCustomerRoute = path.startsWith('/customer');
  const isTechnicianRoute = path.startsWith('/technician');
  const isAdminRoute = path.startsWith('/admin');

  if (isCustomerRoute || isTechnicianRoute || isAdminRoute) {
    if (!sessionCookie) {
      return NextResponse.redirect(new URL('/login', request.url));
    }

    try {
      const session = JSON.parse(sessionCookie);
      const token = session.token;

      // Cryptographically verify JWT signature, expiration, and claims
      const verification = await verifyAndExtractSession(token);

      if (!verification.valid || !verification.role) {
        return NextResponse.redirect(new URL('/login', request.url));
      }

      const role = verification.role;

      if (isAdminRoute && role !== 'ADMIN') {
        return NextResponse.redirect(new URL('/login', request.url));
      }
      if (isCustomerRoute && role !== 'CUSTOMER' && role !== 'ADMIN') {
        return NextResponse.redirect(new URL('/login', request.url));
      }
      if (isTechnicianRoute && role !== 'TECHNICIAN' && role !== 'ADMIN') {
        return NextResponse.redirect(new URL('/login', request.url));
      }
    } catch {
      return NextResponse.redirect(new URL('/login', request.url));
    }
  }

  return NextResponse.next();
}

export const config = {
  matcher: ['/customer/:path*', '/technician/:path*', '/admin/:path*'],
};
