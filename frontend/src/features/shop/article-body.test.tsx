import { render, screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { ArticleBody } from "./article-body";

const text = (value: string) => ({ tag: "text", text: value, children: [] });

it("shows the parts of an article", () => {
  render(
    <ArticleBody
      nodes={[
        { tag: "h2", text: "", children: [text("Tản nhiệt")] },
        {
          tag: "p",
          text: "",
          children: [{ tag: "a", text: "", href: "https://a.example", children: [text("Xem")] }],
        },
      ]}
    />,
  );
  expect(screen.getByRole("heading").textContent).toBe("Tản nhiệt");
  expect(screen.getByRole("link", { name: "Xem" }).getAttribute("href")).toBe("https://a.example");
});

it("keeps only the text of anything it does not know", () => {
  const { container } = render(
    <ArticleBody
      nodes={[
        { tag: "script", text: "", children: [text("a")] },
        { tag: "a", text: "", href: "javascript:alert(1)", children: [text("b")] },
      ]}
    />,
  );
  expect(container.textContent).toBe("ab");
  expect(container.querySelector("script, a")).toBeNull();
});
