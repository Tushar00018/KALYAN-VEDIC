export type AuditType = 'LOGIN' | 'LOGOUT' | 'SERVICE_VIEW' | 'CART_VIEW'

export interface AuditPayload {
  userId: string
  type: AuditType
  mappedData: Record<string, string>
}
