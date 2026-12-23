"use client";

import { type Editor, EditorContent, useEditor, useEditorState } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import { ARTICLE_STYLE } from "@/lib/article-style";
import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";
import { LinkDialog } from "./link-dialog";

type RichTextProps = { label: string; initial: string; onChange: (html: string) => void };

const EXTENSIONS = [
  StarterKit.configure({
    heading: { levels: [2, 3] },
    code: false,
    codeBlock: false,
    link: { openOnClick: false, protocols: ["https", "http", "mailto"] },
  }),
];

const TOOLS = [
  ["Mục lớn", ["heading", { level: 2 }], (editor) => editor.toggleHeading({ level: 2 })],
  ["Mục nhỏ", ["heading", { level: 3 }], (editor) => editor.toggleHeading({ level: 3 })],
  ["Đậm", ["bold"], (editor) => editor.toggleBold()],
  ["Nghiêng", ["italic"], (editor) => editor.toggleItalic()],
  ["Danh sách", ["bulletList"], (editor) => editor.toggleBulletList()],
  ["Đánh số", ["orderedList"], (editor) => editor.toggleOrderedList()],
  ["Trích dẫn", ["blockquote"], (editor) => editor.toggleBlockquote()],
] satisfies [
  string,
  [string, { level: number }?],
  (chain: ReturnType<Editor["chain"]>) => ReturnType<Editor["chain"]>,
][];

export function RichText({ label, initial, onChange }: RichTextProps) {
  const editor = useEditor({
    extensions: EXTENSIONS,
    content: initial,
    immediatelyRender: false,
    editorProps: {
      attributes: {
        role: "textbox",
        "aria-multiline": "true",
        "aria-label": label,
        class: cn(ARTICLE_STYLE, "min-h-64 p-3"),
      },
    },
    onUpdate: ({ editor: changed }) => onChange(changed.getHTML()),
  });
  return (
    <div className="flex flex-col gap-1.5">
      <span aria-hidden className="text-sm font-medium">
        {label}
      </span>
      <div className="rounded-control border border-line-strong bg-surface">
        {editor && <Toolbar editor={editor} />}
        <EditorContent editor={editor} />
      </div>
    </div>
  );
}

function Toolbar({ editor }: { editor: Editor }) {
  const { active, href } = useEditorState({
    editor,
    selector: ({ editor: current }) => ({
      active: TOOLS.map(([, [name, options]]) => current.isActive(name, options)),
      href: String(current.getAttributes("link").href ?? ""),
    }),
  });
  return (
    <div
      role="group"
      aria-label="Định dạng"
      className="flex flex-wrap gap-1 border-b border-line p-1"
    >
      {TOOLS.map(([name, , run], index) => (
        <Button
          key={name}
          size="sm"
          variant="ghost"
          aria-pressed={active[index]}
          className={active[index] ? "bg-surface-muted underline" : undefined}
          // Why: the editor gets the focus back a frame late and loses letters typed right away.
          onMouseDown={(event) => event.preventDefault()}
          onClick={() => run(editor.chain().focus()).run()}
        >
          {name}
        </Button>
      ))}
      <LinkDialog
        href={href}
        onSave={(url) => {
          const chain = editor.chain().focus().extendMarkRange("link");
          (url ? chain.setLink({ href: url }) : chain.unsetLink()).run();
        }}
      />
    </div>
  );
}
