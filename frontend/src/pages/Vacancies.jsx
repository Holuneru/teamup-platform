import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Search } from "lucide-react";

import Layout from "../components/Layout";
import api from "../api/axios";

import "./vacancies.css";

const FORMAT_LABELS = {
    ONLINE: "Онлайн",
    OFFLINE: "Оффлайн",
    BOTH: "Онлайн и оффлайн"
};

const FORMATS = ["ONLINE", "OFFLINE", "BOTH"];

export default function Vacancies() {

    const navigate = useNavigate();

    const [vacancies, setVacancies] = useState([]);
    const [skills, setSkills] = useState([]);
    const [search, setSearch] = useState("");
    const [skill, setSkill] = useState("");
    const [format, setFormat] = useState("");
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(false);
    const [reloadToken, setReloadToken] = useState(0);

    useEffect(() => {

        api.get("/skills")
            .then(res => setSkills(res.data ?? []))
            .catch(err => console.error(
                "Ошибка загрузки навыков:",
                err.response?.status,
                err.response?.data ?? err.message
            ));

    }, []);

    useEffect(() => {

        let cancelled = false;

        const timer = window.setTimeout(async () => {

            setLoading(true);
            setError(false);

            try {

                const params = {};
                const query = search.trim();

                if (query) {
                    params.search = query;
                }

                if (skill) {
                    params.skill = skill;
                }

                if (format) {
                    params.format = format;
                }

                const res = await api.get("/vacancies", { params });

                if (!cancelled) {
                    setVacancies(res.data ?? []);
                }

            } catch (err) {

                if (!cancelled) {

                    console.error(
                        "Ошибка загрузки вакансий:",
                        err.response?.status,
                        err.response?.data ?? err.message
                    );
                    setVacancies([]);
                    setError(true);

                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }

            }

        }, search.trim() ? 250 : 0);

        return () => {
            cancelled = true;
            window.clearTimeout(timer);
        };

    }, [search, skill, format, reloadToken]);

    const hasFilters = Boolean(search.trim() || skill || format);

    const resetFilters = () => {
        setSearch("");
        setSkill("");
        setFormat("");
    };

    return (

        <Layout>

            <div className="vacancies-page">

                <header className="vacancies-header">
                    <div>
                        <span className="vacancies-eyebrow">КАТАЛОГ</span>
                        <h1>Вакансии проектов</h1>
                        <p>Открытые роли, на которые команды ищут участников.</p>
                    </div>
                </header>

                <div className="vacancies-filters">
                    <div className="vacancies-search-field">
                        <Search size={16} />
                        <input
                            type="search"
                            placeholder="Поиск по названию или описанию"
                            aria-label="Поиск вакансий"
                            value={search}
                            onChange={event => setSearch(event.target.value)}
                        />
                    </div>
                    <select
                        className="vacancies-select"
                        aria-label="Фильтр по навыку"
                        value={skill}
                        onChange={event => setSkill(event.target.value)}
                    >
                        <option value="">Все навыки</option>
                        {skills.map(item => (
                            <option key={item.id} value={item.name}>
                                {item.name}
                            </option>
                        ))}
                    </select>
                    <div
                        className="vacancies-format-filters"
                        role="group"
                        aria-label="Фильтр по формату участия"
                    >
                        <button
                            type="button"
                            className={`vacancy-filter-chip ${format === "" ? "selected" : ""}`}
                            onClick={() => setFormat("")}
                            aria-pressed={format === ""}
                        >
                            Все форматы
                        </button>
                        {FORMATS.map(item => (
                            <button
                                key={item}
                                type="button"
                                className={`vacancy-filter-chip ${format === item ? "selected" : ""}`}
                                onClick={() => setFormat(item)}
                                aria-pressed={format === item}
                            >
                                {FORMAT_LABELS[item]}
                            </button>
                        ))}
                    </div>
                </div>

                {loading ? (
                    <div className="vacancies-state">
                        Загрузка вакансий...
                    </div>
                ) : error ? (
                    <div className="vacancies-state">
                        <h2>Не удалось загрузить вакансии</h2>
                        <p>Проверьте подключение и попробуйте ещё раз.</p>
                        <button
                            type="button"
                            className="vacancies-retry"
                            onClick={() => setReloadToken(value => value + 1)}
                        >
                            Повторить
                        </button>
                    </div>
                ) : vacancies.length === 0 ? (
                    <div className="vacancies-state">
                        <h2>Вакансии не найдены</h2>
                        <p>
                            {hasFilters
                                ? "Попробуйте изменить запрос или сбросить фильтры."
                                : "Пока нет открытых вакансий."}
                        </p>
                        {hasFilters && (
                            <button
                                type="button"
                                className="vacancies-retry"
                                onClick={resetFilters}
                            >
                                Сбросить фильтры
                            </button>
                        )}
                    </div>
                ) : (
                    <div className="vacancies-grid">
                        {vacancies.map(vacancy => (
                            <article key={vacancy.id} className="vacancy-card">
                                <div className="vacancy-card-top">
                                    <span className="vacancy-format">
                                        {FORMAT_LABELS[vacancy.participationFormat] || "Формат не указан"}
                                    </span>
                                </div>
                                <h2>{vacancy.title}</h2>
                                <p className="vacancy-project">
                                    {vacancy.projectTitle || "Проект"}
                                </p>
                                {vacancy.description && (
                                    <p className="vacancy-card-description">
                                        {vacancy.description}
                                    </p>
                                )}
                                <div className="vacancy-skills">
                                    {(vacancy.skills ?? []).length > 0 ? (
                                        vacancy.skills.map(item => (
                                            <span
                                                key={item.id ?? item.name}
                                                className="vacancy-skill"
                                            >
                                                {item.name}
                                            </span>
                                        ))
                                    ) : (
                                        <span className="vacancy-no-skills">
                                            Навыки не указаны
                                        </span>
                                    )}
                                </div>
                                <button
                                    type="button"
                                    className="vacancy-open-button"
                                    onClick={() => navigate(`/vacancies/${vacancy.id}`)}
                                >
                                    Подробнее
                                </button>
                            </article>
                        ))}
                    </div>
                )}

            </div>

        </Layout>

    );

}
