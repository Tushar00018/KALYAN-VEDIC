import { useEffect, useState } from "react";
import './login.scss';
import { FormData } from "src/typing/common";
import { useLogin } from "src/queries/useLogin";
import Dialog from "@components/dialog";
import { Link, useNavigate } from "react-router-dom";
import CommonFormField from "@components/commonformfield";
import { FaGreaterThan } from "react-icons/fa6";
import { toast } from "react-toastify";
import { useDispatch, useSelector } from "react-redux";
import { adminRoutes, blockedRoutes, deletedRoutes, providerRoutes, userRoutes } from "src/routes";
import { updateCommonDataAction } from "src/store/actions/commonData";
import { RootState } from "src/store/store";
import { updateToInitialState } from "src/store/reducer/common";

export type LoginKey = 'email' | 'password';

const data: Record<LoginKey, FormData> = {
    email: {
        key: "email",
        value: "ganesh@kalyanvedic.com",
        label: "Email",
        isRequired: true,
        error: "",
        type: "text"
    },
    password: {
        key: "password",
        value: "Ganesh@1234",
        label: "Password",
        isRequired: true,
        error: "",
        type: "text"
    }
};
const Login = () => {
    const navigate = useNavigate();
    const { mutate, isPending } = useLogin();
    const dispatch = useDispatch();
    const [formData, setFormData] = useState<Record<LoginKey, FormData>>(data);
    const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged);
    const userStatus = useSelector((state: RootState) => state.commonDataReducer.metaData.userStatus);

    useEffect(() => {
        const navigations = {
            ACTIVE: '/dashboard',
            BLOCKED: '/logout',
            DELETED: '/logout'
        }
        if (!isLoggedIn) {
            dispatch(updateToInitialState());
        }
        if (isLoggedIn && userStatus !== null) {
            navigate(navigations[userStatus]);
        }
    }, [isLoggedIn])

    const handleChange = (key: LoginKey, value: string) => {
        setFormData((prev) => ({
            ...prev,
            [key]: {
                ...prev[key],
                value,
                error: ''
            }
        }));
    };

    const handleSubmit = () => {
        const emailRegex = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
        let shouldProceed = true;
        (Object.keys(formData) as LoginKey[]).forEach((key) => {
            const { isRequired, value } = formData[key];
            let errorMessage: string;
            if (isRequired) {
                if (!value) {
                    errorMessage = 'This field is required';
                    shouldProceed = false;
                } else if (key === 'email' && !emailRegex.test(value)) {
                    errorMessage = 'Invalid email address';
                    shouldProceed = false;
                }
            }
            setFormData((prev) => ({
                ...prev,
                [key]: {
                    ...prev[key],
                    error: errorMessage
                }
            }))
        });
        if (!shouldProceed) return;

        const loginPayload = {
            email: formData.email.value,
            password: formData.password.value
        };

        mutate(loginPayload, {
            onSuccess: (response) => {
                toast.success('LoggedIn successfully, Navigating...');
                const { status, type, firstName, lastName, id, email, mobile, profile } = response.data;
                const routeMapping = {
                    USER: userRoutes,
                    ADMIN: adminRoutes,
                    PROVIDER: providerRoutes
                }
                const statusMappedRoutes = {
                    BLOCKED: blockedRoutes,
                    DELETED: deletedRoutes,
                    ACTIVE: routeMapping[type]
                }
                const metaData = {
                    id,
                    email,
                    mobile,
                    userStatus: status,
                    userType: type,
                    userName: `${firstName} ${lastName}`,
                    profile: profile ? profile : 'https://res.cloudinary.com/dt6osnwe3/image/upload/v1767380077/117964202-abstract-sign-avatar-men-icon-male-profile-white-symbol-on-gray-circle-background-vector_ggjlyn.avif',
                }
                console.log(metaData)
                dispatch(updateCommonDataAction('routes', statusMappedRoutes[status]));
                dispatch(updateCommonDataAction('isLogged', true));
                dispatch(updateCommonDataAction('metaData', metaData));
                const navigationRout = {
                    BLOCKED: '/blocked',
                    DELETED: '/deleted',
                    ACTIVE: '/dashboard'
                }
                navigate(navigationRout[status]);
                setFormData(data);
            },
            onError: (error: any) => {
                toast.error(error.response?.data.error.message);
            }
        });
    };

    return (
        <Dialog header='Login' open={true} >
            <div className="login-container">
                <CommonFormField
                    formData={formData}
                    handleChange={handleChange}
                />
                <div className="forget-password" >
                    <Link to={'/reset-password'} >Forget Password ?</Link>
                </div>
                <button className="login-btn" onClick={handleSubmit}>{isPending ? 'Logging...' : 'Login'}</button>
                <hr />
                <div className="registration-block" >
                    <Link to={'/registration'} >Don't have an Account</Link>
                    <FaGreaterThan color='#8800ff' />
                </div>
            </div>
        </Dialog >
    );
};

export default Login;