const dateTime = new Intl.DateTimeFormat("vi-VN", {
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  timeZone: "Asia/Ho_Chi_Minh",
});

export const formatDateTime = (iso: string) => dateTime.format(new Date(iso));

const number = new Intl.NumberFormat("vi-VN");

export const formatNumber = (value: number) => number.format(value);
export const formatMoney = (value: number) => `${formatNumber(value)}đ`;

const VIETNAM_OFFSET = 7 * 3_600_000;

export const toLocalInput = (iso: string) =>
  new Date(Date.parse(iso) + VIETNAM_OFFSET).toISOString().slice(0, 16);

export const fromLocalInput = (value: string) =>
  new Date(Date.parse(`${value}Z`) - VIETNAM_OFFSET).toISOString();
