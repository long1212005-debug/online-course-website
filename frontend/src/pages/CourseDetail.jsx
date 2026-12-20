import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import axiosClient from "../api/axiosClient";
import { mediaUrl } from "../api/media";
import { useAuth } from "../context/AuthContext";

function CourseView({ id, user }) {
  const navigate = useNavigate();
  const [course, setCourse] = useState(null);
  const [sections, setSections] = useState(null);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [enrolled, setEnrolled] = useState(user ? null : false);
  const [busy, setBusy] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([
      axiosClient.get(`/courses/${id}`, options),
      axiosClient.get(`/courses/${id}/syllabus`, options),
      user ? axiosClient.get("/enrollments/my-courses", options) : null,
    ]).then(([detail, outline, library]) => {
      setCourse(detail.data);
      setSections(outline.data);
      const items = library?.data?.data || library?.data || [];
      setEnrolled(items.some((entry) => String(entry.courseId) === id));
    }).catch((failure) => {
      if (!controller.signal.aborted) setError(failure.response?.status === 404 ? "Không tìm thấy khóa học này." : "Chưa tải được thông tin khóa học.");
    });
    return () => controller.abort();
  }, [id, user, attempt]);

  async function enroll() {
    if (!user) { navigate("/login", { state: { from: `/course/${id}` } }); return; }
    setBusy(true);
    setActionError("");
    try {
      if (Number(course.price) === 0) {
        await axiosClient.post("/enrollments", { courseId: course.id });
        navigate(`/learn/${id}`);
      } else {
        const { data } = await axiosClient.get("/payments/create_payment", { params: { courseId: course.id } });
        if (!data.url) throw new Error("missing payment URL");
        window.location.assign(data.url);
      }
    } catch (failure) {
      setActionError(failure.response?.status === 503 ? "Cổng thanh toán hiện chưa sẵn sàng. Vui lòng quay lại sau." : "Chưa thể ghi danh. Vui lòng thử lại.");
    } finally { setBusy(false); }
  }

  if (error) return <div className="catalog-shell catalog-state" role="alert"><p>{error}</p><button onClick={() => { setError(""); setAttempt(attempt + 1); }}>Thử lại</button><Link to="/courses">Về danh mục</Link></div>;
  if (!course) return <p className="catalog-shell" role="status">Đang tải khóa học…</p>;
  return <article className="catalog-shell">
    <Link className="text-sm underline" to="/courses">Danh mục khóa học</Link>
    <div className="mt-6 grid gap-8 lg:grid-cols-[2fr_1fr]">
      <div>
        <h1 className="font-serif text-4xl text-emerald-950">{course.title}</h1>
        <p className="mt-3 text-sm text-gray-600">Giảng viên · {course.teacherName || course.teacherEmail}</p>
        <p className="my-6 whitespace-pre-line">{course.description}</p>
        <h2 className="font-serif text-2xl border-t pt-6">Nội dung khóa học</h2>
        {sections.length ? sections.map((section) => <details key={section.id} className="border-b py-3">
          <summary className="cursor-pointer font-medium">{section.title} · {section.lessons.length} bài</summary>
          <ul className="pl-6 mt-2 list-disc">{section.lessons.map((lesson) => <li key={`${lesson.type}-${lesson.id}`}>{lesson.title}</li>)}</ul>
        </details>) : <p className="mt-4 text-gray-600">Giảng viên chưa thêm bài học.</p>}
      </div>
      <aside className="self-start rounded border bg-white p-6">
        {course.imageUrl && <img className="mb-5 aspect-video w-full object-cover rounded" src={mediaUrl(course.imageUrl)} alt="" />}
        <p className="text-sm text-gray-600">Học phí</p>
        <p className="mb-4 text-2xl font-semibold">{Number(course.price) === 0 ? "Miễn phí" : new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(course.price)}</p>
        {enrolled ? <Link className="ink-button" to={`/learn/${id}`}>Vào học</Link>
          : <button className="ink-button" onClick={enroll} disabled={busy || enrolled === null}>{busy ? "Đang xử lý…" : Number(course.price) === 0 ? "Ghi danh miễn phí" : "Thanh toán qua VNPay"}</button>}
        {actionError && <p className="mt-3 text-sm text-red-700" role="alert">{actionError}</p>}
      </aside>
    </div>
  </article>;
}

export default function CourseDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  return <CourseView key={`${id}-${user?.id || "guest"}`} id={id} user={user} />;
}
