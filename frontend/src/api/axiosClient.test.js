import { describe, it, expect, beforeEach, vi } from "vitest";
import axiosClient from "./axiosClient";

describe("axiosClient interceptors", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  const runRequestInterceptor = (config) => {
    const handler = axiosClient.interceptors.request.handlers[0];
    return handler.fulfilled(config);
  };

  it("attaches Bearer token from localStorage when present", () => {
    localStorage.setItem("token", "abc-123");
    const config = runRequestInterceptor({ url: "/courses", headers: {} });

    expect(config.headers.Authorization).toBe("Bearer abc-123");
  });

  it("does not attach Authorization header when token is absent", () => {
    const config = runRequestInterceptor({ url: "/courses", headers: {} });

    expect(config.headers.Authorization).toBeUndefined();
  });

  it("strips duplicate /api/v1 prefix from request url", () => {
    const config = runRequestInterceptor({
      url: "/api/v1/payments/history",
      headers: {},
    });

    expect(config.url).toBe("/payments/history");
  });

  it("keeps normal relative urls intact", () => {
    const config = runRequestInterceptor({
      url: "/auth/login",
      headers: {},
    });

    expect(config.url).toBe("/auth/login");
  });

  it("rejects errors in response interceptor", async () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => {});
    const handler = axiosClient.interceptors.response.handlers[0];
    const err = {
      response: { status: 401, data: { message: "Unauthorized" } },
      config: { url: "/users/profile" },
    };

    await expect(handler.rejected(err)).rejects.toBe(err);
    expect(spy).toHaveBeenCalled();
    spy.mockRestore();
  });
});
