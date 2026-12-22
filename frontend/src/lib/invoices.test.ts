import { expect, it } from "vitest";
import { invoiceFileName } from "./invoices";

it("makes a file name from any invoice number", () => {
  expect(invoiceFileName("1C30/TAA 0001")).toBe("hoa-don-1C30-TAA-0001.pdf");
});
