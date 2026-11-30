import { useNavigate } from 'react-router-dom'
import { EmptyState } from '@components/feedback/FeedbackStates'

const NotFound: React.FC = () => {
  const navigate = useNavigate()
  return (
    <div className="kv-container" style={{ padding: '64px 20px' }}>
      <EmptyState
        title="404 — Page Not Found"
        description="The page you're looking for doesn't exist or may have moved."
        actionLabel="Return Home"
        onAction={() => navigate('/')}
      />
    </div>
  )
}

export default NotFound
