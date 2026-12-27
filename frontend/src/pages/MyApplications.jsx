import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";

import api from "../api/axios";
import Layout from "../components/Layout";
import { useFeedback } from "../context/FeedbackContext";

import "./my-applications.css";

const STATUS_LABELS = {
    PENDING: "Ожидает ответа",
    ACCEPTED: "Принята",
    REJECTED: "Отклонена",
    REMOVED: "Снята"
};

const TABS = [
    { value: "ALL", label: "Все" },
    { value: "PENDING", label: "Ожидаем" },
    { value: "ACCEPTED", label: "Приняты" },
    { value: "REJECTED", label: "Отклонены" },
    { value: "REMOVED", label: "Сняты" }
];

const statusClass = status => `my-application-status ${String(status || "").toLowerCase()}`;

const formatDate = value => (
    value ? new Date(value).toLocaleDateString("ru-RU") : "—"
);

export default function MyApplications() {

    const { notify } = useFeedback();

    const [loading, setLoading] = useState(true);
    const [applications, setApplications] = useState([]);
    const [activeTab, setActiveTab] = useState("ALL");

    const loadData = useCallback(async () => {

        try {

            const response = await api.get("/applications/my");

            setApplications(response.data ?? []);

        } catch (err) {

            console.log(err);

            notify("Не удалось загрузить отклики.");

        } finally {

            setLoading(false);

        }

    }, [notify]);

    useEffect(() => {

        const timer = window.setTimeout(loadData, 0);

        return () => window.clearTimeout(timer);

    }, [loadData]);

    const countFor = value => value === "ALL"
        ? applications.length
        : applications.filter(application => application.status === value).length;

    const visibleApplications = activeTab === "ALL"
        ? applications
        : applications.filter(application => application.status === activeTab);

    return (

        <Layout>

            <div className="my-applications">

                <header className="applications-header">

                    <div>

                        <h1>Мои отклики</h1>

                        <p className="applications-subtitle">
                            Заявки на проекты и отклики на вакансии, которые вы отправили.
                        </p>

                    </div>

                    <Link className="applications-browse" to="/projects">

                        Найти проекты

                    </Link>

                </header>

                {loading ? (

                    <p className="applications-empty">Загрузка откликов...</p>

                ) : applications.length === 0 ? (

                    <div className="applications-empty">

                        <p>Вы ещё не отправляли откликов.</p>

                        <Link to="/projects">Посмотреть проекты</Link>

                    </div>

                ) : (

                    <>

                        <div
                            className="applications-tabs"
                            role="group"
                            aria-label="Фильтр откликов по статусу"
                        >

                            {TABS.map(tab => (

                                <button
                                    key={tab.value}
                                    type="button"
                                    className={activeTab === tab.value ? "active" : ""}
                                    onClick={() => setActiveTab(tab.value)}
                                    aria-pressed={activeTab === tab.value}
                                >

                                    {tab.label}
                                    <span>{countFor(tab.value)}</span>

                                </button>

                            ))}

                        </div>

                        {visibleApplications.length === 0 ? (

                            <div className="applications-empty">
                                Откликов с таким статусом нет.
                            </div>

                        ) : (

                            <div className="applications-list">

                                {visibleApplications.map(application => (

                                    <article key={application.id} className="my-application-card">

                                        <div className="my-application-head">

                                            <h2>{application.projectTitle || "Проект"}</h2>

                                            <span className={statusClass(application.status)}>
                                                {STATUS_LABELS[application.status] || application.status}
                                            </span>

                                        </div>

                                        {application.vacancyId && (
                                            <p className="my-application-vacancy">
                                                Вакансия:{" "}
                                                <Link to={`/vacancies/${application.vacancyId}`}>
                                                    {application.vacancyTitle || "Вакансия"}
                                                </Link>
                                            </p>
                                        )}

                                        <p className="my-application-date">
                                            Отправлен {formatDate(application.createdAt)}
                                            {application.updatedAt && application.status !== "PENDING" && (
                                                <> · решение {formatDate(application.updatedAt)}</>
                                            )}
                                        </p>

                                        {application.coverLetter && (
                                            <p className="my-application-letter">
                                                {application.coverLetter}
                                            </p>
                                        )}

                                        <div className="my-application-footer">

                                            <span className="my-application-resume">
                                                {application.resume
                                                    ? `Резюме: ${application.resume.desiredRole || "без роли"}`
                                                    : "Без резюме"}
                                            </span>

                                            <Link
                                                className="my-application-open"
                                                to={`/projects/${application.projectId}`}
                                            >
                                                Открыть проект
                                            </Link>

                                        </div>

                                    </article>

                                ))}

                            </div>

                        )}

                    </>

                )}

            </div>

        </Layout>

    );

}
