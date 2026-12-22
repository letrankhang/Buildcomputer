const ALLOWED_COMMENT = /^ (Why: \S.{0,109}|@vitest-environment )/;
const SWITCHED_OFF = /^\s*(eslint-(disable|enable)|eslint |@ts-(ignore|nocheck|expect-error))/;
const WORKAROUND = /\b(workaround|work around|hack|todo|fixme|temporary|for now)\b/i;

const whyComments = {
  meta: {
    type: "suggestion",
    schema: [],
    messages: {
      comment:
        "Only one-line comments of the form '// Why: <reason>' (at most 110 characters) are allowed. FIX: delete this comment, or keep only a reason the code cannot show. Do not change the code around it.",
      disabled:
        "Checks must not be switched off. FIX: delete this comment and repair the line it hides, as the message of that check says. Do not loosen the rule.",
      workaround:
        "A comment must not excuse a workaround. FIX: repair the cause so that this line needs no explanation, or ask the owner. Do not only reword the comment.",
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
          if (SWITCHED_OFF.test(comment.value)) {
            context.report({ loc: comment.loc, messageId: "disabled" });
          } else if (!allowed) {
            context.report({ loc: comment.loc, messageId: "comment" });
          } else if (WORKAROUND.test(comment.value)) {
            context.report({ loc: comment.loc, messageId: "workaround" });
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

const EFFECT_MESSAGE =
  "Effects belong in hook files. FIX: load data with useQuery, compute values while rendering, and react to clicks in the event handler. Only to connect to something outside React, move this effect into a file named use-<name>.ts. Do not change other components.";

const EFFECTS = [
  "CallExpression[callee.name=/^use(Layout|Insertion)?Effect$/]",
  "CallExpression[callee.object.name='React'][callee.property.name=/^use(Layout|Insertion)?Effect$/]",
].map((selector) => ({ selector, message: EFFECT_MESSAGE }));

const DIALOG =
  "Browser dialogs block the page and cannot be styled. FIX: use Dialog from '@/components/ui/dialog', or toast for a message.";

const SYNTAX = [
  {
    selector: "JSXOpeningElement[name.name='form']:not(:has(JSXAttribute[name.name='method']))",
    message:
      'Without a method, a form sent before the page is ready puts its fields in the address. FIX: add method="post" to this <form>, or method="get" when it is a search. Do not change onSubmit.',
  },
  {
    selector: "CallExpression[callee.name='persist']",
    message: "Zustand stores must not be persisted. FIX: remove only the persist() wrapper here.",
  },
  {
    selector: "JSXAttribute[name.name='dangerouslySetInnerHTML']",
    message:
      "Raw HTML lets others run scripts in the shop. FIX: render this value as JSX text or elements.",
  },
];

export const projectRules = [
  {
    plugins: {
      project: { rules: { "why-comments": whyComments, "server-fetch": serverFetchInPages } },
    },
    linterOptions: { noInlineConfig: true },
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
        { name: "alert", message: DIALOG },
        { name: "confirm", message: DIALOG },
        { name: "prompt", message: DIALOG },
      ],
      "no-restricted-properties": [
        "error",
        { object: "window", property: "localStorage", message: STORAGE },
        { object: "window", property: "sessionStorage", message: STORAGE },
        { object: "window", property: "alert", message: DIALOG },
        { object: "window", property: "confirm", message: DIALOG },
        { object: "window", property: "prompt", message: DIALOG },
      ],
      "no-restricted-syntax": ["error", ...SYNTAX, ...EFFECTS],
      "no-console": "error",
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
  {
    files: ["src/**/use-*.ts"],
    rules: { "no-restricted-syntax": ["error", ...SYNTAX] },
  },
];
