import { expect, it } from "vitest";
import { describeItem, formatDay, type WarrantyItem } from "./warranty";

const item: WarrantyItem = {
  id: 1,
  orderCode: "DH22222222",
  name: "CPU",
  serial: "SN1",
  quantity: 1,
  soldOn: "2030-01-01",
  warrantyUntil: "2032-01-01",
  returnUntil: "2030-01-16",
  active: true,
  underWarranty: true,
  returnable: true,
};

it("writes days the Vietnamese way", () => {
  expect(formatDay("2032-01-09")).toBe("09/01/2032");
});

it("says until when goods can be repaired or returned", () => {
  expect(describeItem(item)).toBe("Serial SN1, bảo hành đến 01/01/2032, đổi trả đến 16/01/2030");
  expect(describeItem({ ...item, underWarranty: false, returnable: false })).toBe(
    "Serial SN1, hết bảo hành từ 01/01/2032",
  );
  expect(describeItem({ ...item, serial: undefined, quantity: 3, warrantyUntil: undefined })).toBe(
    "Số lượng 3, không có bảo hành, đổi trả đến 16/01/2030",
  );
});
