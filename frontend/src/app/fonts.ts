import { Be_Vietnam_Pro, Saira_Semi_Condensed } from "next/font/google";

const body = Be_Vietnam_Pro({
  subsets: ["vietnamese", "latin"],
  weight: ["400", "500", "600"],
  variable: "--font-body",
  display: "swap",
});

const heading = Saira_Semi_Condensed({
  subsets: ["vietnamese", "latin"],
  weight: "600",
  variable: "--font-heading",
  display: "swap",
});

export const fonts = `${body.variable} ${heading.variable}`;
