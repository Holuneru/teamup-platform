import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";

import api from "../api/axios";

import Layout from "../components/Layout";
import UserAvatar from "../components/UserAvatar";
import ResumePreview from "../components/ResumePreview";
import { useFeedback } from "../context/FeedbackContext";

import "./project-details.css";

export default function ProjectDetails() {

    const { id } = useParams();
    const { notify } = useFeedback();

    const [project, setProject] = useState(null);

    const [members, setMembers] = useState([]);

    const [applied, setApplied] = useState(false);

    const [applyOpen, setApplyOpen] = useState(false);

    const [resume, setResume] = useState(null);
    const [resumeLoading, setResumeLoading] = useState(false);
    const [attachResume, setAttachResume] = useState(false);

    const [coverLetter, setCoverLetter] = useState("");
    const [submitting, setSubmitting] = useState(false);

    useEffect(() => {

        const fetchProject = async () => {

            try {

                const res = await api.get(`/projects/${id}`);

                setProject(res.data);

                const membersRes = await api.get(`/projects/${id}/members`);

                setMembers(membersRes.data);

            } catch (err) {

                console.log(err);

            }

            try {

                const applicationsRes = await api.get("/applications/my");

                setApplied(
                    (applicationsRes.data ?? []).some(
                        application =>
                            application.projectId === Number(id)
                            && application.status === "PENDING"
                    )
                );

            } catch (err) {

                console.log(err);

            }

        };

        fetchProject();

    }, [id]);

    const openApplyModal = async () => {

        setCoverLetter("");
        setApplyOpen(true);
        setResumeLoading(true);

        try {

            const res = await api.get("/resume/me");

            setResume(res.data);
            setAttachResume(res.data?.status === "PUBLISHED");

        } catch (err) {

            if (err.response?.status !== 404) {
                notify("Не удалось загрузить резюме.");
            }

            setResume(null);
            setAttachResume(false);

        } finally {

            setResumeLoading(false);

        }

    };

    const closeApplyModal = () => {

        if (!submitting) {
            setApplyOpen(false);
        }

    };

    const handleApply = async (event) => {

        event.preventDefault();

        setSubmitting(true);

        try {

            await api.post(`/projects/${id}/apply`, {
                resumeId: attachResume && resume?.status === "PUBLISHED" ? resume.id : null,
                coverLetter: coverLetter.trim() ? coverLetter.trim() : null
            });

            setApplied(true);
            setApplyOpen(false);
            setCoverLetter("");

            notify("Заявка отправлена", "success");

        } catch (err) {

            console.log(err);

            notify(err.response?.data?.message || "Не удалось отправить заявку.");

        } finally {

            setSubmitting(false);

        }

    };

    if (!project) {

        return (

            <Layout>

                <h2>Loading...</h2>

            </Layout>

        );

    }

    return (

        <Layout>

            <div className="project-details">

                <div className="project-hero">

                    <div className="project-hero-left">

                        <h1>

                            {project.title}

                        </h1>

                        <div className="project-meta">

                            <span>

                                Участников: {members.length}

                            </span>

                            <span>

                                Создан:

                                {" "}

                                {project.createdAt
                                    ? new Date(project.createdAt).toLocaleDateString("ru-RU")
                                    : "—"}

                            </span>

                        </div>

                    </div>

                    <button
                        className="apply-button"
                        onClick={openApplyModal}
                        disabled={applied}
                    >

                        {applied
                            ? "Заявка отправлена"
                            : "Подать заявку"}

                    </button>

                </div>

                <section className="project-card">

                    <h2>

                        Описание проекта

                    </h2>

                    <p className="project-description">

                        {project.description}

                    </p>

                </section>

                <section className="project-card">

                    <h2>

                        Необходимые навыки

                    </h2>

                    <div className="skills">

                        {project.requiredSkills?.length ? (

                            project.requiredSkills.map(skill => (

                                <span
                                    key={skill}
                                    className="skill"
                                >

                                    {skill}

                                </span>

                            ))

                        ) : (

                            <span className="empty-text">

                                Навыки не указаны

                            </span>

                        )}

                    </div>

                </section>

                <section className="project-card">

                    <h2>

                        Руководитель проекта

                    </h2>

                    {project.owner ? (

                        <UserAvatar
                            user={project.owner}
                        />

                    ) : (

                        <p className="empty-text">

                            Неизвестно

                        </p>

                    )}

                </section>

                <section className="project-card">

                    <h2>

                        Участники команды

                    </h2>

                    {members.length === 0 ? (

                        <p className="empty-text">

                            Пока участников нет.

                        </p>

                    ) : (

                        <div className="members-list">

                            {members.map(member => (

                                <div
                                    key={member.id}
                                    className="member-card"
                                >

                                    <UserAvatar
                                        user={member}
                                    />

                                    <div className="member-info">

                                        <div className="member-role">

                                            {member.role}

                                        </div>

                                    </div>

                                </div>

                            ))}

                        </div>

                    )}

                </section>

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
                            aria-labelledby="apply-modal-title"
                            onSubmit={handleApply}
                        >

                            <header className="apply-modal-header">

                                <div>

                                    <span className="apply-modal-eyebrow">ОТКЛИК</span>

                                    <h2 id="apply-modal-title">Заявка на участие</h2>

                                    <p>{project.title}</p>

                                </div>

                            </header>

                            <section className="apply-modal-section">

                                <h3>Резюме</h3>

                                {resumeLoading ? (

                                    <p className="apply-modal-hint">Загружаем резюме...</p>

                                ) : resume ? (

                                    resume.status === "PUBLISHED" ? (

                                        <>

                                            <label className="apply-modal-check">

                                                <input
                                                    type="checkbox"
                                                    checked={attachResume}
                                                    onChange={event => setAttachResume(event.target.checked)}
                                                />

                                                Приложить резюме «{resume.desiredRole || "Без роли"}»

                                            </label>

                                            {attachResume && <ResumePreview resume={resume} />}

                                        </>

                                    ) : (

                                        <p className="apply-modal-hint">

                                            Резюме сохранено как черновик.{" "}

                                            <Link to="/resume" onClick={closeApplyModal}>
                                                Опубликуйте его
                                            </Link>

                                            , чтобы приложить к отклику.

                                        </p>

                                    )

                                ) : (

                                    <p className="apply-modal-hint">

                                        Резюме не заполнено.{" "}

                                        <Link to="/resume" onClick={closeApplyModal}>
                                            Заполнить резюме
                                        </Link>

                                        {" "}— необязательно, отклик можно отправить и без него.

                                    </p>

                                )}

                            </section>

                            <section className="apply-modal-section">

                                <label className="apply-modal-label" htmlFor="apply-cover-letter">

                                    Сопроводительное письмо

                                </label>

                                <textarea
                                    id="apply-cover-letter"
                                    rows={5}
                                    maxLength={1000}
                                    value={coverLetter}
                                    onChange={event => setCoverLetter(event.target.value)}
                                    placeholder="Почему хотите участвовать и чем можете быть полезны"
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
                                    disabled={submitting || resumeLoading}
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
