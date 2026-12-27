import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";

import Layout from "../components/Layout";
import ResumePreview from "../components/ResumePreview";
import { useFeedback } from "../context/FeedbackContext";
import { useUser } from "../context/UserContext";
import api from "../api/axios";

import "./project-details.css";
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
    const { user, loading: userLoading } = useUser();
    const { notify } = useFeedback();

    const [vacancy, setVacancy] = useState(null);
    const [loadedId, setLoadedId] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [reloadToken, setReloadToken] = useState(0);

    const [appliedVacancyId, setAppliedVacancyId] = useState(null);
    const [applyOpenForId, setApplyOpenForId] = useState(null);
    const [resume, setResume] = useState(null);
    const [resumeLoading, setResumeLoading] = useState(false);
    const [coverLetter, setCoverLetter] = useState("");
    const [submitting, setSubmitting] = useState(false);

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

    useEffect(() => {

        let cancelled = false;

        api.get("/applications/my")
            .then(res => {
                if (!cancelled) {
                    const hasPending = (res.data ?? []).some(
                        application =>
                            application.vacancyId === Number(id)
                            && application.status === "PENDING"
                    );
                    setAppliedVacancyId(hasPending ? id : null);
                }
            })
            .catch(err => {
                if (!cancelled) {
                    setAppliedVacancyId(null);
                }
                console.log(
                    "Ошибка загрузки откликов:",
                    err.response?.status,
                    err.response?.data ?? err.message
                );
            });

        return () => {
            cancelled = true;
        };

    }, [id, reloadToken]);

    const openApplyModal = async () => {

        setCoverLetter("");
        setApplyOpenForId(id);
        setResumeLoading(true);

        try {

            const res = await api.get("/resume/me");

            setResume(res.data);

        } catch (err) {

            if (err.response?.status !== 404) {
                notify("Не удалось загрузить резюме.");
            }

            setResume(null);

        } finally {

            setResumeLoading(false);

        }

    };

    const closeApplyModal = () => {

        if (!submitting) {
            setApplyOpenForId(null);
        }

    };

    const handleApply = async event => {

        event.preventDefault();

        if (resume?.status !== "PUBLISHED") {
            notify("Для отклика на вакансию нужно опубликованное резюме.");
            return;
        }

        setSubmitting(true);

        try {

            await api.post(`/vacancies/${id}/apply`, {
                resumeId: resume.id,
                coverLetter: coverLetter.trim() ? coverLetter.trim() : null
            });

            setAppliedVacancyId(id);
            setApplyOpenForId(null);
            setCoverLetter("");
            notify("Отклик отправлен", "success");

        } catch (err) {

            console.log(err);
            notify(err.response?.data?.message || "Не удалось отправить отклик.");

        } finally {

            setSubmitting(false);

        }

    };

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
    const applied = appliedVacancyId === id;
    const applyOpen = applyOpenForId === id;
    const isOwner = user?.id === vacancy.createdById;
    const canApply = isOpen && !userLoading && Boolean(user) && !isOwner;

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
                        {canApply && (
                            <button
                                type="button"
                                className="vacancy-apply-button"
                                onClick={openApplyModal}
                                disabled={applied}
                            >
                                {applied ? "Отклик отправлен" : "Откликнуться"}
                            </button>
                        )}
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

                {applyOpen && (
                    <div
                        className="apply-modal-backdrop"
                        onMouseDown={event => {
                            if (event.target === event.currentTarget) {
                                closeApplyModal();
                            }
                        }}
                    >
                        <form
                            className="apply-modal"
                            role="dialog"
                            aria-modal="true"
                            aria-labelledby="vacancy-apply-modal-title"
                            onSubmit={handleApply}
                        >
                            <header className="apply-modal-header">
                                <div>
                                    <span className="apply-modal-eyebrow">ОТКЛИК НА ВАКАНСИЮ</span>
                                    <h2 id="vacancy-apply-modal-title">Отклик на вакансию</h2>
                                    <p>
                                        {vacancy.title}
                                        {vacancy.projectTitle ? ` · ${vacancy.projectTitle}` : ""}
                                    </p>
                                </div>
                            </header>

                            <section className="apply-modal-section">
                                <h3>Резюме</h3>
                                {resumeLoading ? (
                                    <p className="apply-modal-hint">Загружаем резюме...</p>
                                ) : resume ? (
                                    resume.status === "PUBLISHED" ? (
                                        <>
                                            <p className="apply-modal-hint">
                                                К отклику будет приложено резюме «{resume.desiredRole || "Без роли"}».
                                            </p>
                                            <ResumePreview resume={resume} />
                                        </>
                                    ) : (
                                        <p className="apply-modal-hint">
                                            Резюме сохранено как черновик. Для отклика на вакансию нужно
                                            опубликованное резюме.{" "}
                                            <Link to="/resume" onClick={closeApplyModal}>
                                                Опубликуйте его
                                            </Link>
                                            .
                                        </p>
                                    )
                                ) : (
                                    <p className="apply-modal-hint">
                                        Резюме не заполнено. Для отклика на вакансию нужно опубликованное
                                        резюме.{" "}
                                        <Link to="/resume" onClick={closeApplyModal}>
                                            Заполнить резюме
                                        </Link>
                                        .
                                    </p>
                                )}
                            </section>

                            <section className="apply-modal-section">
                                <label className="apply-modal-label" htmlFor="vacancy-apply-cover-letter">
                                    Сопроводительное письмо
                                </label>
                                <textarea
                                    id="vacancy-apply-cover-letter"
                                    rows={5}
                                    maxLength={1000}
                                    value={coverLetter}
                                    onChange={event => setCoverLetter(event.target.value)}
                                    placeholder="Почему хотите откликнуться на эту вакансию и чем можете быть полезны"
                                />
                                <span className="apply-modal-counter">
                                    {coverLetter.length}/1000
                                </span>
                            </section>

                            <div className="apply-modal-actions">
                                <button
                                    type="button"
                                    className="apply-modal-cancel"
                                    onClick={closeApplyModal}
                                    disabled={submitting}
                                >
                                    Отмена
                                </button>
                                <button
                                    type="submit"
                                    className="apply-modal-submit"
                                    disabled={
                                        submitting
                                        || resumeLoading
                                        || resume?.status !== "PUBLISHED"
                                    }
                                >
                                    {submitting ? "Отправляем..." : "Отправить отклик"}
                                </button>
                            </div>
                        </form>
                    </div>
                )}

            </div>

        </Layout>

    );

}
