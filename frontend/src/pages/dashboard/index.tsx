import { useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";
import { useLogout } from "src/queries/useLogout";
import { updateCommonDataAction } from "src/store/actions/commonData";

const Dashboard: React.FC = () => {

    const navigate = useNavigate();
    const dispatch = useDispatch();

    const { mutateAsync } = useLogout();

    const handleClick = async () => {
        try {
            await mutateAsync();
        } finally {
            dispatch(updateCommonDataAction('isLogged', false));
            navigate('/login');
        }
    };

    return (
        <div>
            <h1>This is an Dashboard</h1>
            <button onClick={handleClick} >Logout</button>
        </div>
    )
}

export default Dashboard;