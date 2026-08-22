import { expect, test } from "@playwright/test";

test("a scheduled Watch Night replaces the ballot instead of leaving stale votes visible", async ({ page }) => {
  const scheduledFor = new Date(Date.now() + 86_400_000).toISOString();
  await page.route("**/backend/api/v1/**", async route => {
    const path = new URL(route.request().url()).pathname;
    if (path === "/backend/api/v1/clubs/slug/cinema-society") {
      await route.fulfill({ json: {
        id: 10, name: "Cinema Society", slug: "cinema-society", description: "A test club.",
        memberCount: 3, createdBy: 99, visibility: "PUBLIC", watchRoomAccess: "MEMBERS", createdAt: new Date().toISOString(),
      } });
      return;
    }
    if (path === "/backend/api/v1/clubs/10/posts") {
      await route.fulfill({ json: [] });
      return;
    }
    if (path === "/backend/api/v1/clubs/10/watch-night/nominations") {
      await route.fulfill({ json: [{
        id: 55, clubId: 10, tmdbId: 1, title: "Stale Ballot Movie", posterUrl: null,
        releaseDate: "2000-01-01", tmdbRating: 7, nominatedBy: 2, nominatedByUsername: "member",
        voteCount: 12, votedByCurrentUser: false, createdAt: new Date().toISOString(),
      }] });
      return;
    }
    if (path === "/backend/api/v1/clubs/10/watch-night/event") {
      await route.fulfill({ json: {
        id: 77, clubId: 10, nominationId: 56, tmdbId: 2, title: "Scheduled Feature", posterUrl: null,
        releaseDate: "2025-01-01", tmdbRating: 8.1, scheduledFor, status: "SCHEDULED",
        createdBy: 99, createdByUsername: "host",
      } });
      return;
    }
    if (path === "/backend/api/v1/clubs/10/watch-night/history") {
      await route.fulfill({ json: [] });
      return;
    }
    if (path === "/backend/api/v1/me") {
      await route.fulfill({ status: 401, json: { message: "Unauthorized" } });
      return;
    }
    await route.fulfill({ status: 404, json: { message: `Unhandled test route: ${path}` } });
  });

  await page.goto("/clubs/cinema-society");

  await expect(page.getByRole("heading", { name: "Watch Night scheduled" })).toBeVisible();
  await expect(page.getByText("Voting is closed for this event.")).toBeVisible();
  await expect(page.getByText("Scheduled Feature").first()).toBeVisible();
  await expect(page.getByText("Stale Ballot Movie")).toHaveCount(0);
  await expect(page.getByRole("button", { name: /vote/i })).toHaveCount(0);
});
