"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { textField } from "@/lib/fields";
import { showApiError } from "@/lib/form-error";
import { type Campaign, campaignsKey, saveCampaign } from "./api";

const schema = z.object({
  subject: textField("Nhập tiêu đề", 150),
  content: textField("Nhập nội dung", 10_000),
});

type CampaignFormProps = { campaign?: Campaign; onSaved: () => void };

export function CampaignForm({ campaign, onSaved }: CampaignFormProps) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { subject: campaign?.subject ?? "", content: campaign?.content ?? "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await saveCampaign(campaign?.id, values);
      await queryClient.invalidateQueries({ queryKey: campaignsKey });
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["subject", "content"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tiêu đề email" error={errors.subject?.message} {...register("subject")} />
      <Textarea
        label="Nội dung email"
        rows={10}
        error={errors.content?.message}
        {...register("content")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu email
      </Button>
    </form>
  );
}
