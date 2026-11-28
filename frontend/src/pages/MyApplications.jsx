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

const STATUS_SECTIONS = [
    { status: "PENDING", title: "Ожидают ответа" },
    { status: "ACCEPTED", title: "Приняты" },
    { status: "REJECTED", title: "Отклонены" },
    { status: "REMOVED", title: "Сняты" }
];

const statusClass = status => `my-application-status ${String(status || "").toLowerCase()}`;

const formatDate = value => (
    value ? new Date(value).toLocaleDateString("ru-RU") : "—"
);

const buildSections = applications => {

    const sections = STATUS_SECTIONS
        .map(section => ({
            ...section,
            items: applications.filter(application => application.status === section.status)
        }))
        .filter(section => section.items.length > 0);

    const knownStatuses = new Set(STATUS_SECTIONS.map(section => section.status));
    const other = applications.filter(application => !knownStatuses.has(application.status));

    if (other.length > 0) {
        sections.push({ status: "OTHER", title: "Другие", items: other });
    }

    return sections;

};

export default function MyApplications() {

    const { notify } = useFeedback();

    const [loading, setLoading] = useState(true);
    const [applications, setApplications] = useState([]);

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

    const sections = buildSections(applications);

    return (

        <Layout>

            <div className="my-applications">

                <header className="applications-header">

                    <div>

                        <h1>Мои отклики</h1>

                        <p className="applications-subtitle">
                            Заявки, которые вы отправили на проекты.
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

                    <div className="applications-sections">

                        {sections.map(section => (

                            <section
                                key={section.status}
                                className="applications-section"
                                aria-labelledby={`applications-section-${section.status}`}
                            >

                                <header className="applications-section-header">
                                    <h2 id={`applications-section-${section.status}`}>
                                        {section.title}
                                    </h2>
                                    <span className="applications-section-count">
                                        {section.items.length}
                                    </span>
                                </header>

                                <div className="applications-list">

                                    {section.items.map(application => (

                                        <article key={application.id} className="my-application-card">

                                            <div className="my-application-head">

                                                <h3>{application.projectTitle || "Проект"}</h3>

                                                <span className={statusClass(application.status)}>
                                                    {STATUS_LABELS[application.status] || application.status}
                                                </span>

                                            </div>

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

                            </section>

                        ))}

                    </div>

                )}

            </div>

        </Layout>

    );

}
