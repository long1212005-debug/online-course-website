import { Link, useNavigate } from "react-router-dom";
import { useEffect, useRef, useState } from "react";
import { FiBookOpen, FiChevronDown } from "react-icons/fi";
import { useAuth } from "../context/AuthContext";
import axiosClient from "../api/axiosClient";

function AccountMenu({ user, logout }) {
  const navigate = useNavigate();
  const menu = useRef(null);
  const [profile, setProfile] = useState(null);
  const [balance, setBalance] = useState(null);
  const teacher = user.roles?.includes("ROLE_TEACHER");
  const admin = user.roles?.includes("ROLE_ADMIN");

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    axiosClient.get(`/users/${user.id}`, options).then(({ data }) => setProfile(data.data || data)).catch(() => {});
    if (teacher) axiosClient.get("/wallet/me", { ...options, params: { userId: user.id } })
      .then(({ data }) => setBalance((data.data || data).balance)).catch(() => {});
    return () => controller.abort();
  }, [user.id, teacher]);

  return <details className="account-menu" ref={menu}
    onBlur={(e) => { if (!e.currentTarget.contains(e.relatedTarget)) menu.current.open = false; }}
    onKeyDown={(e) => { if (e.key === "Escape") { menu.current.open = false; menu.current.querySelector("summary").focus(); } }}>
    <summary>{profile?.avatar && <img alt="" src={profile.avatar} />}<span>{profile?.fullName || user.fullName || user.email}</span><FiChevronDown /></summary>
    <div className="account-links" onClick={() => { menu.current.open = false; }}>
      <Link to="/my-courses">Khóa học của tôi</Link>
      {admin && <Link to="/admin">Trang quản trị</Link>}
      {teacher && <><Link to="/teacher/dashboard">Quản lý khóa học</Link><Link to="/teacher/wallet">Ví giảng viên{balance != null && ` · ${Number(balance).toLocaleString("vi-VN")} ₫`}</Link></>}
      {!teacher && !admin && <Link to="/become-teacher">Trở thành giảng viên</Link>}
      <button onClick={() => { logout(); navigate("/login"); }}>Đăng xuất</button>
    </div>
  </details>;
}

export default function Navbar() {
  const { user, logout } = useAuth();
  return <header className="site-header"><nav className="site-nav" aria-label="Điều hướng chính">
    <Link className="wordmark" to="/"><FiBookOpen aria-hidden="true" />English Course</Link>
    <Link className="catalog-nav" to="/courses">Khóa học</Link>
    <div className="nav-account">{user
      ? <AccountMenu key={user.id} user={user} logout={logout} />
      : <><Link to="/login">Đăng nhập</Link><Link className="ink-button" to="/signup">Đăng ký</Link></>}</div>
  </nav></header>;
}
