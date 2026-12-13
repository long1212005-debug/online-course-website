import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import axiosClient from "../api/axiosClient";

const LoginPage = () => {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);

  const { login } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");
    setIsLoading(true);

    try {
      // 1. Gọi API đăng nhập
      // Endpoint này dựa trên AuthController backend của bạn (/auth/login)
      const res = await axiosClient.post("/auth/login", {
        email,
        password,
      });

      // Backend trả về: { token, id, email, roles: ["ROLE_..."], ... }
      const userData = res.data;

      // 2. Lưu thông tin vào Context & LocalStorage
      login(userData);

      // 3. Xử lý chuyển hướng dựa trên Role
      const roles = userData.roles || [];

      if (location.state?.from?.startsWith("/") && !location.state.from.startsWith("//")) {
        navigate(location.state.from, { replace: true });
      } else if (roles.includes("ROLE_ADMIN")) {
        // Nếu là Admin -> Trang quản trị
        navigate("/admin");
      } else if (roles.includes("ROLE_TEACHER")) {
        // Nếu là Giáo viên -> Trang quản lý khóa học
        navigate("/teacher/dashboard");
      } else {
        // Mặc định (Học viên) -> Trang chủ
        navigate("/");
      }
    } catch (err) {
      console.error("Login Error:", err);
      const status = err.response?.status;
      const backendMessage = err.response?.data?.message;
      const message =
        status === 401 || status === 403 || backendMessage === "error"
          ? "Email hoặc mật khẩu không đúng."
          : backendMessage || "Đăng nhập thất bại. Vui lòng thử lại.";
      setError(message);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8 font-sans">
      <div className="max-w-md w-full space-y-8 bg-white p-6 sm:p-9 rounded-lg border">
        {/* Header Form */}
        <div>
          <h2 className="mt-2 text-center text-3xl font-serif font-medium text-gray-900 tracking-tight">
            Đăng nhập
          </h2>
          <p className="mt-2 text-center text-sm text-gray-600">
            Hoặc{" "}
            <Link
              to="/signup" state={{ from: location.state?.from }}
              className="font-medium text-emerald-800 hover:text-purple-500 transition"
            >
              đăng ký tài khoản mới
            </Link>
          </p>
        </div>

        {location.state?.registered && <p role="status" className="rounded border border-green-200 bg-green-50 p-3 text-sm">Đã tạo tài khoản. Bạn có thể đăng nhập ngay.</p>}
        {error && <p role="alert" className="rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">{error}</p>}

        <form className="mt-8 space-y-6" onSubmit={handleLogin}>
          <div className="rounded-md shadow-sm space-y-4">
            <div>
              <label htmlFor="email-address" className="mb-1 block text-sm font-medium">
                Email
              </label>
              <input
                id="email-address"
                name="email"
                type="email"
                autoComplete="email"
                required
                className="appearance-none relative block w-full px-4 py-3 border border-gray-300 placeholder-gray-500 text-gray-900 rounded-lg focus:outline-none focus:ring-2 focus:ring-purple-500 focus:border-purple-500 focus:z-10 sm:text-sm transition"
                placeholder="Địa chỉ Email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>
            <div>
              <label htmlFor="password" className="mb-1 block text-sm font-medium">
                Mật khẩu
              </label>
              <input
                id="password"
                name="password"
                type="password"
                autoComplete="current-password"
                required
                className="appearance-none relative block w-full px-4 py-3 border border-gray-300 placeholder-gray-500 text-gray-900 rounded-lg focus:outline-none focus:ring-2 focus:ring-purple-500 focus:border-purple-500 focus:z-10 sm:text-sm transition"
                placeholder="Mật khẩu"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
          </div>

          <div className="flex items-center justify-between">


            <div className="text-sm">
              <Link
                to="/forgot-password"
                className="font-medium text-emerald-800 hover:text-purple-500 transition"
              >
                Quên mật khẩu?
              </Link>
            </div>
          </div>

          <div>
            <button
              type="submit"
              disabled={isLoading}
              className={`group relative w-full flex justify-center py-3 px-4 border border-transparent text-sm font-bold rounded-lg text-white ${
                isLoading
                  ? "bg-purple-400 cursor-not-allowed"
                  : "bg-emerald-900 hover:bg-emerald-800 focus:ring-2 focus:ring-offset-2 focus:ring-purple-500"
              } transition-all duration-200 ease-in-out transform hover:-translate-y-0.5 shadow-none`}
            >
              {isLoading ? (
                <span className="flex items-center gap-2">
                  <svg
                    className="animate-spin h-5 w-5 text-white"
                    xmlns="http://www.w3.org/2000/svg"
                    fill="none"
                    viewBox="0 0 24 24"
                  >
                    <circle
                      className="opacity-25"
                      cx="12"
                      cy="12"
                      r="10"
                      stroke="currentColor"
                      strokeWidth="4"
                    ></circle>
                    <path
                      className="opacity-75"
                      fill="currentColor"
                      d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"
                    ></path>
                  </svg>
                  Đang xử lý...
                </span>
              ) : (
                "Đăng nhập"
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default LoginPage;
