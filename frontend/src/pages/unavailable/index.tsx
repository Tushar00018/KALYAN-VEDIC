import { useNavigate } from 'react-router-dom'
import { ErrorState } from '@components/feedback/FeedbackStates'

const Unavailable: React.FC = () => {
  const navigate = useNavigate()
  return (
    <div className="kv-container" style={{ padding: '64px 20px' }}>
      <ErrorState
        title="Service Temporarily Unavailable"
        message="One of our backend services is currently busy. Please try again in a moment."
        onRetry={() => navigate('/')}
      />
    </div>
  )
}

export default Unavailable
