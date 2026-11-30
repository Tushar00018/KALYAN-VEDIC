import { useNavigate } from 'react-router-dom'
import { ErrorState } from '@components/feedback/FeedbackStates'

const Unauthorized: React.FC = () => {
  const navigate = useNavigate()
  return (
    <div className="kv-container" style={{ padding: '64px 20px' }}>
      <ErrorState
        title="Access Restricted"
        message="You don't have permission to view this page with your current role."
        onRetry={() => navigate('/')}
      />
    </div>
  )
}

export default Unauthorized
