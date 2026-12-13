import { useState } from "react";
import { AuthContext } from "./AuthContext";

export const AuthProvider = ({ children }) => {
  // Khởi tạo state user ban đầu từ localStorage để giữ phiên đăng nhập khi F5 reload trang
  const [user, setUser] = useState(() => {
    try {
      const savedUser = localStorage.getItem("user");
      return savedUser ? JSON.parse(savedUser) : null;
    } catch (e) {
      console.error("Không thể đọc thông tin người dùng từ localStorage:", e);
      return null;
    }
  });

  /**
   * Lưu thông tin đăng nhập thành công vào state và localStorage
   *
   * @param {object} userData Dữ liệu trả về từ backend API đăng nhập (chứa token, email, roles...)
   */
  const login = (userData) => {
    setUser(userData);
    localStorage.setItem("user", JSON.stringify(userData));
    if (userData.token) {
      localStorage.setItem("token", userData.token);
    }
  };

  /**
   * Đăng xuất người dùng: Xóa sạch dữ liệu phiên khỏi state và localStorage
   */
  const logout = () => {
    setUser(null);
    localStorage.removeItem("user");
    localStorage.removeItem("token");
  };

  return (
    <AuthContext.Provider value={{ user, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
};
