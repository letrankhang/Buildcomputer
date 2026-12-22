const NEXT = "tiep";

export function loginPath(next: string): string {
  return `/dang-nhap?${new URLSearchParams({ [NEXT]: next })}`;
}

// Why: a link to the login page must not be able to send people to another website.
export function nextPath(search: string, origin: string): string {
  const wanted = new URLSearchParams(search).get(NEXT);
  if (!wanted || !URL.canParse(wanted, origin)) {
    return "/";
  }
  const url = new URL(wanted, origin);
  const local = url.origin === origin && !url.pathname.startsWith("//");
  return local ? url.pathname + url.search : "/";
}
