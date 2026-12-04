import { useState } from "react";
import FieldError from "../common/FieldError.jsx";
import { t } from "../../i18n.js";

export default function CourseList({ courses, selectedId, onSelect, onAdd, onDelete }) {
  const [name, setName] = useState("");
  const [error, setError] = useState("");

  function add(e) {
    e.preventDefault();
    const clean = name.trim();
    if (!clean) return;
    setError("");
    onAdd(clean)
      .then(() => setName(""))
      .catch((e) => setError(e.message));
  }

  function remove(course) {
    if (!window.confirm(t("tasks.deleteCourseConfirm", { name: course.name }))) return;
    onDelete(course.id).catch((e) => setError(e.message));
  }

  return (
    <aside className="flex flex-col gap-3">
      <h2 className="text-[13px] font-bold uppercase tracking-wider text-muted">{t("tasks.courses")}</h2>

      <ul className="flex flex-col gap-1">
        {courses.map((course) => (
          <li key={course.id} className="group flex items-center gap-1">
            <button
              onClick={() => onSelect(course.id)}
              aria-current={course.id === selectedId ? "true" : undefined}
              className={
                "min-w-0 flex-1 truncate rounded-xl px-3.5 py-2.5 text-left text-sm font-semibold " +
                (course.id === selectedId ? "bg-navy text-white" : "hover:bg-warm")
              }
            >
              {course.name}
            </button>
            <button
              onClick={() => remove(course)}
              aria-label={t("tasks.deleteCourse", { name: course.name })}
              className="rounded-lg px-2 py-1 text-muted opacity-60 hover:text-clay group-hover:opacity-100"
            >
              ×
            </button>
          </li>
        ))}
      </ul>

      <form onSubmit={add} className="flex gap-2">
        <input
          value={name}
          onChange={(e) => setName(e.target.value)}
          maxLength={255}
          placeholder={t("tasks.newCourse")}
          aria-label={t("tasks.newCourse")}
          className="min-w-0 flex-1 rounded-xl border border-navy/15 bg-paper px-3 py-2 text-sm"
        />
        <button className="rounded-xl bg-navy px-3 text-sm font-bold text-white hover:bg-navy-dark">+</button>
      </form>
      <FieldError text={error} />
    </aside>
  );
}
