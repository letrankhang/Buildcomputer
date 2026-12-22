import "server-only";

export const siteUrl = (path: string) =>
  new URL(path, process.env.SITE_URL || "http://localhost:3000").toString();
