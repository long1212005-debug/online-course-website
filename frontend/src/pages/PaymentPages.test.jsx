import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import PaymentSuccess from "./PaymentSuccess";
import PaymentFailed from "./PaymentFailed";

const mockNavigate = vi.fn();

vi.mock("react-router-dom", async () => {
  const actual = await vi.importActual("react-router-dom");
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

describe("PaymentSuccess & PaymentFailed", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("PaymentSuccess auto-redirects to /my-courses?courseId=5 after 3s", () => {
    render(
      <MemoryRouter initialEntries={["/payment-success?courseId=5"]}>
        <PaymentSuccess />
      </MemoryRouter>
    );

    expect(screen.getByText("Thanh toán thành công!")).toBeInTheDocument();
    vi.advanceTimersByTime(3000);
    expect(mockNavigate).toHaveBeenCalledWith("/my-courses?courseId=5");
  });

  it("PaymentSuccess navigates immediately when clicking button", () => {
    render(
      <MemoryRouter initialEntries={["/payment-success"]}>
        <PaymentSuccess />
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole("button", { name: "Về trang khóa học" }));
    expect(mockNavigate).toHaveBeenCalledWith("/my-courses");
  });

  it("PaymentFailed displays VNPay failure message when code=vnpay_failed", () => {
    render(
      <MemoryRouter initialEntries={["/payment-failed?code=vnpay_failed"]}>
        <PaymentFailed />
      </MemoryRouter>
    );

    expect(screen.getByText("Thanh toán thất bại!")).toBeInTheDocument();
    expect(
      screen.getByText(/Giao dịch VNPAY thất bại/i)
    ).toBeInTheDocument();
  });

  it("PaymentFailed displays enrollment failure message when code=enrollment_failed", () => {
    render(
      <MemoryRouter initialEntries={["/payment-failed?code=enrollment_failed"]}>
        <PaymentFailed />
      </MemoryRouter>
    );

    expect(
      screen.getByText(/kích hoạt khóa học gặp lỗi/i)
    ).toBeInTheDocument();
  });
});
