import { Link } from "react-router-dom";

const Deleted: React.FC = () => {
    return (
        <div>
            <h1>You have been Deleted</h1>
            <span>
                Please contact <a href="mailto:support@kalyanvedic.com">support@kalyanvedic.com</a>, for any further  queries
            </span>
            <br />
            <br />
            <button style={{ padding: '5px 10px' }} >
                <Link style={{ textDecoration: 'none', color: 'red' }} to='/login'>Redirect to Login</Link>
            </button>
        </div>
    )
}

export default Deleted;