import CommonFormField from "@components/commonformfield";
import Dialog from "@components/dialog";
import React, { useState } from "react";
import { FormData } from "src/typing/common";
import './registration.scss';
import { constructInvalidMsg, errorMessages } from "@utils/common";
import { useRegister } from "src/queries/useRegistration";
import { toast } from "react-toastify";
import { useNavigate } from "react-router-dom";

export type RegistrationFormKey = 'email' | 'password' | 'firstName' | 'lastName' | 'mobile' | 'userType';

const data: Record<RegistrationFormKey, FormData> = {
    email: {
        key: "email",
        value: "",
        label: "Email",
        isRequired: true,
        error: "",
        type: "text"
    },
    mobile: {
        key: "mobile",
        value: "",
        label: "Mobile",
        isRequired: true,
        error: "",
        type: "number",
        maxLength: 10
    },
    password: {
        key: "password",
        value: "",
        label: "Password",
        isRequired: true,
        error: "",
        type: "text"
    },
    firstName: {
        key: "firstName",
        value: "",
        label: "First name",
        isRequired: true,
        error: "",
        type: "text"
    },
    lastName: {
        key: "lastName",
        value: "",
        label: "Last name",
        isRequired: true,
        error: "",
        type: "text"
    },
    userType: {
        key: "userType",
        value: "",
        label: "What type of user are you?",
        isRequired: true,
        error: "",
        type: "select",
        options: ['USER', 'PROVIDER']
    }
};
const Registration: React.FC = () => {
    const [formData, setFormData] = useState<Record<RegistrationFormKey, FormData>>(data);
    const { mutate, isPending } = useRegister();
    const navigate = useNavigate();

    const handleFormChange = (key: RegistrationFormKey, value: string) => {
        setFormData((prev) => ({
            ...prev,
            [key]: {
                ...prev[key],
                value: value,
                error: ''
            }
        }))
    }

    const handleSaveClick = () => {
        const emailRegex = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
        let shouldProceed = true;
        (Object.keys(formData) as RegistrationFormKey[]).forEach((key) => {
            const { isRequired, value } = formData[key];
            let errorMessage: string;
            if (isRequired) {
                if (!value) {
                    errorMessage = errorMessages.REQUIRED;
                    shouldProceed = false;
                } else if (key === 'email' && !emailRegex.test(value)) {
                    errorMessage = constructInvalidMsg('Email address');
                    shouldProceed = false;
                } else if (key === 'mobile' && value.length < 10) {
                    errorMessage = constructInvalidMsg('Mobile number');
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

        const registrationPayload = {
            email: formData.email.value,
            password: formData.password.value,
            firstName: formData.firstName.value,
            lastName: formData.lastName.value,
            mobile: formData.mobile.value,
            type: formData.userType.value,
        }

        mutate(registrationPayload, {
            onSuccess: () => {
                toast.success('Registered successfully, Navigating you to Login');
                navigate('/login');
                setFormData(data);
            },
            onError: (error: any) => {
                toast.error(error.response?.data.error.message);
            }
        });
    }

    return (
        <div>
            <Dialog open={true} header='Register' >
                <div className='register-form' >
                    <CommonFormField
                        formData={formData}
                        handleChange={handleFormChange}
                    />
                </div>

                <button className='register-btn' onClick={handleSaveClick} >{isPending ? 'Registering...' : 'Register'}</button>
            </Dialog>
        </div>
    )
}

export default Registration;