import { useQuery } from "@tanstack/react-query";
import { act, render, screen } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { useSession } from "@/lib/session";
import { Providers } from "./providers";

vi.mock("@/lib/session", async (original) => ({
  ...(await original<typeof import("@/lib/session")>()),
  restoreSession: vi.fn(),
}));

function Orders() {
  const { data } = useQuery({
    queryKey: ["orders"],
    queryFn: async () => `orders of ${useSession.getState().userId}`,
  });
  return <p>{data ?? "empty"}</p>;
}

it("replaces the data on screen when the account changes without a logout", async () => {
  useSession.setState({ status: "authenticated", accessToken: "a", userId: "1" });
  render(
    <Providers>
      <Orders />
    </Providers>,
  );
  await screen.findByText("orders of 1");

  act(() => useSession.setState({ accessToken: "b", userId: "2" }));
  await screen.findByText("orders of 2");
  expect(screen.queryByText("orders of 1")).toBeNull();
});
