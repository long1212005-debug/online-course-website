import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import SignupPage from "./SignupPage";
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

describe("SignupPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.spyOn(window, "alert").mockImplementation(() => {});
  });

  const fillForm = ({ password = "password123", confirmPassword = "password123" } = {}) => {
    fireEvent.change(screen.getByPlaceholderText("Nguyễn Văn A"), {
      target: { value: "Tran Thi B" },
    });
    fireEvent.change(screen.getByPlaceholderText("email@example.com"), {
      target: { value: "b@test.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("0912345678"), {
      target: { value: "0912345678" },
    });
    fireEvent.change(screen.getByPlaceholderText("••••••••"), {
      target: { value: password },
    });
    fireEvent.change(screen.getByPlaceholderText("Nhập lại mật khẩu"), {
      target: { value: confirmPassword },
    });
  };

  it("shows validation error when passwords do not match", async () => {
    render(
      <MemoryRouter>
        <SignupPage />
      </MemoryRouter>
    );

    fillForm({ password: "password1", confirmPassword: "password2" });
    fireEvent.click(screen.getByRole("button", { name: "Đăng ký Học viên" }));

    expect(
      await screen.findByText("Mật khẩu xác nhận không khớp.")
    ).toBeInTheDocument();
    expect(axiosClient.post).not.toHaveBeenCalled();
  });

  it("shows validation error when password is shorter than 6 characters", async () => {
    render(
      <MemoryRouter>
        <SignupPage />
      </MemoryRouter>
    );

    fillForm({ password: "123", confirmPassword: "123" });
    fireEvent.click(screen.getByRole("button", { name: "Đăng ký Học viên" }));

    expect(
      await screen.findByText("Mật khẩu phải có ít nhất 6 ký tự.")
    ).toBeInTheDocument();
    expect(axiosClient.post).not.toHaveBeenCalled();
  });

  it("submits to teacher endpoint when teacher tab is selected", async () => {
    axiosClient.post.mockResolvedValueOnce({ data: { id: 1 } });

    render(
      <MemoryRouter>
        <SignupPage />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole("button", { name: "Giáo viên" }));
    fillForm();
    fireEvent.click(screen.getByRole("button", { name: "Đăng ký làm Giáo viên" }));

    await waitFor(() => {
      expect(axiosClient.post).toHaveBeenCalledWith(
        "/auth/register/teacher",
        expect.objectContaining({
          fullName: "Tran Thi B",
          email: "b@test.com",
          password: "password123",
        })
      );
      expect(mockNavigate).toHaveBeenCalledWith(
        "/login",
        expect.objectContaining({ state: expect.objectContaining({ registered: true }) })
      );
    });
  });
});
