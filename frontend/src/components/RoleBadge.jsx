import "./role-badge.css";

export default function RoleBadge({ children, variant = "default" }) {

    return (
        <span className={`role-badge role-badge-${variant}`}>
            {children}
        </span>
    );

}
