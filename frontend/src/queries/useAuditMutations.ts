import { useMutation } from '@tanstack/react-query'
import { axiosInstance } from '@utils/ApiClient'
import { apiEndPoints } from '@utils/endpoints'

const addAudits = async (payload: Audit) => {
  const response = await axiosInstance.post(apiEndPoints.audit, payload)
  return response.data
}

export const useAuditMutation = () => {
  return useMutation({
    mutationFn: addAudits,
  })
}
