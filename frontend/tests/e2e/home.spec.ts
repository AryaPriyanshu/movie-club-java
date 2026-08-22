import { expect, test, type Page } from "@playwright/test";

const moviePage = {
  page: 1,
  totalPages: 1,
  totalResults: 1,
  movies: [{
    tmdbId: 27205,
    title: "Inception",
    overview: "A skilled thief enters dreams to steal secrets.",
    posterUrl: null,
    backdropUrl: null,
    releaseDate: "2010-07-15",
    tmdbRating: 8.4,
    tmdbVoteCount: 36000,
    popularity: 100,
  }],
};

async function mockHomeApi(page: Page) {
  let loggedIn = false;
  const loginRequests: Array<{ authorization?: string; identifier?: string }> = [];

  await page.route("**/backend/api/v1/**", async route => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;

    if (path.startsWith("/backend/api/v1/catalog/")) {
      await route.fulfill({ json: moviePage });
      return;
    }
    if (path === "/backend/api/v1/auth/login") {
      const body = request.postDataJSON() as { identifier?: string };
      loginRequests.push({ authorization: request.headers().authorization, identifier: body.identifier });
      loggedIn = true;
      await route.fulfill({
        status: 200,
        headers: { "Set-Cookie": "movieclub_session=signed-test-cookie; Path=/; HttpOnly; SameSite=Strict" },
        json: { id: 7, username: "movie-fan", email: "fan@example.test", emailVerified: true, accessToken: null },
      });
      return;
    }
    if (path === "/backend/api/v1/me") {
      if (!loggedIn) {
        await route.fulfill({ status: 401, json: { message: "Unauthorized" } });
      } else {
        await route.fulfill({ json: { id: 7, username: "movie-fan", email: "fan@example.test", emailVerified: true } });
      }
      return;
    }
    if (path === "/backend/api/v1/me/watchlist") {
      await route.fulfill({ json: [] });
      return;
    }
    if (path.startsWith("/backend/api/v1/notifications")) {
      await route.fulfill(loggedIn
        ? { json: path.endsWith("unread-count") ? { count: 0 } : [] }
        : { status: 401, json: { message: "Unauthorized" } });
      return;
    }
    await route.fulfill({ status: 404, json: { message: `Unhandled test route: ${path}` } });
  });

  return loginRequests;
}

test("login accepts a username and never exposes the session token to JavaScript", async ({ page, context }) => {
  const loginRequests = await mockHomeApi(page);
  await page.goto("/");

  await expect(page.getByRole("heading", { name: "Inception", level: 1 })).toBeVisible();
  await page.getByRole("button", { name: "Log in" }).click();
  await page.getByLabel("Username or email").fill("movie-fan");
  await page.getByLabel("Password").fill("correct-password");
  await page.locator(".authModal").getByRole("button", { name: "Log in", exact: true }).click();

  await expect(page.getByRole("button", { name: "Open account menu" })).toBeVisible();
  expect(loginRequests).toEqual([{ authorization: undefined, identifier: "movie-fan" }]);
  expect(await page.evaluate(() => localStorage.getItem("movieclub-token"))).toBeNull();
  expect(await page.evaluate(() => document.cookie)).not.toContain("movieclub_session");
  const cookies = await context.cookies();
  expect(cookies.find(cookie => cookie.name === "movieclub_session")?.httpOnly).toBe(true);
});

test("the public home page fits the active desktop or mobile viewport", async ({ page }) => {
  await mockHomeApi(page);
  await page.goto("/");

  await expect(page.getByRole("button", { name: "Movie Club home" })).toBeVisible();
  await expect(page.getByText("Popular right now")).toBeVisible();
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(1);
});
