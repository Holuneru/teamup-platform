import { useCallback, useEffect, useRef, useState } from "react";
import { Bell, CheckCheck, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import Layout from "../components/Layout";
import {
    deleteAllNotifications,
    deleteNotifications,
    getNotifications,
    markAllNotificationsRead,
    markNotificationRead
} from "../api/messaging";
import { useFeedback } from "../context/FeedbackContext";
import "./messaging.css";

export default function Notifications() {
    const navigate = useNavigate();
    const { notify, confirm } = useFeedback();
    const [notifications, setNotifications] = useState([]);
    const [selectedIds, setSelectedIds] = useState([]);
    const [loading, setLoading] = useState(true);
    const [deleting, setDeleting] = useState(false);
    const selectAllRef = useRef(null);

    const loadNotifications = useCallback(async () => {
        try {
            const response = await getNotifications();
            const items = response.data ?? [];
            setNotifications(items);
            setSelectedIds(current => {
                const existing = current.filter(id => items.some(item => item.id === id));
                return existing.length === current.length ? current : existing;
            });
        } catch (error) {
            console.error(error);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        const initialLoad = window.setTimeout(loadNotifications, 0);
        const timer = window.setInterval(loadNotifications, 15000);
        return () => {
            window.clearTimeout(initialLoad);
            window.clearInterval(timer);
        };
    }, [loadNotifications]);

    const openNotification = async notification => {
        if (!notification.readAt) {
            await markNotificationRead(notification.id);
            setNotifications(current => current.map(item => item.id === notification.id
                ? { ...item, readAt: new Date().toISOString() }
                : item));
        }
        navigate(notification.targetUrl || "/dashboard");
    };

    const markAllRead = async () => {
        try {
            await markAllNotificationsRead();
            setNotifications(current => current.map(item => ({ ...item, readAt: new Date().toISOString() })));
        } catch (error) {
            console.error(error);
            notify("Не удалось отметить уведомления прочитанными.");
        }
    };

    const toggleSelection = id => {
        setSelectedIds(current => current.includes(id)
            ? current.filter(item => item !== id)
            : [...current, id]);
    };

    const allSelected = notifications.length > 0 && selectedIds.length === notifications.length;
    const someSelected = selectedIds.length > 0 && !allSelected;

    useEffect(() => {
        if (selectAllRef.current) {
            selectAllRef.current.indeterminate = someSelected;
        }
    }, [someSelected]);

    const toggleSelectAll = () => {
        setSelectedIds(allSelected ? [] : notifications.map(item => item.id));
    };

    const handleDeleteSelected = async () => {
        if (!selectedIds.length || deleting) {
            return;
        }
        const confirmed = await confirm(
            `Выбрано уведомлений: ${selectedIds.length}. Удалить их?`,
            {
                title: "Удалить выбранные уведомления?",
                confirmLabel: "Удалить"
            }
        );
        if (!confirmed) {
            return;
        }
        setDeleting(true);
        try {
            await deleteNotifications(selectedIds);
            const removedIds = new Set(selectedIds);
            setNotifications(current => current.filter(item => !removedIds.has(item.id)));
            setSelectedIds([]);
            notify("Выбранные уведомления удалены.", "success");
        } catch (error) {
            console.error(error);
            notify(error.response?.data?.message || "Не удалось удалить уведомления.");
        } finally {
            setDeleting(false);
        }
    };

    const handleDeleteAll = async () => {
        if (!notifications.length || deleting) {
            return;
        }
        const confirmed = await confirm(
            "Все уведомления будут удалены. Это действие необратимо.",
            {
                title: "Очистить все уведомления?",
                confirmLabel: "Очистить"
            }
        );
        if (!confirmed) {
            return;
        }
        setDeleting(true);
        try {
            await deleteAllNotifications();
            setNotifications([]);
            setSelectedIds([]);
            notify("Уведомления очищены.", "success");
        } catch (error) {
            console.error(error);
            notify(error.response?.data?.message || "Не удалось очистить уведомления.");
        } finally {
            setDeleting(false);
        }
    };

    const unreadCount = notifications.filter(item => !item.readAt).length;

    return (
        <Layout>
            <section className="notifications-page">
                <header className="messaging-heading">
                    <div>
                        <span className="messaging-eyebrow">TeamUp / Активность</span>
                        <h1>Уведомления</h1>
                    </div>
                    <div className="messaging-heading-actions">
                        <button
                            className="mark-all-button"
                            onClick={markAllRead}
                            disabled={!unreadCount || deleting}
                        >
                            <CheckCheck size={17} /> Прочитать все
                        </button>
                        <button
                            type="button"
                            className="clear-all-button"
                            onClick={handleDeleteAll}
                            disabled={!notifications.length || deleting}
                        >
                            <Trash2 size={15} /> Очистить все
                        </button>
                    </div>
                </header>
                {loading ? <p className="messaging-muted">Загрузка...</p> : notifications.length === 0 ? (
                    <div className="notifications-empty">
                        <Bell size={28} />
                        <h2>Пока тихо</h2>
                        <p>Здесь появятся приглашения, заявки и новые сообщения.</p>
                    </div>
                ) : (
                    <>
                        <div className="notification-toolbar">
                            <label className="notification-select-all">
                                <input
                                    ref={selectAllRef}
                                    type="checkbox"
                                    checked={allSelected}
                                    onChange={toggleSelectAll}
                                    disabled={deleting}
                                />
                                Выбрать все
                            </label>
                            <div className="notification-actions">
                                <button
                                    type="button"
                                    className="notification-action danger"
                                    onClick={handleDeleteSelected}
                                    disabled={!selectedIds.length || deleting}
                                >
                                    <Trash2 size={15} />
                                    Удалить выбранные{selectedIds.length ? ` (${selectedIds.length})` : ""}
                                </button>
                            </div>
                        </div>
                        <div className="notification-feed">
                            {notifications.map(notification => (
                                <div
                                    key={notification.id}
                                    className={`notification-entry ${notification.readAt ? "read" : "unread"}`}
                                >
                                    <label className="notification-select">
                                        <input
                                            type="checkbox"
                                            checked={selectedIds.includes(notification.id)}
                                            onChange={() => toggleSelection(notification.id)}
                                            disabled={deleting}
                                            aria-label={`Выбрать уведомление: ${notification.title}`}
                                        />
                                    </label>
                                    <button
                                        type="button"
                                        className={`notification-row ${notification.readAt ? "read" : "unread"}`}
                                        onClick={() => openNotification(notification)}
                                    >
                                        <span className="notification-marker" />
                                        <span className="notification-icon"><Bell size={18} /></span>
                                        <span className="notification-copy">
                                            <strong>{notification.title}</strong>
                                            <span>{notification.body}</span>
                                            <time>{new Date(notification.createdAt).toLocaleString()}</time>
                                        </span>
                                    </button>
                                </div>
                            ))}
                        </div>
                    </>
                )}
            </section>
        </Layout>
    );
}
