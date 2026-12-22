const two = (value: number) => String(value).padStart(2, "0");

export function timeLeft(until: string, nowSeconds: number): string {
  const left = Math.floor(Date.parse(until) / 1000) - nowSeconds;
  if (left <= 0) {
    return "Đã kết thúc";
  }
  const days = Math.floor(left / 86_400);
  const clock = [Math.floor(left / 3600) % 24, Math.floor(left / 60) % 60, left % 60]
    .map(two)
    .join(":");
  return `Còn ${days > 0 ? `${days} ngày ` : ""}${clock}`;
}
