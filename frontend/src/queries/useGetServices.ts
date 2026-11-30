import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { venueService } from 'src/services/venueService'
import type {
  CreateServicePayload,
  PagedResponseDto,
  ReviewDto,
  ReviewPayload,
  ServiceDiscoveryParams,
  ServiceDto,
} from 'src/types/api'

export const useGetServices = (searchKey?: string) => {
  return useQuery<ServiceDto[]>({
    queryKey: ['services', searchKey || 'all'],
    queryFn: ({ signal }) => venueService.getAllServices(searchKey, signal),
    staleTime: 2 * 60 * 1000,
    enabled: searchKey !== '',
  })
}

export const useDiscoverServices = (params: ServiceDiscoveryParams, enabled = true) => {
  return useQuery<PagedResponseDto<ServiceDto>>({
    queryKey: ['services-discover', params],
    queryFn: ({ signal }) => venueService.discoverServices(params, signal),
    staleTime: 60 * 1000,
    placeholderData: (prev) => prev,
    enabled,
  })
}

export const useServiceById = (id: string | undefined) => {
  return useQuery<ServiceDto>({
    queryKey: ['service-detail', id],
    queryFn: ({ signal }) => venueService.getServiceById(id!, signal),
    enabled: Boolean(id),
    staleTime: 2 * 60 * 1000,
  })
}

export const useServiceReviews = (serviceId: string | undefined, page = 0) => {
  return useQuery<PagedResponseDto<ReviewDto>>({
    queryKey: ['service-reviews', serviceId, page],
    queryFn: ({ signal }) => venueService.getReviews(serviceId!, page, 10, signal),
    enabled: Boolean(serviceId),
  })
}

export const useAddReview = (serviceId: string) => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (payload: ReviewPayload) => venueService.addReview(serviceId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['service-reviews', serviceId] })
      queryClient.invalidateQueries({ queryKey: ['service-detail', serviceId] })
      queryClient.invalidateQueries({ queryKey: ['services-discover'] })
    },
  })
}

export const useCreateService = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (payload: CreateServicePayload) => venueService.createService(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['services-discover'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
    },
  })
}

export const useUpdateService = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: CreateServicePayload }) =>
      venueService.updateService(id, payload),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: ['service-detail', variables.id] })
      queryClient.invalidateQueries({ queryKey: ['services-discover'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
    },
  })
}

export const useDeleteService = () => {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => venueService.deleteService(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['services-discover'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
    },
  })
}
