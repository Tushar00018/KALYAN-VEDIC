import { Outlet, useNavigate } from "react-router-dom";
import React, { useState } from "react";
import { IoMenu } from "react-icons/io5";
import { sideBars } from "@utils/common";
import "./mainLayout.scss";

const MainLayout: React.FC = () => {
    const navigate = useNavigate();
    const [sidebarOpen, setSidebarOpen] = useState(false);

    const handleSideBarClick = (path: string) => {
        navigate(path);
        setSidebarOpen(false);
    }

    return (
        <div className={`main-layout ${sidebarOpen ? "sidebar-open" : "sidebar-close"}`}>
            <aside
                className="sidebar"
            >
                {sidebarOpen && (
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
                    <h1>Navbar</h1>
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
