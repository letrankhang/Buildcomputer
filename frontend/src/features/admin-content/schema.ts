import { z } from "zod";
import { textField, wholeNumberField } from "@/lib/fields";
import { fromLocalInput } from "@/lib/format";

const MAX_BYTES = 5 * 1024 * 1024;

const imageField = z
  .custom<FileList | undefined>()
  .transform((files) => files?.[0])
  .refine((file) => !file || file.size <= MAX_BYTES, "Ảnh lớn hơn 5 MB");

const time = z.string().transform((value) => (value ? fromLocalInput(value) : undefined));

export const articleSchema = z.object({
  title: textField("Nhập tiêu đề", 200),
  summary: textField("Nhập tóm tắt", 300),
  published: z.boolean(),
  image: imageField,
});

export const bannerSchema = z
  .object({
    title: textField("Nhập tên banner", 150),
    link: z
      .string()
      .trim()
      .max(300, "Tối đa 300 ký tự")
      .regex(/^\/(?![/\\])\S*$/, "Đường dẫn bắt đầu bằng / và thuộc website này"),
    position: wholeNumberField(0, 1000),
    active: z.boolean(),
    startsAt: time,
    endsAt: time,
    image: imageField,
  })
  .refine(({ startsAt, endsAt }) => !startsAt || !endsAt || endsAt > startsAt, {
    path: ["endsAt"],
    message: "Kết thúc phải sau bắt đầu",
  });
