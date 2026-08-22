import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Movie Club",
  description: "Discover movies, build your taste, and watch together.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
