import { useCallback, useEffect, useState } from "react";
import { Plus, Trash2 } from "lucide-react";

import api from "../api/axios";
import Layout from "../components/Layout";
import { useFeedback } from "../context/FeedbackContext";

import "./resume.css";

const EMPTY_EXPERIENCE = {
    organization: "",
    position: "",
    startPeriod: "",
    endPeriod: "",
    description: ""
};

const EMPTY_PROJECT = {
    title: "",
    link: "",
    role: "",
    description: ""
};

const EMPTY_EDUCATION = {
    institution: "",
    program: "",
    startPeriod: "",
    endPeriod: "",
    description: ""
};

const EMPTY_FORM = {
    desiredRole: "",
    summary: "",
    participationFormat: "BOTH",
    availability: "",
    githubUrl: "",
    portfolioUrl: ""
};

const PARTICIPATION_FORMATS = [
    { value: "ONLINE", label: "Онлайн" },
    { value: "OFFLINE", label: "Оффлайн" },
    { value: "BOTH", label: "Онлайн и оффлайн" }
];

const toText = value => {

    const trimmed = (value ?? "").trim();

    return trimmed ? trimmed : null;

};

const toPeriod = value => (value ? value : null);

export default function Resume() {

    const { notify, confirm } = useFeedback();

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [status, setStatus] = useState(null);

    const [skills, setSkills] = useState([]);
    const [selectedSkills, setSelectedSkills] = useState([]);

    const [form, setForm] = useState(EMPTY_FORM);
    const [experiences, setExperiences] = useState([]);
    const [projects, setProjects] = useState([]);
    const [education, setEducation] = useState([]);

    const applyResume = useCallback(resume => {

        setStatus(resume.status ?? null);

        setForm({
            desiredRole: resume.desiredRole ?? "",
            summary: resume.summary ?? "",
            participationFormat: resume.participationFormat ?? "BOTH",
            availability: resume.availability ?? "",
            githubUrl: resume.githubUrl ?? "",
            portfolioUrl: resume.portfolioUrl ?? ""
        });

        setSelectedSkills((resume.skills ?? []).map(skill => skill.id));

        setExperiences((resume.experiences ?? []).map(item => ({
            organization: item.organization ?? "",
            position: item.position ?? "",
            startPeriod: item.startPeriod ?? "",
            endPeriod: item.endPeriod ?? "",
            description: item.description ?? ""
        })));

        setProjects((resume.projects ?? []).map(item => ({
            title: item.title ?? "",
            link: item.link ?? "",
            role: item.role ?? "",
            description: item.description ?? ""
        })));

        setEducation((resume.education ?? []).map(item => ({
            institution: item.institution ?? "",
            program: item.program ?? "",
            startPeriod: item.startPeriod ?? "",
            endPeriod: item.endPeriod ?? "",
            description: item.description ?? ""
        })));

    }, []);

    const resetForm = useCallback(() => {

        setStatus(null);
        setForm(EMPTY_FORM);
        setSelectedSkills([]);
        setExperiences([]);
        setProjects([]);
        setEducation([]);

    }, []);

    const loadData = useCallback(async () => {

        const [resumeResult, skillsResult] = await Promise.allSettled([
            api.get("/resume/me"),
            api.get("/skills")
        ]);

        if (skillsResult.status === "fulfilled") {
            setSkills(skillsResult.value.data ?? []);
        }

        if (resumeResult.status === "fulfilled") {
            applyResume(resumeResult.value.data);
        } else if (resumeResult.reason?.response?.status !== 404) {
            notify("Не удалось загрузить резюме.");
        }

        setLoading(false);

    }, [applyResume, notify]);

    useEffect(() => {

        const timer = window.setTimeout(loadData, 0);

        return () => window.clearTimeout(timer);

    }, [loadData]);

    const handleChange = event => {

        const { name, value } = event.target;

        setForm(current => ({
            ...current,
            [name]: value
        }));

    };

    const toggleSkill = skillId => {

        setSelectedSkills(current =>
            current.includes(skillId)
                ? current.filter(id => id !== skillId)
                : [...current, skillId]
        );

    };

    const updateItem = (setter, index, field, value) => {

        setter(current => current.map((item, itemIndex) => (
            itemIndex === index
                ? { ...item, [field]: value }
                : item
        )));

    };

    const addItem = (setter, empty) => {

        setter(current => [...current, { ...empty }]);

    };

    const removeItem = (setter, index) => {

        setter(current => current.filter((_, itemIndex) => itemIndex !== index));

    };

    const buildPayload = () => ({
        ...form,
        skillIds: selectedSkills,
        experiences: experiences.map(item => ({
            organization: item.organization.trim(),
            position: item.position.trim(),
            startPeriod: item.startPeriod,
            endPeriod: toPeriod(item.endPeriod),
            description: toText(item.description)
        })),
        projects: projects.map(item => ({
            title: item.title.trim(),
            link: toText(item.link),
            role: toText(item.role),
            description: toText(item.description)
        })),
        education: education.map(item => ({
            institution: item.institution.trim(),
            program: toText(item.program),
            startPeriod: toPeriod(item.startPeriod),
            endPeriod: toPeriod(item.endPeriod),
            description: toText(item.description)
        }))
    });

    const persist = async () => {

        const response = await api.put("/resume/me", buildPayload());

        applyResume(response.data);

        return response.data;

    };

    const handleSave = async event => {

        event.preventDefault();

        setSaving(true);

        try {

            await persist();

            notify("Резюме сохранено", "success");

        } catch (err) {

            console.log(err);

            notify(err.response?.data?.message || "Не удалось сохранить резюме.");

        } finally {

            setSaving(false);

        }

    };

    const handlePublish = async () => {

        if (!form.desiredRole.trim() || !form.summary.trim()) {

            notify("Для публикации заполните желаемую роль и раздел «О себе».");

            return;

        }

        setSaving(true);

        try {

            await persist();

            const response = await api.post("/resume/me/publish");

            applyResume(response.data);

            notify("Резюме опубликовано", "success");

        } catch (err) {

            console.log(err);

            notify(err.response?.data?.message || "Не удалось опубликовать резюме.");

        } finally {

            setSaving(false);

        }

    };

    const handleUnpublish = async () => {

        setSaving(true);

        try {

            await persist();

            const response = await api.post("/resume/me/unpublish");

            applyResume(response.data);

            notify("Резюме снято с публикации", "success");

        } catch (err) {

            console.log(err);

            notify(err.response?.data?.message || "Не удалось снять резюме с публикации.");

        } finally {

            setSaving(false);

        }

    };

    const handleDelete = async () => {

        const confirmed = await confirm(
            "Резюме будет удалено вместе со всеми разделами. Это действие нельзя отменить.",
            {
                title: "Удалить резюме?",
                confirmLabel: "Удалить"
            }
        );

        if (!confirmed) {
            return;
        }

        setSaving(true);

        try {

            await api.delete("/resume/me");

            resetForm();

            notify("Резюме удалено", "success");

        } catch (err) {

            console.log(err);

            notify(err.response?.data?.message || "Не удалось удалить резюме.");

        } finally {

            setSaving(false);

        }

    };

    if (loading) {

        return (
            <Layout>
                <div className="resume-page">
                    <p className="resume-loading">Загрузка резюме...</p>
                </div>
            </Layout>
        );

    }

    return (

        <Layout>

            <div className="resume-page">

                <header className="resume-header">

                    <div>

                        <h1>Резюме</h1>

                        <p className="resume-subtitle">
                            Заполните резюме, чтобы откликаться на вакансии проектов.
                        </p>

                    </div>

                    <span className={`resume-status ${status === "PUBLISHED" ? "published" : "draft"}`}>
                        {status === "PUBLISHED" ? "Опубликовано" : "Черновик"}
                    </span>

                </header>

                <form className="resume-form" onSubmit={handleSave}>

                    <section className="resume-section">

                        <h2>Основное</h2>

                        <label className="resume-field">
                            <span>Желаемая роль</span>
                            <input
                                name="desiredRole"
                                value={form.desiredRole}
                                onChange={handleChange}
                                maxLength={140}
                                placeholder="Например, Backend-разработчик"
                            />
                        </label>

                        <label className="resume-field">
                            <span>О себе</span>
                            <textarea
                                name="summary"
                                value={form.summary}
                                onChange={handleChange}
                                maxLength={2000}
                                rows="5"
                                placeholder="Опыт, интересы, чем можете быть полезны команде"
                            />
                        </label>

                        <div className="resume-row">

                            <label className="resume-field">
                                <span>Формат участия</span>
                                <select
                                    name="participationFormat"
                                    value={form.participationFormat}
                                    onChange={handleChange}
                                >
                                    {PARTICIPATION_FORMATS.map(format => (
                                        <option key={format.value} value={format.value}>
                                            {format.label}
                                        </option>
                                    ))}
                                </select>
                            </label>

                            <label className="resume-field">
                                <span>Доступность</span>
                                <input
                                    name="availability"
                                    value={form.availability}
                                    onChange={handleChange}
                                    maxLength={140}
                                    placeholder="Например, 20 часов в неделю"
                                />
                            </label>

                        </div>

                        <div className="resume-row">

                            <label className="resume-field">
                                <span>Ссылка на GitHub</span>
                                <input
                                    name="githubUrl"
                                    value={form.githubUrl}
                                    onChange={handleChange}
                                    maxLength={300}
                                    placeholder="https://github.com/username"
                                />
                            </label>

                            <label className="resume-field">
                                <span>Портфолио</span>
                                <input
                                    name="portfolioUrl"
                                    value={form.portfolioUrl}
                                    onChange={handleChange}
                                    maxLength={300}
                                    placeholder="https://..."
                                />
                            </label>

                        </div>

                        <div className="resume-field">

                            <span className="resume-field-title">Навыки</span>

                            {skills.length === 0 ? (
                                <p className="resume-hint">Навыки пока не загружены.</p>
                            ) : (
                                <div className="resume-skills">
                                    {skills.map(skill => (
                                        <button
                                            key={skill.id}
                                            type="button"
                                            className={selectedSkills.includes(skill.id) ? "resume-skill selected" : "resume-skill"}
                                            onClick={() => toggleSkill(skill.id)}
                                        >
                                            {skill.name}
                                        </button>
                                    ))}
                                </div>
                            )}

                        </div>

                    </section>

                    <section className="resume-section">

                        <div className="resume-section-header">

                            <h2>Опыт работы</h2>

                            <button
                                type="button"
                                className="resume-add-button"
                                onClick={() => addItem(setExperiences, EMPTY_EXPERIENCE)}
                            >
                                <Plus size={16} />
                                Добавить
                            </button>

                        </div>

                        {experiences.length === 0 && (
                            <p className="resume-hint">Раздел пока пуст.</p>
                        )}

                        {experiences.map((item, index) => (
                            <div className="resume-item" key={index}>

                                <div className="resume-row">

                                    <label className="resume-field">
                                        <span>Организация</span>
                                        <input
                                            value={item.organization}
                                            onChange={event => updateItem(setExperiences, index, "organization", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                    <label className="resume-field">
                                        <span>Должность</span>
                                        <input
                                            value={item.position}
                                            onChange={event => updateItem(setExperiences, index, "position", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                </div>

                                <div className="resume-row">

                                    <label className="resume-field">
                                        <span>Начало</span>
                                        <input
                                            type="month"
                                            value={item.startPeriod}
                                            onChange={event => updateItem(setExperiences, index, "startPeriod", event.target.value)}
                                        />
                                    </label>

                                    <label className="resume-field">
                                        <span>Окончание</span>
                                        <input
                                            type="month"
                                            value={item.endPeriod}
                                            onChange={event => updateItem(setExperiences, index, "endPeriod", event.target.value)}
                                        />
                                    </label>

                                </div>

                                <label className="resume-field">
                                    <span>Описание</span>
                                    <textarea
                                        value={item.description}
                                        onChange={event => updateItem(setExperiences, index, "description", event.target.value)}
                                        maxLength={1000}
                                        rows="3"
                                    />
                                </label>

                                <button
                                    type="button"
                                    className="resume-remove-button"
                                    onClick={() => removeItem(setExperiences, index)}
                                >
                                    <Trash2 size={15} />
                                    Удалить
                                </button>

                            </div>
                        ))}

                    </section>

                    <section className="resume-section">

                        <div className="resume-section-header">

                            <h2>Проекты</h2>

                            <button
                                type="button"
                                className="resume-add-button"
                                onClick={() => addItem(setProjects, EMPTY_PROJECT)}
                            >
                                <Plus size={16} />
                                Добавить
                            </button>

                        </div>

                        {projects.length === 0 && (
                            <p className="resume-hint">Раздел пока пуст.</p>
                        )}

                        {projects.map((item, index) => (
                            <div className="resume-item" key={index}>

                                <div className="resume-row">

                                    <label className="resume-field">
                                        <span>Название</span>
                                        <input
                                            value={item.title}
                                            onChange={event => updateItem(setProjects, index, "title", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                    <label className="resume-field">
                                        <span>Ваша роль</span>
                                        <input
                                            value={item.role}
                                            onChange={event => updateItem(setProjects, index, "role", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                </div>

                                <label className="resume-field">
                                    <span>Ссылка</span>
                                    <input
                                        value={item.link}
                                        onChange={event => updateItem(setProjects, index, "link", event.target.value)}
                                        maxLength={300}
                                        placeholder="https://..."
                                    />
                                </label>

                                <label className="resume-field">
                                    <span>Описание</span>
                                    <textarea
                                        value={item.description}
                                        onChange={event => updateItem(setProjects, index, "description", event.target.value)}
                                        maxLength={1000}
                                        rows="3"
                                    />
                                </label>

                                <button
                                    type="button"
                                    className="resume-remove-button"
                                    onClick={() => removeItem(setProjects, index)}
                                >
                                    <Trash2 size={15} />
                                    Удалить
                                </button>

                            </div>
                        ))}

                    </section>

                    <section className="resume-section">

                        <div className="resume-section-header">

                            <h2>Образование</h2>

                            <button
                                type="button"
                                className="resume-add-button"
                                onClick={() => addItem(setEducation, EMPTY_EDUCATION)}
                            >
                                <Plus size={16} />
                                Добавить
                            </button>

                        </div>

                        {education.length === 0 && (
                            <p className="resume-hint">Раздел пока пуст.</p>
                        )}

                        {education.map((item, index) => (
                            <div className="resume-item" key={index}>

                                <div className="resume-row">

                                    <label className="resume-field">
                                        <span>Учебное заведение</span>
                                        <input
                                            value={item.institution}
                                            onChange={event => updateItem(setEducation, index, "institution", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                    <label className="resume-field">
                                        <span>Программа</span>
                                        <input
                                            value={item.program}
                                            onChange={event => updateItem(setEducation, index, "program", event.target.value)}
                                            maxLength={140}
                                        />
                                    </label>

                                </div>

                                <div className="resume-row">

                                    <label className="resume-field">
                                        <span>Начало</span>
                                        <input
                                            type="month"
                                            value={item.startPeriod}
                                            onChange={event => updateItem(setEducation, index, "startPeriod", event.target.value)}
                                        />
                                    </label>

                                    <label className="resume-field">
                                        <span>Окончание</span>
                                        <input
                                            type="month"
                                            value={item.endPeriod}
                                            onChange={event => updateItem(setEducation, index, "endPeriod", event.target.value)}
                                        />
                                    </label>

                                </div>

                                <label className="resume-field">
                                    <span>Описание</span>
                                    <textarea
                                        value={item.description}
                                        onChange={event => updateItem(setEducation, index, "description", event.target.value)}
                                        maxLength={1000}
                                        rows="3"
                                    />
                                </label>

                                <button
                                    type="button"
                                    className="resume-remove-button"
                                    onClick={() => removeItem(setEducation, index)}
                                >
                                    <Trash2 size={15} />
                                    Удалить
                                </button>

                            </div>
                        ))}

                    </section>

                    <p className="resume-hint">
                        Для публикации заполните желаемую роль и раздел «О себе». Резюме видят только владельцы проектов, на вакансии которых вы откликаетесь.
                    </p>

                    <div className="resume-actions">

                        {status === "PUBLISHED" ? (
                            <button
                                type="button"
                                className="resume-secondary-button"
                                onClick={handleUnpublish}
                                disabled={saving}
                            >
                                Снять с публикации
                            </button>
                        ) : (
                            <button
                                type="button"
                                className="resume-primary-button"
                                onClick={handlePublish}
                                disabled={saving}
                            >
                                Опубликовать
                            </button>
                        )}

                        <div className="resume-actions-right">

                            <button
                                type="button"
                                className="resume-danger-button"
                                onClick={handleDelete}
                                disabled={saving || (!status && !form.desiredRole && !form.summary)}
                            >
                                Удалить резюме
                            </button>

                            <button
                                type="submit"
                                className="resume-save-button"
                                disabled={saving}
                            >
                                {saving ? "Сохраняем..." : "Сохранить"}
                            </button>

                        </div>

                    </div>

                </form>

            </div>

        </Layout>

    );

}
