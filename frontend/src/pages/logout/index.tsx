import { useEffect } from "react";
import { useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";
import { updateToInitialState } from "src/store/reducer/common";

const Logout: React.FC = () => {

    const navigate = useNavigate();
    const dispatch = useDispatch();

    useEffect(() => {
        localStorage.clear();
        dispatch(updateToInitialState());
        navigate('/login')
    }, [])

    return (
        <h1>Logging you out...</h1>
    )
}

export default Logout;