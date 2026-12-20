import { lazy, Suspense } from "react";
import {
  BrowserRouter,
  Routes,
  Route,
  Outlet,
  Link,
  useLocation,
  Navigate,
} from "react-router-dom";
import { AuthProvider } from "./context/AuthProvider";
import { useAuth } from "./context/AuthContext";
import Navbar from "./components/Navbar";
import HomePage from "./pages/HomePage";
import CourseDetail from "./pages/CourseDetail";
import LoginPage from "./pages/LoginPage";
import ForgotPasswordPage from "./pages/ForgotPasswordPage";
import ResetPasswordPage from "./pages/ResetPasswordPage";

import PaymentSuccess from "./pages/PaymentSuccess";
import PaymentFailed from "./pages/PaymentFailed";
import MyCourses from "./pages/student/MyCourses";
import SignupPage from "./pages/SignupPage";
import BecomeTeacherPage from "./pages/BecomeTeacherPage";

const TeacherDashboard = lazy(() => import("./pages/teacher/TeacherDashboard"));
const EditCoursePage = lazy(() => import("./pages/teacher/EditCoursePage"));
const CourseLearningPage = lazy(() => import("./pages/student/CourseLearningPage"));

const TeacherWallet = lazy(() => import("./pages/teacher/TeacherWallet"));

const AdminLayout = lazy(() => import("./pages/admin/AdminLayout"));
const AdminDashboard = lazy(() => import("./pages/admin/AdminDashboard"));
const AdminCourses = lazy(() => import("./pages/admin/AdminCourses"));
const AdminRevenue = lazy(() => import("./pages/admin/AdminRevenue"));
const AdminUsers = lazy(() => import("./pages/admin/AdminUsers"));
const BannerManager = lazy(() => import("./pages/admin/BannerManager"));

function RequireUser({ role }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (role && !user.roles?.includes(role)) return <Navigate to="/" replace />;
  return <Outlet />;
}

const MainLayout = () => {
  return (
    <div className="min-h-screen flex flex-col bg-[var(--paper)]">
      <Navbar />
      <main className="flex-grow w-full">
        <Outlet />
      </main>
      <footer className="mt-auto border-t bg-white"><div className="footer-inner"><span>English Course</span><Link to="/courses">Danh mục khóa học</Link></div></footer>
    </div>
  );
};

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Suspense fallback={<p className="catalog-shell" role="status">Đang mở trang…</p>}>
        <Routes>

          <Route element={<MainLayout />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/courses" element={<HomePage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />
            <Route path="/signup" element={<SignupPage />} />
            <Route path="/course/:id" element={<CourseDetail />} />

            <Route path="/payment-success" element={<PaymentSuccess />} />
            <Route path="/payment-failed" element={<PaymentFailed />} />

            <Route element={<RequireUser />}>
              <Route path="/my-courses" element={<MyCourses />} />
              <Route path="/become-teacher" element={<BecomeTeacherPage />} />
            </Route>
            <Route element={<RequireUser role="ROLE_TEACHER" />}>

              <Route path="/teacher/dashboard" element={<TeacherDashboard />} />
              <Route
                path="/teacher/course/:id/edit"
                element={<EditCoursePage />}
              />

              <Route path="/teacher/wallet" element={<TeacherWallet />} />
            </Route>
            <Route path="*" element={<section className="catalog-shell"><h1 className="font-serif text-3xl">Không tìm thấy trang</h1><Link className="underline" to="/courses">Về danh mục khóa học</Link></section>} />
          </Route>

          <Route element={<RequireUser />}><Route path="/learn/:id" element={<CourseLearningPage />} /></Route>

          <Route element={<RequireUser role="ROLE_ADMIN" />}>
            <Route path="/admin" element={<AdminLayout />}>
              <Route index element={<Navigate to="dashboard" replace />} />
              <Route path="dashboard" element={<AdminDashboard />} />
              <Route path="courses" element={<AdminCourses />} />
              <Route path="revenue" element={<AdminRevenue />} />
              <Route path="users" element={<AdminUsers />} />
              <Route path="banners" element={<BannerManager />} />
            </Route>
          </Route>
        </Routes>
        </Suspense>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
