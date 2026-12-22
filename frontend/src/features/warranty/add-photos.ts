import { errorMessage } from "@/lib/form-error";
import { addPhoto } from "./api";

const MAX_BYTES = 5 * 1024 * 1024;

export async function addPhotos(id: number, files: File[]): Promise<string[]> {
  const failed: string[] = [];
  for (const file of files) {
    if (file.size > MAX_BYTES) {
      failed.push(`${file.name}: ảnh lớn hơn 5 MB`);
      continue;
    }
    try {
      await addPhoto(id, file);
    } catch (error) {
      failed.push(`${file.name}: ${errorMessage(error)}`);
    }
  }
  return failed;
}
