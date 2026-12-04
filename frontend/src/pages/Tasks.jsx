import { useEffect, useState } from "react";
import Navbar from "../components/common/Navbar.jsx";
import Label from "../components/common/Label.jsx";
import Loading from "../components/common/Loading.jsx";
import GuestNote from "../components/common/GuestNote.jsx";
import CourseList from "../components/tasks/CourseList.jsx";
import TaskList from "../components/tasks/TaskList.jsx";
import AiBreakdown from "../components/tasks/AiBreakdown.jsx";
import { createCourse, deleteCourse, getCourses, getTasks, getUser } from "../api.js";
import { t } from "../i18n.js";

// A student's own courses, the tasks in each, and the AI helper that turns an assignment into tasks
export default function Tasks() {
  const user = getUser();
  const userId = user ? user.id : null;
  const [courses, setCourses] = useState(null); // null until the server answers
  const [selectedId, setSelectedId] = useState(null);
  // Tasks of one course; while another course's tasks load, the page shows Loading
  const [loaded, setLoaded] = useState({ courseId: null, list: null });
  const tasks = loaded.courseId === selectedId ? loaded.list : null;
  const setTasks = (list) => setLoaded({ courseId: selectedId, list });
  const [error, setError] = useState("");

  useEffect(() => {
    if (!userId) return;
    getCourses(userId)
      .then((list) => {
        setCourses(list);
        if (list.length > 0) setSelectedId(list[0].id);
      })
      .catch((e) => setError(e.message));
  }, [userId]);

  useEffect(() => {
    if (!userId || !selectedId) return;
    getTasks(userId, selectedId)
      .then((list) => setLoaded({ courseId: selectedId, list }))
      .catch((e) => setError(e.message));
  }, [userId, selectedId]);

  function addCourse(name) {
    return createCourse(userId, { name }).then((course) => {
      setCourses([...courses, course]);
      setSelectedId(course.id);
    });
  }

  function removeCourse(courseId) {
    return deleteCourse(userId, courseId).then(() => {
      const left = courses.filter((course) => course.id !== courseId);
      setCourses(left);
      if (selectedId === courseId) {
        setSelectedId(left.length > 0 ? left[0].id : null);
      }
    });
  }

  const selected = courses ? courses.find((course) => course.id === selectedId) : null;

  return (
    <div className="flex min-h-screen flex-col bg-paper">
      <Navbar active="/tasks" />

      <main className="mx-auto flex w-full max-w-5xl flex-col gap-8 px-4 py-8 sm:px-8 sm:py-10">
        <div>
          <Label className="mb-2">{t("tasks.label")}</Label>
          <h1 className="font-serif text-[34px] leading-tight font-medium">{t("tasks.title")}</h1>
          <p className="mt-2 max-w-xl text-sm font-medium leading-relaxed text-muted">{t("tasks.subtitle")}</p>
        </div>

        {error && <p className="text-[13px] font-semibold text-clay">{error}</p>}

        {!user ? (
          <GuestNote>{t("tasks.guest")}</GuestNote>
        ) : !courses ? (
          !error && <Loading />
        ) : (
          <div className="grid gap-8 md:grid-cols-[240px_1fr]">
            <CourseList
              courses={courses}
              selectedId={selectedId}
              onSelect={setSelectedId}
              onAdd={addCourse}
              onDelete={removeCourse}
            />

            {selected ? (
              <div className="flex min-w-0 flex-col gap-8">
                <AiBreakdown
                  userId={userId}
                  course={selected}
                  onAdded={(created) => setTasks([...(tasks || []), ...created])}
                />
                {tasks ? (
                  <TaskList userId={userId} course={selected} tasks={tasks} onChange={setTasks} />
                ) : (
                  <Loading />
                )}
              </div>
            ) : (
              <p className="text-sm font-medium text-muted">{t("tasks.noCourses")}</p>
            )}
          </div>
        )}
      </main>
    </div>
  );
}
