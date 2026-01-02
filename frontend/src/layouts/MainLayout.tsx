import { Outlet, useNavigate } from "react-router-dom";
import React, { useEffect, useState } from "react";
import { IoMenu } from "react-icons/io5";
import { sideBars } from "@utils/common";
import "./mainLayout.scss";
import { FormData } from "src/typing/common";
import CommonFormField from "@components/commonformfield";
import { CgProfile } from "react-icons/cg";
import { IoIosNotificationsOutline } from "react-icons/io";
import { useDebounce } from "src/hooks/useDebounce";
import { useGetServices } from "src/queries/useGetServices";


export type SearchBarKey = 'search';

const MainLayout: React.FC = () => {
    const navigate = useNavigate();
    const [sidebarOpen, setSidebarOpen] = useState(false);
    const [formData, setFormData] = useState<Record<SearchBarKey, FormData>>({
        search: {
            key: "search",
            value: "",
            label: "Search for Services",
            isRequired: true,
            error: "",
            type: "search",
            options: [],
            showLabel: false
        }
    });
    const searchKey = useDebounce(formData.search.value);
    const { data, isPending } = useGetServices(searchKey);

    const handleSideBarClick = (path: string) => {
        navigate(path);
        setSidebarOpen(false);
    }

    useEffect(() => {
        if (!isPending && data) {
            setFormData((prev) => ({
                ...prev,
                search: {
                    ...prev.search,
                    options: data?.map((data) => data.serviceName),
                }
            }))
        }
    }, [data, isPending])

    const handleChange = (key: SearchBarKey, value: string) => {
        setFormData((prev) => ({
            ...prev,
            [key]: {
                ...prev[key],
                value
            }
        }))
    }

    return (
        <div className={`main-layout ${sidebarOpen ? "sidebar-open" : "sidebar-close"}`}>
            <aside
                className="sidebar"
            >
                {sidebarOpen && (
                    <>
                        <span className="logo" onClick={() => navigate('/dashboard')} >KALYAN-VEDIC</span>
                        <span className="sidebar-icons">
                            {sideBars.map(({ label, icon: Icon, path }, key) => (
                                <h4
                                    key={key}
                                    className="sidebar-content"
                                    onClick={() => handleSideBarClick(path)}
                                >
                                    <Icon size={24} />
                                    <span>{label}</span>
                                </h4>
                            ))}
                        </span>
                    </>
                )}

            </aside>

            {sidebarOpen && (
                <div
                    className="overlay"
                    onClick={() => setSidebarOpen(false)}
                />
            )}

            <div className="page">
                <header className="navbar">
                    <span className="toggle-btn" >
                        {!sidebarOpen && <IoMenu
                            size={24}
                            color="#317cc8"
                            onClick={() => setSidebarOpen(!sidebarOpen)}
                        />}
                    </span>
                    <span className="navbar-content" >
                        <CommonFormField
                            formData={formData}
                            handleChange={handleChange}
                        />
                        <span>
                            <span><IoIosNotificationsOutline size={24} /></span>
                            <span><CgProfile size={24} /></span>
                        </span>
                    </span>
                </header>

                <main className="content">
                    <Outlet />
                </main>

                <footer className="footer">
                    <h1>Footer</h1>
                </footer>
            </div>
        </div>
    );
};

export default MainLayout;
