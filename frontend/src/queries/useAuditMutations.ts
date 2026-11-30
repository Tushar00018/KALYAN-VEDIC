import { useMutation } from '@tanstack/react-query'
import { venueService } from 'src/services/venueService'
import type { AuditPayload } from 'src/typing/payload'

export const useAuditMutation = () => {
  return useMutation({
    mutationFn: (payload: AuditPayload) => venueService.recordAudit(payload),
  })
}
