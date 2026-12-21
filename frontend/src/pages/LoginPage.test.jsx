import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import LoginPage from "./LoginPage";
import { AuthProvider } from "../context/AuthProvider";
import axiosClient from "../api/axiosClient";

const mockNavigate = vi.fn();

vi.mock("react-router-dom", async () => {
  const actual = await vi.importActual("react-router-dom");
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

vi.mock("../api/axiosClient", () => ({
  default: {
    post: vi.fn(),
  },
}));

describe("LoginPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  const renderLogin = () =>
    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

  it("navigates to /admin when logging in as ROLE_ADMIN", async () => {
    axiosClient.post.mockResolvedValueOnce({
      data: { token: "t1", id: 1, email: "admin@test.com", roles: ["ROLE_ADMIN"] },
    });

    renderLogin();
    fireEvent.change(screen.getByPlaceholderText("Địa chỉ Email"), {
      target: { value: "admin@test.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("Mật khẩu"), {
      target: { value: "123456" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith("/admin");
    });
  });

  it("navigates to /teacher/dashboard for ROLE_TEACHER", async () => {
    axiosClient.post.mockResolvedValueOnce({
      data: { token: "t2", id: 2, email: "teacher@test.com", roles: ["ROLE_TEACHER"] },
    });

    renderLogin();
    fireEvent.change(screen.getByPlaceholderText("Địa chỉ Email"), {
      target: { value: "teacher@test.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("Mật khẩu"), {
      target: { value: "123456" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));

    await waitFor(() => {
      expect(mockNavigate).toHaveBeenCalledWith("/teacher/dashboard");
    });
  });

  it("shows error message on 401 unauthorized", async () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => {});
    axiosClient.post.mockRejectedValueOnce({
      response: { status: 401, data: { message: "Bad credentials" } },
    });

    renderLogin();
    fireEvent.change(screen.getByPlaceholderText("Địa chỉ Email"), {
      target: { value: "wrong@test.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("Mật khẩu"), {
      target: { value: "wrong" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }));

    expect(
      await screen.findByText("Email hoặc mật khẩu không đúng.")
    ).toBeInTheDocument();
    spy.mockRestore();
  });
});
