const WS_BASE_PROTOCOL = 'xiaoyu-ws'
const WS_AUTH_PROTOCOL_PREFIX = 'auth.'

function encodeBase64Url(value: string): string {
  const bytes = new TextEncoder().encode(value)
  let binary = ''

  bytes.forEach(byte => {
    binary += String.fromCharCode(byte)
  })

  return btoa(binary)
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/g, '')
}

export function createAuthenticatedWebSocket(url: string, token: string): WebSocket {
  if (!token || !token.trim()) {
    throw new Error('WebSocket token is required')
  }

  return new WebSocket(url, [
    WS_BASE_PROTOCOL,
    `${WS_AUTH_PROTOCOL_PREFIX}${encodeBase64Url(token)}`
  ])
}
