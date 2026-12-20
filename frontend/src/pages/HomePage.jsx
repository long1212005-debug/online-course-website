import { useEffect, useState } from "react";
import { Link, useLocation, useSearchParams } from "react-router-dom";
import { FiArrowRight, FiBookOpen, FiSearch } from "react-icons/fi";
import axiosClient from "../api/axiosClient";
import { mediaUrl } from "../api/media";

const currency = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const fold = (text) => (text || "").normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().replaceAll("đ", "d");

function CourseCard({ course }) {
  const [failed, setFailed] = useState(false);
  return (
    <Link className="course-card" to={`/course/${course.id}`}>
      <div className="course-cover">
        {course.imageUrl && !failed
          ? <img loading="lazy" src={mediaUrl(course.imageUrl)} alt="" onError={() => setFailed(true)} />
          : <FiBookOpen aria-hidden="true" />}
      </div>
      <div className="course-summary">
        <h3>{course.title}</h3>
        <p>{course.teacherName || course.teacherEmail}</p>
        <div className="course-meta"><strong>{Number(course.price) === 0 ? "Miễn phí" : currency.format(course.price)}</strong><span>{course.studentCount || 0} học viên</span></div>
      </div>
    </Link>
  );
}

export default function HomePage() {
  const [courses, setCourses] = useState([]);
  const [status, setStatus] = useState("loading");
  const [attempt, setAttempt] = useState(0);
  const [banner, setBanner] = useState(null);
  const [params, setParams] = useSearchParams();
  const keyword = params.get("search") || "";
  const isHome = useLocation().pathname === "/";
  const matches = courses.filter((course) =>
    fold([course.title, course.teacherName, course.description].join(" ")).includes(fold(keyword.trim()))
  );

  useEffect(() => {
    const controller = new AbortController();
    axiosClient.get("/courses", { signal: controller.signal }).then(({ data }) => {
      if (!Array.isArray(data)) throw new Error("Invalid catalog");
      setCourses(data);
      setStatus("ready");
    }).catch(() => { if (!controller.signal.aborted) setStatus("error"); });
    return () => controller.abort();
  }, [attempt]);

  useEffect(() => {
    const controller = new AbortController();
    axiosClient.get("/banners/active", { signal: controller.signal })
      .then(({ data }) => setBanner(data || null)).catch(() => {});
    return () => controller.abort();
  }, []);

  return (
    <div className="catalog-shell">
      {isHome && <section className="catalog-hero">
        <div>
          <h1>{banner?.title || "Học tiếng Anh theo nhịp của bạn."}</h1>
          <p>{banner?.subtitle || "Tìm lớp phù hợp, xem bài giảng và luyện tập cùng giảng viên ngay tại nhà."}</p>
          <a className="ink-button" href={banner?.buttonLink || "#courses"}>{banner?.buttonText || "Khám phá khóa học"} <FiArrowRight aria-hidden="true" /></a>
        </div>
        <img src={mediaUrl(banner?.imageUrl) || "/london.webp"} alt="" onError={(event) => { event.currentTarget.onerror = null; if (!event.currentTarget.src.endsWith("/london.webp")) event.currentTarget.src = "/london.webp"; }} />
      </section>}
      <section id="courses" className="catalog-section" aria-labelledby="catalog-title">
        <div className="catalog-tools">
          {isHome ? <h2 id="catalog-title">Danh mục khóa học</h2> : <h1 id="catalog-title">Danh mục khóa học</h1>}
          <label className="catalog-search"><FiSearch aria-hidden="true" />
            <input aria-label="Tìm khóa học" type="search" placeholder="Tên khóa học, giảng viên…" value={keyword}
              onChange={(event) => setParams(event.target.value ? { search: event.target.value } : {}, { replace: true, preventScrollReset: true })} />
          </label>
        </div>
        {status === "loading" && <p className="catalog-state" role="status">Đang tải danh mục…</p>}
        {status === "error" && <div className="catalog-state" role="alert"><p>Chưa tải được danh mục khóa học.</p><button onClick={() => { setStatus("loading"); setAttempt(attempt + 1); }}>Thử lại</button></div>}
        {status === "ready" && (matches.length ? <div className="course-grid">{matches.map((course) => <CourseCard key={course.id} course={course} />)}</div>
          : <div className="catalog-state" role="status"><FiBookOpen aria-hidden="true" /><p>{keyword ? "Không tìm thấy khóa học phù hợp." : "Chưa có khóa học được xuất bản."}</p>
            {keyword && <button onClick={() => setParams({})}>Xóa từ khóa</button>}
          </div>)}
      </section>
    </div>
  );
}
