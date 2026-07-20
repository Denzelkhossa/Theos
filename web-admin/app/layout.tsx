import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Theos Platform",
  description: "Gestão acadêmica, financeira e aprendizagem em uma única plataforma.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="pt" suppressHydrationWarning>
      <body>{children}</body>
    </html>
  );
}
