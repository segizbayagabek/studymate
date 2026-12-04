import { useState } from "react";
import Label from "../common/Label.jsx";
import FieldError from "../common/FieldError.jsx";
import { breakDownAssignment, createTask, dayLabel } from "../../api.js";
import { t } from "../../i18n.js";

// 45 -> "45 min", 90 -> "1.5 h"
function duration(minutes) {
  if (minutes < 60) return t("tasks.ai.minutes", { count: minutes });
  return t("tasks.ai.hours", { count: Math.round(minutes / 30) / 2 });
}

// "~1.5 h · Tomorrow": time and date are kept in the task text, since tasks have no date field
function planLine(step) {
  const parts = [];
  if (step.estimatedMinutes) parts.push("~" + duration(step.estimatedMinutes));
  if (step.suggestedDate) parts.push(dayLabel(step.suggestedDate));
  return parts.join(" · ");
}

// Paste an assignment -> the AI suggests steps -> the student ticks the ones to keep -> they become tasks
export default function AiBreakdown({ userId, course, onAdded }) {
  const [text, setText] = useState("");
  const [deadline, setDeadline] = useState("");
  const [steps, setSteps] = useState(null);
  const [picked, setPicked] = useState([]);
  const [thinking, setThinking] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  function ask(e) {
    e.preventDefault();
    if (!text.trim()) return;
    setError("");
    setSteps(null);
    setThinking(true);
    breakDownAssignment(userId, course.id, text, deadline)
      .then((answer) => {
        setSteps(answer);
        setPicked(answer.map(() => true));
      })
      .catch((e) => setError(e.message))
      .finally(() => setThinking(false));
  }

  async function save() {
    setSaving(true);
    setError("");
    const created = [];
    try {
      // One by one, so the tasks keep the AI's order
      for (let i = 0; i < steps.length; i++) {
        if (!picked[i]) continue;
        const line = planLine(steps[i]);
        const description = [steps[i].description, line].filter(Boolean).join("\n");
        created.push(await createTask(userId, course.id, { title: steps[i].title, description: description.slice(0, 2000) }));
      }
      setSteps(null);
      setText("");
      setDeadline("");
    } catch (e) {
      setError(e.message);
    } finally {
      if (created.length > 0) onAdded(created);
      setSaving(false);
    }
  }

  const pickedCount = picked.filter(Boolean).length;
  const today = new Date().toLocaleDateString("en-CA"); // YYYY-MM-DD in the browser's time zone

  return (
    <section className="rounded-2xl bg-warm p-5 sm:p-6">
      <Label className="mb-2">{t("tasks.ai.label")}</Label>
      <h2 className="text-[19px] font-semibold">{t("tasks.ai.title")}</h2>
      <p className="mt-1 mb-4 text-[13px] font-medium leading-relaxed text-muted">{t("tasks.ai.hint")}</p>

      <form onSubmit={ask} className="flex flex-col gap-3">
        <textarea
          value={text}
          onChange={(e) => setText(e.target.value)}
          maxLength={8000}
          rows={5}
          placeholder={t("tasks.ai.placeholder")}
          aria-label={t("tasks.ai.placeholder")}
          className="w-full resize-y rounded-xl border border-navy/15 bg-paper px-3.5 py-3 text-sm leading-relaxed"
        />
        <div className="flex flex-wrap items-end gap-3">
          <label className="flex flex-col gap-1 text-[12px] font-semibold text-muted">
            {t("tasks.ai.deadline")}
            <input
              type="date"
              value={deadline}
              min={today}
              onChange={(e) => setDeadline(e.target.value)}
              className="rounded-xl border border-navy/15 bg-paper px-3 py-2 text-sm text-navy"
            />
          </label>
          <button
            disabled={thinking || !text.trim()}
            className="rounded-full bg-navy px-5 py-2.5 text-sm font-bold text-white hover:bg-navy-dark disabled:opacity-50"
          >
            {thinking ? t("tasks.ai.thinking") : t("tasks.ai.go")}
          </button>
        </div>
      </form>

      {thinking && (
        <p role="status" aria-live="polite" className="mt-4 flex items-center gap-3 text-[13px] font-medium text-muted">
          <span className="size-4 animate-spin rounded-full border-2 border-navy/15 border-t-peach-dark motion-reduce:animate-none" aria-hidden="true"></span>
          {t("tasks.ai.wait")}
        </p>
      )}

      <FieldError text={error} />

      {steps && (
        <div className="mt-5 flex flex-col gap-3">
          <p className="text-[13px] font-semibold">{t("tasks.ai.pick")}</p>
          <ol className="flex flex-col gap-2">
            {steps.map((step, i) => (
              <li key={i}>
                <label className="flex cursor-pointer items-start gap-3 rounded-xl bg-paper px-4 py-3">
                  <input
                    type="checkbox"
                    checked={picked[i]}
                    onChange={() => setPicked(picked.map((value, j) => (j === i ? !value : value)))}
                    className="mt-1 size-4 shrink-0 accent-[var(--color-navy)]"
                  />
                  <span className="min-w-0 flex-1">
                    <span className="block text-sm font-semibold break-words">
                      {i + 1}. {step.title}
                    </span>
                    {step.description && <span className="mt-0.5 block text-[13px] leading-relaxed text-ink">{step.description}</span>}
                    {planLine(step) && <span className="mt-1 block text-[12px] font-semibold text-peach-dark">{planLine(step)}</span>}
                  </span>
                </label>
              </li>
            ))}
          </ol>
          <div className="flex flex-wrap gap-2">
            <button
              onClick={save}
              disabled={saving || pickedCount === 0}
              className="rounded-full bg-navy px-5 py-2.5 text-sm font-bold text-white hover:bg-navy-dark disabled:opacity-50"
            >
              {t("tasks.ai.save", { count: pickedCount })}
            </button>
            <button onClick={() => setSteps(null)} className="rounded-full border border-navy/20 px-5 py-2.5 text-sm font-bold hover:bg-paper">
              {t("tasks.ai.discard")}
            </button>
          </div>
          <p className="text-[11.5px] font-medium text-muted">{t("tasks.ai.disclaimer")}</p>
        </div>
      )}
    </section>
  );
}
