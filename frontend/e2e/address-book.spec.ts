import { expect, test } from "@playwright/test";
import * as fc from "fast-check";

type Address = { id: number; recipient: string; isDefault: boolean };

const LIMIT = 20;
const step = fc.oneof(
  {
    weight: 4,
    arbitrary: fc.record({ kind: fc.constant("add" as const), makeDefault: fc.boolean() }),
  },
  {
    weight: 2,
    arbitrary: fc.record({
      kind: fc.constant("edit" as const),
      at: fc.nat(LIMIT),
      makeDefault: fc.boolean(),
    }),
  },
  { weight: 2, arbitrary: fc.record({ kind: fc.constant("remove" as const), at: fc.nat(LIMIT) }) },
);

const shown = (book: Address[]) =>
  [...book].sort((a, b) => Number(b.isDefault) - Number(a.isDefault) || b.id - a.id);

test(
  "any order of changes loses no address, keeps the order and one default",
  { tag: "@tai-khoan" },
  async ({ request }) => {
    test.setTimeout(60_000);
    const login = await request.post("/api/v1/auth/login", {
      data: { email: process.env.ADMIN_EMAIL, password: process.env.ADMIN_PASSWORD },
    });
    expect(login.status()).toBe(200);
    const { accessToken } = (await login.json()) as { accessToken: string };
    const headers = { Authorization: `Bearer ${accessToken}` };
    const url = "/api/v1/me/addresses";
    const read = async () => (await (await request.get(url, { headers })).json()) as Address[];

    let counter = 0;
    const form = (makeDefault: boolean) => ({
      recipient: `Người nhận ${++counter}`,
      phone: "0912345678",
      province: "HUE",
      ward: "Phường Thuận Hóa",
      street: "1 Lê Lợi",
      makeDefault,
    });

    await fc.assert(
      fc.asyncProperty(fc.array(step, { maxLength: 30, size: "max" }), async (steps) => {
        for (const { id } of await read()) {
          await request.delete(`${url}/${id}`, { headers });
        }
        let book: Address[] = [];
        const setDefault = (id: number) => {
          book = book.map((address) => ({ ...address, isDefault: address.id === id }));
        };

        for (const action of steps) {
          if (action.kind === "add") {
            const data = form(action.makeDefault);
            const response = await request.post(url, { headers, data });
            expect(response.status()).toBe(book.length < LIMIT ? 201 : 409);
            if (response.ok()) {
              const { id } = (await response.json()) as Address;
              book.push({ id, recipient: data.recipient, isDefault: false });
              if (action.makeDefault || book.length === 1) {
                setDefault(id);
              }
            }
          } else {
            const target = book[action.at % Math.max(1, book.length)];
            if (!target) {
              continue;
            }
            if (action.kind === "edit") {
              const data = form(action.makeDefault);
              await request.put(`${url}/${target.id}`, { headers, data });
              target.recipient = data.recipient;
              if (action.makeDefault) {
                setDefault(target.id);
              }
            } else {
              await request.delete(`${url}/${target.id}`, { headers });
              book = book.filter(({ id }) => id !== target.id);
              if (target.isDefault && book.length > 0) {
                setDefault(Math.max(...book.map(({ id }) => id)));
              }
            }
          }
          const actual = await read();
          expect(
            actual.map(({ id, recipient, isDefault }) => ({ id, recipient, isDefault })),
          ).toEqual(shown(book));
        }
      }),
      { numRuns: 12 },
    );
  },
);
