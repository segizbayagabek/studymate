import { useState } from "react";
import FieldError from "../common/FieldError.jsx";
import { createTask, deleteTask, updateTask } from "../../api.js";
import { t } from "../../i18n.js";

export default function TaskList({ userId, course, tasks, onChange }) {
  const [title, setTitle] = useState("");
  const [error, setError] = useState("");

  function add(e) {
    e.preventDefault();
    const clean = title.trim();
    if (!clean) return;
    setError("");
    createTask(userId, course.id, { title: clean })
      .then((task) => {
        onChange([...tasks, task]);
        setTitle("");
      })
      .catch((e) => setError(e.message));
  }

  function toggle(task) {
    const status = task.status === "DONE" ? "TODO" : "DONE";
    updateTask(userId, course.id, task.id, { title: task.title, description: task.description, status })
      .then((saved) => onChange(tasks.map((item) => (item.id === saved.id ? saved : item))))
      .catch((e) => setError(e.message));
  }

  function remove(task) {
    deleteTask(userId, course.id, task.id)
      .then(() => onChange(tasks.filter((item) => item.id !== task.id)))
      .catch((e) => setError(e.message));
  }

  const done = tasks.filter((task) => task.status === "DONE").length;

  return (
    <section className="flex flex-col gap-3">
      <div className="flex items-baseline justify-between gap-4">
        <h2 className="text-[20px] font-semibold">{course.name}</h2>
        {tasks.length > 0 && (
          <span className="text-[13px] font-semibold text-muted">
            {t("tasks.progress", { done, count: tasks.length })}
          </span>
        )}
      </div>

      {tasks.length === 0 && <p className="text-sm font-medium text-muted">{t("tasks.empty")}</p>}

      <ul className="flex flex-col divide-y divide-navy/10 rounded-2xl border border-navy/10">
        {tasks.map((task) => (
          <li key={task.id} className="group flex items-start gap-3 px-4 py-3">
            <input
              type="checkbox"
              checked={task.status === "DONE"}
              onChange={() => toggle(task)}
              aria-label={task.title}
              className="mt-1 size-4 shrink-0 accent-[var(--color-sage)]"
            />
            <div className="min-w-0 flex-1">
              <p className={"text-sm font-semibold break-words " + (task.status === "DONE" ? "text-muted line-through" : "")}>
                {task.title}
              </p>
              {task.description && (
                <p className="mt-0.5 text-[13px] leading-relaxed whitespace-pre-line text-ink">{task.description}</p>
              )}
            </div>
            <button
              onClick={() => remove(task)}
              aria-label={t("tasks.deleteTask", { title: task.title })}
              className="rounded-lg px-2 text-muted opacity-60 hover:text-clay group-hover:opacity-100"
            >
              ×
            </button>
          </li>
        ))}
        <li className="px-4 py-3">
          <form onSubmit={add} className="flex gap-2">
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              maxLength={255}
              placeholder={t("tasks.newTask")}
              aria-label={t("tasks.newTask")}
              className="min-w-0 flex-1 rounded-xl border border-navy/15 bg-paper px-3 py-2 text-sm"
            />
            <button className="rounded-xl border border-navy/20 px-4 text-sm font-bold hover:bg-warm">{t("tasks.add")}</button>
          </form>
        </li>
      </ul>
      <FieldError text={error} />
    </section>
  );
}
