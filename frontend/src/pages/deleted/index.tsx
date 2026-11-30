import { Link } from "react-router-dom";

const Deleted: React.FC = () => {
    return (
        <section className="kv-container kv-page" style={{ display: "grid", placeItems: "center", minHeight: "65vh" }}>
            <div className="kv-card kv-empty-state" style={{ maxWidth: 520, width: "100%" }}>
                <h1>Account Deactivated</h1>
                <p>
                    This account is no longer active. Please contact{" "}
                    <a href="mailto:support@kalyanvedic.com">support@kalyanvedic.com</a> for recovery or inquiries.
                </p>
                <div style={{ display: "flex", gap: "0.75rem", justifyContent: "center", marginTop: "1rem" }}>
                    <Link className="kv-btn kv-btn--primary" to="/login">
                        Back to Sign In
                    </Link>
                    <Link className="kv-btn kv-btn--ghost" to="/contact">
                        Contact Support
                    </Link>
                </div>
            </div>
        </section>
    );
};

export default Deleted;