import { useEffect, useState } from "react";
import { useNavigate, useLocation } from "react-router-dom";

import {
    House,
    User,
    Search,
    Folder,
    SquarePlus,
    Users,
    Trophy,
    GraduationCap,
    ChevronDown,
    Compass,
    FolderOpen,
    FileText,
    Send,
    BriefcaseBusiness
} from "lucide-react";

import "./sidebar.css";

const EXPANDED_GROUPS_KEY = "sidebar-expanded-groups";

const GROUPS = [
    {
        id: "profile",
        name: "Обо мне",
        icon: User,
        items: [
            { name: "Профиль", path: "/profile", icon: User },
            { name: "Резюме", path: "/resume", icon: FileText },
            { name: "Мои отклики", path: "/my-applications", icon: Send }
        ]
    },
    {
        id: "search",
        name: "Поиск",
        icon: Search,
        items: [
            { name: "Поиск проектов", path: "/projects", icon: Search },
            { name: "Вакансии", path: "/vacancies", icon: BriefcaseBusiness },
            { name: "Поиск людей", path: "/people", icon: Users }
        ]
    },
    {
        id: "projects",
        name: "Проекты",
        icon: FolderOpen,
        items: [
            { name: "Мои проекты", path: "/my-projects", icon: Folder },
            { name: "Где я участник", path: "/participating-projects", icon: Users },
            { name: "Создать проект", path: "/create-project", icon: SquarePlus }
        ]
    },
    {
        id: "opportunities",
        name: "Возможности",
        icon: Compass,
        items: [
            { name: "Хакатоны", path: "/hackathons", icon: Trophy },
            { name: "Наставники", path: "/mentors", icon: GraduationCap }
        ]
    }
];

const GROUP_IDS = new Set(GROUPS.map(group => group.id));

const resolveActiveItem = pathname => {
    if (pathname === "/dashboard") {
        return "/dashboard";
    }
    if (pathname === "/profile" || pathname === "/profile/edit" || pathname === "/home") {
        return "/profile";
    }
    if (pathname.startsWith("/profile/")) {
        return "/people";
    }
    if (pathname === "/resume") {
        return "/resume";
    }
    if (pathname === "/my-applications") {
        return "/my-applications";
    }
    if (pathname === "/projects") {
        return "/projects";
    }
    if (/^\/projects\/[^/]+\/(manage|workspace|applications|recommendations)(\/|$)/.test(pathname)) {
        return "/my-projects";
    }
    if (/^\/projects\/[^/]+/.test(pathname)) {
        return "/projects";
    }
    if (pathname === "/vacancies" || pathname.startsWith("/vacancies/")) {
        return "/vacancies";
    }
    if (pathname === "/people") {
        return "/people";
    }
    if (pathname === "/my-projects") {
        return "/my-projects";
    }
    if (pathname === "/participating-projects") {
        return "/participating-projects";
    }
    if (pathname === "/create-project") {
        return "/create-project";
    }
    if (pathname === "/hackathons" || pathname.startsWith("/hackathons/")) {
        return "/hackathons";
    }
    if (pathname === "/mentors" || pathname.startsWith("/mentors/")) {
        return "/mentors";
    }
    return null;
};

const readExpandedGroups = () => {
    try {
        const stored = JSON.parse(localStorage.getItem(EXPANDED_GROUPS_KEY) ?? "[]");
        if (!Array.isArray(stored)) {
            return new Set();
        }
        return new Set(stored.filter(id => GROUP_IDS.has(id)));
    } catch {
        return new Set();
    }
};

export default function Sidebar() {
    const navigate = useNavigate();
    const location = useLocation();
    const activeItemPath = resolveActiveItem(location.pathname);
    const activeGroupId = GROUPS.find(
        group => group.items.some(item => item.path === activeItemPath)
    )?.id ?? null;

    const [expandedGroups, setExpandedGroups] = useState(() => {
        const initial = readExpandedGroups();
        if (activeGroupId) {
            initial.add(activeGroupId);
        }
        return initial;
    });

    useEffect(() => {
        if (!activeGroupId) {
            return undefined;
        }
        const timer = window.setTimeout(() => {
            setExpandedGroups(current => {
                if (current.has(activeGroupId)) {
                    return current;
                }
                const next = new Set(current);
                next.add(activeGroupId);
                return next;
            });
        }, 0);
        return () => window.clearTimeout(timer);
    }, [location.pathname, activeGroupId]);

    useEffect(() => {
        try {
            localStorage.setItem(EXPANDED_GROUPS_KEY, JSON.stringify([...expandedGroups]));
        } catch {
            // Storage may be unavailable; expanded groups will reset on reload.
        }
    }, [expandedGroups]);

    const toggleGroup = groupId => {
        setExpandedGroups(current => {
            const next = new Set(current);
            if (next.has(groupId)) {
                next.delete(groupId);
            } else {
                next.add(groupId);
            }
            return next;
        });
    };

    const homeIsActive = activeItemPath === "/dashboard";

    return (
        <aside className="sidebar">
            <nav>
                <div className="sidebar-label">Навигация</div>
                <button
                    type="button"
                    className={`sidebar-home ${homeIsActive ? "active" : ""}`}
                    onClick={() => navigate("/dashboard")}
                    aria-current={homeIsActive ? "page" : undefined}
                >
                    <House size={17} />
                    <span>Главная</span>
                </button>
                {GROUPS.map(group => {
                    const GroupIcon = group.icon;
                    const isExpanded = expandedGroups.has(group.id);
                    const groupIsActive = group.id === activeGroupId;

                    return (
                        <section
                            className={`sidebar-group ${isExpanded ? "expanded" : ""} ${groupIsActive ? "has-active" : ""}`.trim()}
                            key={group.id}
                        >
                            <button
                                className={`sidebar-group-trigger ${isExpanded ? "expanded" : ""}`}
                                onClick={() => toggleGroup(group.id)}
                                aria-expanded={isExpanded}
                                aria-controls={`sidebar-items-${group.id}`}
                            >
                                <GroupIcon size={17} />
                                <span>{group.name}</span>
                                <ChevronDown className="sidebar-chevron" size={15} />
                            </button>
                            {isExpanded && (
                                <div className="sidebar-group-items" id={`sidebar-items-${group.id}`}>
                                    {group.items.map(item => {
                                        const ItemIcon = item.icon;
                                        const itemIsActive = activeItemPath === item.path;

                                        return (
                                            <button
                                                key={item.path}
                                                className={`sidebar-link ${itemIsActive ? "active" : ""}`}
                                                onClick={() => navigate(item.path)}
                                                aria-current={itemIsActive ? "page" : undefined}
                                            >
                                                <ItemIcon size={16} />
                                                <span>{item.name}</span>
                                            </button>
                                        );
                                    })}
                                </div>
                            )}
                        </section>
                    );
                })}
            </nav>
        </aside>
    );
}
