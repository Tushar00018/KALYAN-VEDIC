interface Payload {
  phone: string
  password: string
}

type AuditType = 'LOGIN' | 'LOGOUT' | 'SERVICE_VIEW' | 'CART_VIEW'

interface Audit {
  userId: string
  type: AuditType
  mappedData: Record<string, string>
}
