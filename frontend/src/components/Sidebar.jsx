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
        id: "overview",
        name: "Обзор",
        icon: House,
        items: [
            { name: "Главная", path: "/dashboard", icon: House },
            { name: "Профиль", path: "/profile", icon: User },
            { name: "Резюме", path: "/resume", icon: FileText },
            { name: "Поиск людей", path: "/people", icon: Users }
        ]
    },
    {
        id: "projects",
        name: "Проекты",
        icon: FolderOpen,
        items: [
            { name: "Поиск проектов", path: "/projects", icon: Search },
            { name: "Вакансии", path: "/vacancies", icon: BriefcaseBusiness },
            { name: "Мои проекты", path: "/my-projects", icon: Folder },
            { name: "Где я участник", path: "/participating-projects", icon: Users },
            { name: "Мои отклики", path: "/my-applications", icon: Send },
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

const isActivePath = (pathname, path) => pathname === path || pathname.startsWith(`${path}/`);

const findActiveGroupId = pathname => GROUPS.find(
    group => group.items.some(item => isActivePath(pathname, item.path))
)?.id ?? null;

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
    const activeGroupId = findActiveGroupId(location.pathname);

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

    return (
        <aside className="sidebar">
            <nav>
                <div className="sidebar-label">Навигация</div>
                {GROUPS.map(group => {
                    const GroupIcon = group.icon;
                    const isExpanded = expandedGroups.has(group.id);
                    const groupIsActive = group.items.some(item => isActivePath(location.pathname, item.path));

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
                                        const itemIsActive = isActivePath(location.pathname, item.path);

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
