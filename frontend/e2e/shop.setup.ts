import { test } from "@playwright/test";
import { adminApi } from "./admin-api";

test("the shop accepts bank transfers", async ({ request, baseURL }) => {
  await (await adminApi(request, baseURL)).setBankAccount();
});
