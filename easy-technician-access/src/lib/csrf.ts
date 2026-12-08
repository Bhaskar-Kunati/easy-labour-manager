export function validateCsrf(headers: { get: (name: string) => string | null }): boolean {
  const origin = headers.get('origin');
  const host = headers.get('host');
  if (!origin || !host) return false;
  try {
    const originUrl = new URL(origin);
    return originUrl.host === host;
  } catch {
    return false;
  }
}

export function isMockAuthAllowed(nodeEnv: string | undefined, mockFlag: string | undefined): boolean {
  return nodeEnv !== 'production' && mockFlag === 'true';
}
