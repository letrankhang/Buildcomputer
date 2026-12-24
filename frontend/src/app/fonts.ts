import { Inter } from "next/font/google";

const body = Inter({
  subsets: ["vietnamese", "latin"],
  variable: "--font-body",
  display: "swap",
});

export const fonts = body.variable;
