import { useEffect } from 'react'
import { useDispatch } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { useLogout } from 'src/queries/useLogout'
import { updateToInitialState } from 'src/store/reducer/common'
import { clearBookingDraft } from 'src/store/reducer/bookingDraft'

const Logout: React.FC = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const { mutateAsync } = useLogout()

  useEffect(() => {
    let active = true
    const performLogout = async () => {
      try {
        await mutateAsync()
      } catch {
        // Proceed with client cleanup even if token already expired
      } finally {
        if (active) {
          dispatch(updateToInitialState())
          dispatch(clearBookingDraft())
          navigate('/login', { replace: true })
        }
      }
    }
    performLogout()
    return () => {
      active = false
    }
  }, [dispatch, mutateAsync, navigate])

  return (
    <div className="kv-container" style={{ padding: '80px 20px', textAlign: 'center' }}>
      <h2>Signing you out safely...</h2>
    </div>
  )
}

export default Logout
