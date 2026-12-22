import { createElement, type ReactNode } from "react";
import type { components } from "@/lib/api-types";
import { ARTICLE_STYLE } from "@/lib/article-style";

type ArticleNode = components["schemas"]["ArticleNode"];

const EMPTY = ["br", "hr"];
const TAGS = ["p", "h2", "h3", "strong", "em", "u", "s", "ul", "ol", "li", "blockquote"];
const SAFE_LINK = /^(?:https?:|mailto:|\/(?!\/))/i;

export function ArticleBody({ nodes }: { nodes: ArticleNode[] }) {
  return <div className={ARTICLE_STYLE}>{nodes.map(toElement)}</div>;
}

function toElement({ tag, text, href, children }: ArticleNode, key: number): ReactNode {
  if (tag === "text") {
    return text;
  }
  if (EMPTY.includes(tag)) {
    return createElement(tag, { key });
  }
  const inner = children.map(toElement);
  if (tag === "a" && href && SAFE_LINK.test(href)) {
    return createElement("a", { key, href, rel: "noopener" }, inner);
  }
  return TAGS.includes(tag) ? createElement(tag, { key }, inner) : <span key={key}>{inner}</span>;
}
