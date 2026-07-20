"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  BarChart3, BookOpen, Bot, Building2, CalendarCheck, ChevronRight, CircleDollarSign,
  GraduationCap, LayoutDashboard, LogOut, Moon, Settings, ShoppingBag, Sun, Users
} from "lucide-react";
import { clearSession, getSession } from "@/lib/api";
import { useEffect, useMemo, useState } from "react";

type Role = "TEACHER" | "SECRETARY" | "FINANCE" | "SCHOOL_ADMIN" | "SCHOOL_OWNER" | "SUPER_ADMIN";
type NavItem = readonly [string, string, typeof LayoutDashboard, readonly Role[]];

const managerRoles: readonly Role[] = ["SCHOOL_ADMIN", "SCHOOL_OWNER", "SUPER_ADMIN"];
const links: readonly NavItem[] = [
  ["/dashboard", "Visão geral", LayoutDashboard, ["TEACHER", "SECRETARY", "FINANCE", ...managerRoles]],
  ["/students", "Alunos", Users, ["SECRETARY", ...managerRoles]],
  ["/classes", "Turmas", Building2, ["TEACHER", "SECRETARY", ...managerRoles]],
  ["/attendance", "Presença", CalendarCheck, ["TEACHER", "SECRETARY", ...managerRoles]],
  ["/finance", "Financeiro", CircleDollarSign, ["FINANCE", ...managerRoles]],
  ["/courses", "Cursos e LMS", BookOpen, ["TEACHER", ...managerRoles]],
  ["/ai", "Theos IA", Bot, ["TEACHER", ...managerRoles]],
  ["/marketplace", "Marketplace", ShoppingBag, [...managerRoles]],
  ["/settings", "Configurações", Settings, [...managerRoles]],
];

export function PlatformShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [dark, setDark] = useState(false);
  const session = useMemo(() => getSession(), []);
  const role = session?.user.role as Role | undefined;
  const visibleLinks = role ? links.filter(([, , , roles]) => roles.includes(role)) : [];

  useEffect(() => {
    if (!session) router.replace("/login");
    const stored = window.localStorage.getItem("theos.theme");
    const nextDark = stored ? stored === "dark" : window.matchMedia("(prefers-color-scheme: dark)").matches;
    setDark(nextDark);
    document.documentElement.dataset.theme = nextDark ? "dark" : "light";
  }, [router, session]);

  function toggleTheme() {
    const next = !dark;
    setDark(next);
    window.localStorage.setItem("theos.theme", next ? "dark" : "light");
    document.documentElement.dataset.theme = next ? "dark" : "light";
  }

  async function logout() {
    await clearSession();
    router.replace("/login");
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-logo"><GraduationCap size={23} /></div>
          <div><strong>Theos Platform</strong><span>{session?.tenant.name ?? "Instituição"}</span></div>
        </div>
        <nav className="nav">
          {visibleLinks.map(([href, label, Icon]) => (
            <Link key={href} href={href} className={pathname.startsWith(href) ? "active" : ""}>
              <Icon size={19} /><span>{label}</span>
            </Link>
          ))}
        </nav>
        <div className="sidebar-footer">
          <button className="button secondary" style={{ width: "100%" }} onClick={() => void logout()}><LogOut size={17} /> Sair</button>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <div>
            <strong>{session?.user.name ?? "Carregando…"}</strong>
            <div className="muted" style={{ fontSize: 12 }}>{session?.user.role.replaceAll("_", " ")}</div>
          </div>
          <div className="topbar-actions">
            <button className="icon-button" aria-label="Alternar tema" onClick={toggleTheme}>{dark ? <Sun size={19} /> : <Moon size={19} />}</button>
            <Link className="button secondary" href="/dashboard"><BarChart3 size={17} /> Indicadores <ChevronRight size={16} /></Link>
          </div>
        </header>
        <div className="content">{children}</div>
      </main>
    </div>
  );
}
