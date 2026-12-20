export function mediaUrl(path) {
  if (!path) return undefined;
  if (/^https?:\/\//i.test(path)) return path;
  return `${import.meta.env.VITE_API_ORIGIN || ""}/${path.replace(/^\/+/, "")}`;
}
