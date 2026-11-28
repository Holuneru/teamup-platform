import "./resume-preview.css";

const FORMAT_LABELS = {
    ONLINE: "Онлайн",
    OFFLINE: "Оффлайн",
    BOTH: "Онлайн и оффлайн"
};

const period = (start, end) => {

    if (!start && !end) {
        return null;
    }

    return `${start || "—"} — ${end || "по настоящее время"}`;

};

export default function ResumePreview({ resume }) {

    if (!resume) {
        return null;
    }

    const skills = resume.skills ?? [];
    const experiences = resume.experiences ?? [];
    const projects = resume.projects ?? [];
    const education = resume.education ?? [];

    return (

        <div className="resume-preview">

            {(resume.participationFormat || resume.availability) && (
                <div className="resume-preview-meta">
                    {resume.participationFormat && (
                        <span>{FORMAT_LABELS[resume.participationFormat] || resume.participationFormat}</span>
                    )}
                    {resume.availability && (
                        <span>Доступность: {resume.availability}</span>
                    )}
                </div>
            )}

            {resume.summary && (
                <p className="resume-preview-summary">{resume.summary}</p>
            )}

            {skills.length > 0 && (
                <div className="resume-preview-skills">
                    {skills.map(skill => (
                        <span key={skill.id ?? skill.name}>{skill.name}</span>
                    ))}
                </div>
            )}

            {experiences.length > 0 && (
                <section className="resume-preview-section">
                    <h4>Опыт работы</h4>
                    {experiences.map((item, index) => (
                        <article key={item.id ?? index}>
                            <strong>{item.position}</strong>
                            {item.organization && <span> · {item.organization}</span>}
                            {period(item.startPeriod, item.endPeriod) && (
                                <span className="resume-preview-period">
                                    {period(item.startPeriod, item.endPeriod)}
                                </span>
                            )}
                            {item.description && <p>{item.description}</p>}
                        </article>
                    ))}
                </section>
            )}

            {projects.length > 0 && (
                <section className="resume-preview-section">
                    <h4>Проекты</h4>
                    {projects.map((item, index) => (
                        <article key={item.id ?? index}>
                            <strong>{item.title}</strong>
                            {item.role && <span> · {item.role}</span>}
                            {item.link && (
                                <a href={item.link} target="_blank" rel="noreferrer">
                                    Ссылка
                                </a>
                            )}
                            {item.description && <p>{item.description}</p>}
                        </article>
                    ))}
                </section>
            )}

            {education.length > 0 && (
                <section className="resume-preview-section">
                    <h4>Образование</h4>
                    {education.map((item, index) => (
                        <article key={item.id ?? index}>
                            <strong>{item.institution}</strong>
                            {item.program && <span> · {item.program}</span>}
                            {period(item.startPeriod, item.endPeriod) && (
                                <span className="resume-preview-period">
                                    {period(item.startPeriod, item.endPeriod)}
                                </span>
                            )}
                            {item.description && <p>{item.description}</p>}
                        </article>
                    ))}
                </section>
            )}

            {(resume.githubUrl || resume.portfolioUrl) && (
                <div className="resume-preview-links">
                    {resume.githubUrl && (
                        <a href={resume.githubUrl} target="_blank" rel="noreferrer">GitHub</a>
                    )}
                    {resume.portfolioUrl && (
                        <a href={resume.portfolioUrl} target="_blank" rel="noreferrer">Портфолио</a>
                    )}
                </div>
            )}

        </div>

    );

}
