import React, { useState } from 'react'
import { useSelector } from 'react-redux'
import { toast } from 'react-toastify'
import { FiPlus, FiTrash2, FiUpload } from 'react-icons/fi'
import {
  CardsSkeleton,
  ConfirmDialog,
  EmptyState,
} from '@components/feedback/FeedbackStates'
import {
  useCreateService,
  useDeleteService,
  useDiscoverServices,
} from 'src/queries/useGetServices'
import { venueService } from 'src/services/venueService'
import type { RootState } from 'src/store/store'
import type { ServiceType } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import './provider.scss'

const ProviderDashboard: React.FC = () => {
  const ownerId = useSelector((state: RootState) => state.commonDataReducer.metaData.id)
  const { data: myListings, isLoading } = useDiscoverServices(
    { ownerId: ownerId || undefined, page: 0, size: 20 },
    Boolean(ownerId)
  )
  const { mutateAsync: createService, isPending: isCreating } = useCreateService()
  const { mutateAsync: deleteService, isPending: isDeleting } = useDeleteService()

  const [serviceName, setServiceName] = useState('')
  const [serviceType, setServiceType] = useState<ServiceType>('LARGE_HALL')
  const [minCapacity, setMinCapacity] = useState(50)
  const [maxCapacity, setMaxCapacity] = useState(500)
  const [price, setPrice] = useState(5000)
  const [city, setCity] = useState('')
  const [address, setAddress] = useState('')
  const [facilitiesText, setFacilitiesText] = useState('AC, Parking, Stage, Dining Hall')
  const [description, setDescription] = useState('')
  const [resourceId, setResourceId] = useState('')
  const [uploadingImages, setUploadingImages] = useState(false)
  const [deleteTargetId, setDeleteTargetId] = useState<string | null>(null)

  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files ? Array.from(e.target.files) : []
    if (files.length === 0) return

    setUploadingImages(true)
    try {
      const resource = await venueService.uploadImages(files)
      setResourceId(resource.id)
      toast.success(`Uploaded ${resource.images.length} image(s) successfully`)
    } catch (err) {
      toast.error(getErrorMessage(err, 'Image upload failed'))
    } finally {
      setUploadingImages(false)
    }
  }

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!resourceId) {
      toast.error('Please upload at least one venue/service image first.')
      return
    }
    if (maxCapacity <= minCapacity) {
      toast.error('Maximum capacity must be greater than minimum capacity.')
      return
    }

    try {
      await createService({
        serviceName: serviceName.trim(),
        serviceType,
        status: 'ACTIVE',
        minCapacity,
        maxCapacity,
        price,
        priceUnit: 'PER_HOUR',
        city: city.trim(),
        address: address.trim(),
        latitude: 12.9716,
        longitude: 77.5946,
        description: description.trim(),
        resource: resourceId,
        facilities: facilitiesText
          .split(',')
          .map((f) => f.trim())
          .filter(Boolean),
      })
      toast.success('Listing published to Kalyan Vedic!')
      setServiceName('')
      setDescription('')
      setResourceId('')
    } catch (err) {
      toast.error(getErrorMessage(err, 'Failed to publish listing'))
    }
  }

  const handleConfirmDelete = async () => {
    if (!deleteTargetId) return
    try {
      await deleteService(deleteTargetId)
      toast.success('Listing removed')
      setDeleteTargetId(null)
    } catch (err) {
      toast.error(getErrorMessage(err))
    }
  }

  return (
    <div className="kv-container kv-provider-page">
      <div className="kv-provider-page__head">
        <span className="kv-badge kv-badge--gold">Partner Studio</span>
        <h1>Provider Venue & Service Management</h1>
        <p>Publish new convention halls or event services and manage your active listings.</p>
      </div>

      <div className="kv-provider-grid">
        <form onSubmit={handleCreate} className="kv-card kv-provider-form">
          <h2>
            <FiPlus size={18} /> Publish New Listing
          </h2>

          <div className="kv-provider-form__row">
            <label>
              <span>Listing Name *</span>
              <input
                type="text"
                required
                value={serviceName}
                onChange={(e) => setServiceName(e.target.value)}
                placeholder="Sri Krishna Convention Centre"
              />
            </label>
            <label>
              <span>Category / Type *</span>
              <select
                value={serviceType}
                onChange={(e) => setServiceType(e.target.value as ServiceType)}
              >
                <option value="MINI_HALL">Mini Hall</option>
                <option value="MEDIUM_HALL">Medium Hall</option>
                <option value="LARGE_HALL">Large Hall</option>
                <option value="CATERING">Catering</option>
                <option value="DECORATION">Decoration</option>
                <option value="MUSIC">Music & DJ</option>
                <option value="PHOTOSHOOT">Photography</option>
              </select>
            </label>
          </div>

          <div className="kv-provider-form__row">
            <label>
              <span>Min Capacity *</span>
              <input
                type="number"
                min={10}
                required
                value={minCapacity}
                onChange={(e) => setMinCapacity(Number(e.target.value))}
              />
            </label>
            <label>
              <span>Max Capacity *</span>
              <input
                type="number"
                min={11}
                required
                value={maxCapacity}
                onChange={(e) => setMaxCapacity(Number(e.target.value))}
              />
            </label>
            <label>
              <span>Price (₹ / hr or event) *</span>
              <input
                type="number"
                min={0}
                required
                value={price}
                onChange={(e) => setPrice(Number(e.target.value))}
              />
            </label>
          </div>

          <div className="kv-provider-form__row">
            <label>
              <span>City *</span>
              <input
                type="text"
                required
                value={city}
                onChange={(e) => setCity(e.target.value)}
                placeholder="Bengaluru"
              />
            </label>
            <label>
              <span>Full Address *</span>
              <input
                type="text"
                required
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                placeholder="42 Jayanagar 4th Block, Bengaluru"
              />
            </label>
          </div>

          <label className="kv-provider-form__full">
            <span>Facilities (comma-separated)</span>
            <input
              type="text"
              value={facilitiesText}
              onChange={(e) => setFacilitiesText(e.target.value)}
            />
          </label>

          <label className="kv-provider-form__full">
            <span>Description *</span>
            <textarea
              rows={3}
              required
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe acoustics, dining setup, parking, and ceremony suitability..."
            />
          </label>

          <div className="kv-upload-box">
            <label className="kv-btn kv-btn--outline">
              <FiUpload size={15} />
              {uploadingImages ? 'Uploading...' : 'Upload Venue Photos (JPEG/PNG/WEBP)'}
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp"
                multiple
                hidden
                onChange={handleImageUpload}
              />
            </label>
            {resourceId && <span className="kv-badge kv-badge--emerald">Images Ready ({resourceId})</span>}
          </div>

          <button type="submit" className="kv-btn kv-btn--primary" disabled={isCreating || uploadingImages}>
            {isCreating ? 'Publishing...' : 'Publish Listing'}
          </button>
        </form>

        <section className="kv-provider-listings">
          <h2>Your Active Listings ({myListings?.totalElements || 0})</h2>
          {isLoading ? (
            <CardsSkeleton count={2} />
          ) : myListings && myListings.content.length > 0 ? (
            <div className="kv-provider-list">
              {myListings.content.map((item) => (
                <div key={item.id} className="kv-card kv-provider-item">
                  <div>
                    <span className="kv-badge kv-badge--gold">{item.serviceType.replace(/_/g, ' ')}</span>
                    <h3>{item.serviceName}</h3>
                    <p>{item.city || item.address} • ₹{item.price.toLocaleString('en-IN')}</p>
                  </div>
                  <button
                    type="button"
                    className="kv-btn kv-btn--danger"
                    onClick={() => setDeleteTargetId(item.id)}
                  >
                    <FiTrash2 size={15} /> Delete
                  </button>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState
              title="No listings yet"
              description="Use the form to publish your first convention hall or event service."
            />
          )}
        </section>
      </div>

      <ConfirmDialog
        open={Boolean(deleteTargetId)}
        title="Delete Listing?"
        description="This removes the listing from active discovery."
        confirmLabel="Delete Listing"
        danger
        isLoading={isDeleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTargetId(null)}
      />
    </div>
  )
}

export default ProviderDashboard
