import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

export async function GET(request: NextRequest) {
  const sessionCookie = request.cookies.get('eta_session')?.value;
  if (!sessionCookie) {
    return NextResponse.json({ user: null }, { status: 401 });
  }

  try {
    const sessionData = JSON.parse(sessionCookie);
    return NextResponse.json({ user: sessionData });
  } catch {
    return NextResponse.json({ user: null }, { status: 401 });
  }
}
