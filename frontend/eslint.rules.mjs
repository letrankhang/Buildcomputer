const ALLOWED_COMMENT = /^ (Why: \S.{0,109}|eslint-|@ts-expect-error |@vitest-environment )/;

const whyComments = {
  meta: {
    type: "suggestion",
    schema: [],
    messages: {
      comment:
        "Only one-line comments of the form '// Why: <reason>' (at most 110 characters) are allowed. FIX: delete this comment, or keep only a reason the code cannot show. Do not change the code around it.",
    },
  },
  create(context) {
    return {
      Program() {
        let previousLine = -1;
        for (const comment of context.sourceCode.getAllComments()) {
          const line = comment.loc.start.line;
          const allowed =
            comment.type === "Line" &&
            ALLOWED_COMMENT.test(comment.value) &&
            line !== previousLine + 1;
          if (!allowed) {
            context.report({ loc: comment.loc, messageId: "comment" });
          }
          previousLine = line;
        }
      },
    };
  },
};

const serverFetchInPages = {
  meta: {
    type: "problem",
    schema: [],
    messages: {
      client:
        "This Server Component imports the browser API client. FIX: import serverFetch from '@/lib/server-api' on this line. Do not add \"use client\" to the page.",
    },
  },
  create(context) {
    const isClient = context.sourceCode.ast.body.some((node) => node.directive === "use client");
    return {
      ImportDeclaration(node) {
        if (!isClient && node.source.value === "@/lib/http") {
          context.report({ node, messageId: "client" });
        }
      },
    };
  },
};

const STORAGE =
  "Tokens and customer data must stay in memory. FIX: keep this value in useSession or component state. Do not change src/lib/session.ts.";

export const projectRules = [
  {
    plugins: {
      project: { rules: { "why-comments": whyComments, "server-fetch": serverFetchInPages } },
    },
    linterOptions: { reportUnusedDisableDirectives: "error" },
    rules: { "project/why-comments": "error" },
  },
  {
    files: ["src/app/**/*.tsx"],
    rules: { "project/server-fetch": "error" },
  },
  {
    files: ["src/**/*.{ts,tsx}"],
    ignores: ["src/**/*.test.{ts,tsx}"],
    rules: {
      "no-restricted-globals": [
        "error",
        { name: "localStorage", message: STORAGE },
        { name: "sessionStorage", message: STORAGE },
      ],
      "no-restricted-properties": [
        "error",
        { object: "window", property: "localStorage", message: STORAGE },
        { object: "window", property: "sessionStorage", message: STORAGE },
      ],
      "no-restricted-syntax": [
        "error",
        {
          selector:
            "JSXOpeningElement[name.name='form']:not(:has(JSXAttribute[name.name='method']))",
          message:
            'Without a method, a form sent before the page is ready puts its fields in the address. FIX: add method="post" to this <form>, or method="get" when it is a search. Do not change onSubmit.',
        },
        {
          selector: "CallExpression[callee.name='persist']",
          message:
            "Zustand stores must not be persisted. FIX: remove only the persist() wrapper here.",
        },
      ],
      "no-restricted-imports": [
        "error",
        {
          paths: [
            {
              name: "axios",
              message:
                "Only src/lib may use axios. FIX: import { http } from '@/lib/http' on this line; its errors are already ApiError.",
            },
          ],
        },
      ],
    },
  },
  {
    files: ["src/lib/{http,session,axios-error}.ts"],
    rules: { "no-restricted-imports": "off" },
  },
];
