"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toaster";
import { errorMessage, showApiError } from "@/lib/form-error";
import { type Article, articlesKey, saveArticle, sendImage } from "./api";
import { ImageInput } from "./image-input";
import { RichText } from "./rich-text";
import { articleSchema } from "./schema";

export function ArticleForm({ article }: { article?: Article }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [content, setContent] = useState(article?.content ?? "");
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(articleSchema),
    defaultValues: {
      title: article?.title ?? "",
      summary: article?.summary ?? "",
      published: article?.published ?? false,
      image: undefined,
    },
  });

  const submit = handleSubmit(async ({ image, ...values }) => {
    let saved: Article;
    try {
      saved = await saveArticle(article?.id, { ...values, content });
    } catch (error) {
      showApiError(error, setError, ["title", "summary"]);
      return;
    }
    toast.success("Đã lưu bài viết");
    if (image) {
      try {
        await sendImage(`articles/${saved.id}/cover`, image);
      } catch (error) {
        toast.error(`Chưa lưu được ảnh bìa: ${errorMessage(error)}`);
      }
    }
    await queryClient.invalidateQueries({ queryKey: articlesKey });
    router.push("/admin/bai-viet");
  });

  return (
    <div className="max-w-3xl">
      <Link href="/admin/bai-viet" className="text-sm underline">
        Tất cả bài viết
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">{article ? "Sửa bài viết" : "Viết bài mới"}</h1>
      {article?.published && (
        <Link href={`/tin-tuc/${article.slug}`} className="underline">
          Xem trên website
        </Link>
      )}
      <form method="post" onSubmit={submit} noValidate className="mt-6 flex flex-col gap-4">
        <Input label="Tiêu đề" error={errors.title?.message} {...register("title")} />
        <Textarea
          label="Tóm tắt, hiện trong danh sách và trên Google"
          rows={3}
          error={errors.summary?.message}
          {...register("summary")}
        />
        <RichText label="Nội dung" initial={content} onChange={setContent} />
        {article?.coverUrl && (
          <Image
            src={article.coverUrl}
            alt="Ảnh bìa hiện tại"
            width={400}
            height={225}
            className="aspect-video w-60 rounded-control object-cover"
          />
        )}
        <ImageInput
          label={article?.coverUrl ? "Đổi ảnh bìa" : "Ảnh bìa (không bắt buộc)"}
          error={errors.image?.message}
          {...register("image")}
        />
        <Checkbox label="Đăng lên website" {...register("published")} />
        <FormAlert message={errors.root?.message} />
        <Button type="submit" loading={isSubmitting} className="self-start">
          Lưu bài viết
        </Button>
      </form>
    </div>
  );
}
