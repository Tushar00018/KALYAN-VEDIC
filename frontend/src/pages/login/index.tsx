import { useDispatch, useSelector } from "react-redux"
import { updateAdminData } from "src/store/actions/admin";
import { updateProviderData } from "src/store/actions/provider";
import { updateUserData } from "src/store/actions/user";
import { RootState } from "src/store/store";

interface Login {

}

export const Login: React.FC<Login> = () => {
    const adminName = useSelector((state: RootState) => state.adminReducer.userName);
    const userName = useSelector((state: RootState) => state.userReducer.userName);
    const providerName = useSelector((state: RootState) => state.providerReducer.userName);
    const dispatch = useDispatch();
    return (
        <div>
            <div>
                <h1 onClick={() => dispatch(updateAdminData('isAdmin', false))} >{adminName}</h1>
            </div>
            <div>
                <h1 onClick={() => dispatch(updateProviderData('isProvider', false))} >{providerName}</h1>
            </div>
            <div>
                <h1 onClick={() => dispatch(updateUserData('isUser', false))} >{userName}</h1>
            </div>
        </div>
    )
}