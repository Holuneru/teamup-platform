import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";

import Layout from "../components/Layout";
import api from "../api/axios";

import "./vacancies.css";

const FORMAT_LABELS = {
    ONLINE: "Онлайн",
    OFFLINE: "Оффлайн",
    BOTH: "Онлайн и оффлайн"
};

const formatDate = value => (
    value ? new Date(value).toLocaleDateString("ru-RU") : "—"
);

export default function VacancyDetails() {

    const { id } = useParams();

    const [vacancy, setVacancy] = useState(null);
    const [loadedId, setLoadedId] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [reloadToken, setReloadToken] = useState(0);

    useEffect(() => {

        let cancelled = false;

        api.get(`/vacancies/${id}`)
            .then(res => {
                if (!cancelled) {
                    setVacancy(res.data);
                    setError(null);
                    setLoadedId(id);
                }
            })
            .catch(err => {

                if (cancelled) {
                    return;
                }

                console.error(
                    "Ошибка загрузки вакансии:",
                    err.response?.status,
                    err.response?.data ?? err.message
                );

                const status = err.response?.status;
                setVacancy(null);
                setError(status === 404 ? "notFound" : status === 403 ? "forbidden" : "failed");
                setLoadedId(id);

            })
            .finally(() => {
                if (!cancelled) {
                    setLoading(false);
                }
            });

        return () => {
            cancelled = true;
        };

    }, [id, reloadToken]);

    const retry = () => {
        setLoading(true);
        setError(null);
        setReloadToken(value => value + 1);
    };

    if (loading || loadedId !== id) {
        return (
            <Layout>
                <div className="vacancy-details-page">
                    <div className="vacancies-state">
                        Загрузка вакансии...
                    </div>
                </div>
            </Layout>
        );
    }

    if (error) {

        const notFound = error === "notFound";
        const forbidden = error === "forbidden";

        return (
            <Layout>
                <div className="vacancy-details-page">
                    <Link className="vacancy-back" to="/vacancies">
                        ← К вакансиям
                    </Link>
                    <div className="vacancy-error-card">
                        <span className="vacancies-eyebrow">ВАКАНСИЯ</span>
                        <h1>
                            {notFound
                                ? "Вакансия не найдена"
                                : forbidden
                                    ? "Вакансия недоступна"
                                    : "Не удалось загрузить вакансию"}
                        </h1>
                        <p>
                            {notFound
                                ? "Возможно, вакансия была удалена или ссылка устарела."
                                : forbidden
                                    ? "Закрытая вакансия доступна только владельцу и участникам проекта."
                                    : "Проверьте подключение и попробуйте ещё раз."}
                        </p>
                        <div className="vacancy-error-actions">
                            {!notFound && !forbidden && (
                                <button
                                    type="button"
                                    className="vacancy-error-primary"
                                    onClick={retry}
                                >
                                    Повторить
                                </button>
                            )}
                            <Link className="vacancy-error-secondary" to="/vacancies">
                                К вакансиям
                            </Link>
                            <Link className="vacancy-error-secondary" to="/projects">
                                К проектам
                            </Link>
                        </div>
                    </div>
                </div>
            </Layout>
        );

    }

    const skills = vacancy.skills ?? [];
    const isOpen = vacancy.status === "OPEN";

    return (

        <Layout>

            <div className="vacancy-details-page">

                <Link className="vacancy-back" to="/vacancies">
                    ← К вакансиям
                </Link>

                <article className="vacancy-details-card">

                    <header className="vacancy-details-header">
                        <div>
                            <span className="vacancies-eyebrow">ВАКАНСИЯ</span>
                            <h1>{vacancy.title}</h1>
                            <div className="vacancy-details-meta">
                                <span className={`vacancy-status ${isOpen ? "open" : "closed"}`}>
                                    {isOpen ? "Открыта" : "Закрыта"}
                                </span>
                                <span className="vacancy-format">
                                    {FORMAT_LABELS[vacancy.participationFormat] || "Формат не указан"}
                                </span>
                            </div>
                        </div>
                    </header>

                    <section className="vacancy-details-section">
                        <h2>Проект</h2>
                        <Link
                            className="vacancy-project-link"
                            to={`/projects/${vacancy.projectId}`}
                        >
                            {vacancy.projectTitle || "Открыть проект"}
                        </Link>
                    </section>

                    <section className="vacancy-details-section">
                        <h2>Описание</h2>
                        {vacancy.description ? (
                            <p className="vacancy-details-description">
                                {vacancy.description}
                            </p>
                        ) : (
                            <p className="vacancy-details-empty">
                                Описание не указано.
                            </p>
                        )}
                    </section>

                    <section className="vacancy-details-section">
                        <h2>Навыки</h2>
                        {skills.length > 0 ? (
                            <div className="vacancy-skills">
                                {skills.map(skill => (
                                    <span
                                        key={skill.id ?? skill.name}
                                        className="vacancy-skill"
                                    >
                                        {skill.name}
                                    </span>
                                ))}
                            </div>
                        ) : (
                            <p className="vacancy-details-empty">
                                Навыки не указаны.
                            </p>
                        )}
                    </section>

                    {!isOpen && (
                        <p className="vacancy-closed-note">
                            Вакансия закрыта и не отображается в общем каталоге.
                        </p>
                    )}

                    <footer className="vacancy-details-footer">
                        <div className="vacancy-details-dates">
                            <span>Создана: {formatDate(vacancy.createdAt)}</span>
                            {vacancy.updatedAt && (
                                <span>Обновлена: {formatDate(vacancy.updatedAt)}</span>
                            )}
                            {vacancy.closedAt && (
                                <span>Закрыта: {formatDate(vacancy.closedAt)}</span>
                            )}
                        </div>
                        <Link
                            className="vacancy-project-button"
                            to={`/projects/${vacancy.projectId}`}
                        >
                            Открыть проект
                        </Link>
                    </footer>

                </article>

            </div>

        </Layout>

    );

}
