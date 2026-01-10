import ServiceCard from "@components/card";
import { useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";
import { useGetServices } from "src/queries/useGetServices";
import { useLogout } from "src/queries/useLogout";
import { updateCommonDataAction } from "src/store/actions/commonData";
import './dashboard.scss';
import { Service } from "src/typing/responses";

const Dashboard: React.FC = () => {

    const navigate = useNavigate();
    const dispatch = useDispatch();

    const { mutateAsync } = useLogout();
    const { data: allServices, isLoading } = useGetServices();

    const handleClick = async () => {
        try {
            await mutateAsync();
        } finally {
            dispatch(updateCommonDataAction('isLogged', false));
            navigate('/login');
        }
    };

    if (isLoading) {
        return <h1>Loading...</h1>
    }

    return (
        <div className="dashboard" >
            <div className="dashboard-cards" >
                {(allServices as Service[])?.map((service: Service) => (
                    <ServiceCard
                        key={service.id}
                        service={service}
                    />
                ))}
            </div>
        </div>
    )
}

export default Dashboard;