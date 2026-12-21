import { describe, it, expect, beforeEach, vi } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import { useAuth } from "./AuthContext";
import { AuthProvider } from "./AuthProvider";

const TestConsumer = () => {
  const { user, login, logout } = useAuth();
  return (
    <div>
      <span data-testid="user-email">{user ? user.email : "guest"}</span>
      <button
        onClick={() =>
          login({ id: 1, email: "student@test.com", token: "jwt-tok", roles: ["ROLE_STUDENT"] })
        }
      >
        Login
      </button>
      <button onClick={logout}>Logout</button>
    </div>
  );
};

describe("AuthContext", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it("initializes as null when localStorage is empty", () => {
    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );
    expect(screen.getByTestId("user-email")).toHaveTextContent("guest");
  });

  it("restores saved user from localStorage on mount", () => {
    localStorage.setItem("user", JSON.stringify({ email: "saved@test.com" }));
    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );
    expect(screen.getByTestId("user-email")).toHaveTextContent("saved@test.com");
  });

  it("handles corrupted JSON in localStorage gracefully", () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => {});
    localStorage.setItem("user", "{bad-json");
    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );
    expect(screen.getByTestId("user-email")).toHaveTextContent("guest");
    spy.mockRestore();
  });

  it("login stores user and token, logout clears both", () => {
    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );

    fireEvent.click(screen.getByText("Login"));
    expect(screen.getByTestId("user-email")).toHaveTextContent("student@test.com");
    expect(localStorage.getItem("token")).toBe("jwt-tok");
    expect(JSON.parse(localStorage.getItem("user")).email).toBe("student@test.com");

    fireEvent.click(screen.getByText("Logout"));
    expect(screen.getByTestId("user-email")).toHaveTextContent("guest");
    expect(localStorage.getItem("token")).toBeNull();
    expect(localStorage.getItem("user")).toBeNull();
  });
});
