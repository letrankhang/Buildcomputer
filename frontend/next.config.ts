import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  poweredByHeader: false,
  // Why: the repository root AGENTS.md already holds the project rules.
  agentRules: false,
  images: {
    loader: "custom",
    loaderFile: "./src/lib/image-loader.ts",
    deviceSizes: [400, 800, 1600],
    imageSizes: [],
  },
  experimental: { agentUpgrade: false },
  // Why: in Docker, Nginx routes /api; `next dev` has no Nginx in front of it.
  rewrites: async () =>
    process.env.NODE_ENV === "development"
      ? [{ source: "/api/:path*", destination: "http://localhost:8080/api/:path*" }]
      : [],
};

export default nextConfig;
