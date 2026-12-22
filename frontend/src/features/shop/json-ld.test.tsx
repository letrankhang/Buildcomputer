import { render } from "@testing-library/react";
import { expect, it } from "vitest";
import { JsonLd } from "./json-ld";

it("a product name cannot leave the script, and the data stays the same", () => {
  const data = { name: `A</script><script>alert("1")</script> & 'B'` };
  const text = render(<JsonLd data={data} />).container.querySelector("script")?.textContent ?? "";
  expect(text).not.toContain("<");
  expect(JSON.parse(text)).toEqual(data);
});
