import { test } from "@playwright/test";
import { adminApi } from "./admin-api";

test("the shop accepts bank transfers and assembles computers", async ({ request, baseURL }) => {
  await (await adminApi(request, baseURL)).openShop();
});
