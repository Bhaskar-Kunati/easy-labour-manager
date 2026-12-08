import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';
import { validateCsrf } from '@/lib/csrf';

export async function POST(request: NextRequest) {
  if (!validateCsrf(request.headers)) {
    return NextResponse.json({ message: 'Forbidden: Invalid CSRF origin' }, { status: 403 });
  }

  const res = NextResponse.json({ success: true });
  res.cookies.set({
    name: 'eta_session',
    value: '',
    httpOnly: true,
    expires: new Date(0),
    path: '/',
  });
  return res;
}
