import React, { useState } from "react";
import { Outlet } from "react-router-dom";
import { IoMenu } from "react-icons/io5";
import "./mainLayout.scss";

const MainLayout: React.FC = () => {
    const [sidebarOpen, setSidebarOpen] = useState(false);

    return (
        <div className={`main-layout ${sidebarOpen ? "sidebar-open" : "sidebar-close"}`}>
            <aside
                className="sidebar"
            >
                {sidebarOpen && (
                    <span className="sidebar-icons">
                        {[1, 2, 3, 4, 5, 6, "7 data da da ds asd aqwe aklom lml"].map((icon, index) => (
                            <h4
                                key={index}
                                className="sidebar-icon"
                            >
                                ICON ICON ICON  {icon}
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
