import { Outlet, useNavigate } from "react-router-dom";
import React, { useEffect, useRef, useState } from "react";
import { IoMenu } from "react-icons/io5";
import { sideBars } from "@utils/common";
import "./mainLayout.scss";
import { FormData } from "src/typing/common";
import CommonFormField from "@components/commonformfield";
import { CgProfile } from "react-icons/cg";
import { IoIosNotificationsOutline } from "react-icons/io";
import { useDebounce } from "src/hooks/useDebounce";
import { IoCartOutline } from "react-icons/io5";
import { useGetServices } from "src/queries/useGetServices";
import { useSelector } from "react-redux";
import { RootState } from "src/store/store";
import Badge from "@mui/material/Badge";

export type SearchBarKey = 'search';

const MainLayout: React.FC = () => {
    const navigate = useNavigate();
    const profileRef = useRef<HTMLSpanElement | null>(null);
    const [sidebarOpen, setSidebarOpen] = useState(false);
    const [showProfile, setShowProfile] = useState(false);
    const [searchKey, setSearchKey] = useState('');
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
    const debouncedKey = useDebounce(formData.search.value);
    const { data, isPending } = useGetServices(searchKey);
    const { userName, email, mobile, profile } = useSelector((state: RootState) => state.commonDataReducer.metaData);


    useEffect(() => {
        if (!isPending && data) {
            setFormData((prev) => ({
                ...prev,
                search: {
                    ...prev.search,
                    options: data as string[],
                }
            }))
        }
    }, [data, isPending])

    useEffect(() => {
        const handleClickOutside = (event: MouseEvent) => {
            if ( profileRef.current && !profileRef.current.contains(event.target as Node)) {
                setShowProfile(false);
            }
        };

        document.addEventListener("mousedown", handleClickOutside);
        return () => {
            document.removeEventListener("mousedown", handleClickOutside);
        };
    }, []);

    const handleSideBarClick = (path: string) => {
        navigate(path);
        setSidebarOpen(false);
    };

    const handleChange = (key: SearchBarKey, value: string, isSearch?: boolean) => {
        setFormData((prev) => ({
            ...prev,
            [key]: {
                ...prev[key],
                value
            }
        }))
        if (isSearch) {
            setSearchKey('');
        } else {
            setSearchKey(debouncedKey);
        }
    };

    const handleProfileClick = () => {
        setShowProfile((prev) => !prev);
    };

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
                        <span className="navbar-right" >
                            <Badge badgeContent={4} color="info">
                                <IoCartOutline size={34} />
                            </Badge>
                            <IoIosNotificationsOutline size={34} />
                            <span className="profile-wrapper" ref={profileRef} >
                                <CgProfile size={30} onClick={handleProfileClick} />
                                {showProfile && (
                                    <div className="profile-card">
                                        <div className="card" >
                                            <img
                                                src={profile}
                                                alt="Profile"
                                                width={80}
                                                height={80}
                                                loading="lazy"
                                            />
                                            <p>{userName}</p>
                                            <p>{email}</p>
                                            <p>{mobile}</p>
                                        </div>
                                        <h3 className="logout" onClick={() => navigate('/logout')} >Logout</h3>
                                    </div>
                                )}
                            </span>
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
