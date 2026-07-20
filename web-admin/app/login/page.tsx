"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { GraduationCap, ShieldCheck, Sparkles } from "lucide-react";
import { login } from "@/lib/api";

export default function LoginPage() {
  const router = useRouter();
  const [tenantSlug, setTenantSlug] = useState("bereano");
  const [email, setEmail] = useState("admin@bereano.demo");
  const [password, setPassword] = useState("12345678");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await login(tenantSlug, email, password);
      router.replace("/dashboard");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível entrar.");
    } finally { setLoading(false); }
  }

  return (
    <main className="auth-page">
      <section className="auth-hero">
        <div className="auth-mark"><span className="auth-logo"><GraduationCap /></span>Theos Platform</div>
        <div className="auth-copy">
          <div className="badge" style={{ background: "rgba(255,255,255,.12)", color: "white" }}><Sparkles size={14} /> Educação, gestão e IA</div>
          <h1>A escola inteira, finalmente conectada.</h1>
          <p>Acadêmico, financeiro, LMS, comunicação, relatórios e experiência mobile premium em uma plataforma multi-instituição.</p>
        </div>
        <div style={{ display: "flex", gap: 10, color: "rgba(255,255,255,.68)" }}><ShieldCheck size={18} /> Isolamento por instituição, auditoria e autenticação JWT.</div>
      </section>
      <section className="auth-panel">
        <form className="auth-card" onSubmit={submit}>
          <div style={{ marginBottom: 28 }}><h2 style={{ margin: 0, fontSize: 28 }}>Entrar no painel</h2><p className="muted">Use as credenciais da sua instituição.</p></div>
          {error ? <div className="error">{error}</div> : null}
          <div className="field"><label>Identificador da instituição</label><input className="input" value={tenantSlug} onChange={e => setTenantSlug(e.target.value)} required /></div>
          <div className="field"><label>E-mail</label><input className="input" type="email" value={email} onChange={e => setEmail(e.target.value)} required /></div>
          <div className="field"><label>Senha</label><input className="input" type="password" value={password} onChange={e => setPassword(e.target.value)} required /></div>
          <button className="button" style={{ width: "100%", marginTop: 8 }} disabled={loading}>{loading ? "Entrando…" : "Entrar com segurança"}</button>
          <p className="muted" style={{ fontSize: 12, lineHeight: 1.6, marginTop: 18 }}>A conta de demonstração usa a senha <strong>12345678</strong>. Troque as credenciais e o JWT_SECRET antes de qualquer ambiente real.</p>
        </form>
      </section>
    </main>
  );
}
