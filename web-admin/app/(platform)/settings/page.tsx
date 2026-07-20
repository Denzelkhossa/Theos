"use client";

import { useEffect, useState } from "react";
import { KeyRound, Palette, Save, ShieldCheck, Webhook } from "lucide-react";
import { ErrorState, GlassCard, LoadingState, PageHeader } from "@/components/ui";
import { api, getSession, updateSessionProfile } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";

type Brand = { id: string; slug: string; name: string; primaryColor: string; secondaryColor: string; logoUrl?: string; locale: string; timezone: string };

export default function SettingsPage() {
  const brand = useApiQuery<Brand>("/tenant/brand");
  const [name, setName] = useState("");
  const [primary, setPrimary] = useState("#14213D");
  const [secondary, setSecondary] = useState("#D4A017");
  const [logoUrl, setLogoUrl] = useState("");
  const [locale, setLocale] = useState("pt-MZ");
  const [timezone, setTimezone] = useState("Africa/Maputo");
  const [message, setMessage] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!brand.data) return;
    setName(brand.data.name); setPrimary(brand.data.primaryColor); setSecondary(brand.data.secondaryColor);
    setLogoUrl(brand.data.logoUrl ?? ""); setLocale(brand.data.locale); setTimezone(brand.data.timezone);
  }, [brand.data]);

  async function save(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setMessage(null);
    try {
      const response = await api<Brand>("/tenant/brand", {
        method: "PUT",
        body: JSON.stringify({ name, primaryColor: primary, secondaryColor: secondary, logoUrl: logoUrl || null, locale, timezone }),
      });
      const current = getSession();
      if (current && response.data) updateSessionProfile({ ...current, tenant: { ...current.tenant, name: response.data.name, primaryColor: response.data.primaryColor } });
      setMessage("Identidade da instituição atualizada no backend."); await brand.reload();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Falha ao salvar identidade."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Configurações da instituição" description="White-label, integrações, segurança, permissões e políticas acadêmicas." />
      <div className="grid two">
        <GlassCard>
          <div className="section-title"><h2>Marca</h2><Palette /></div>
          {brand.loading ? <LoadingState /> : brand.error ? <ErrorState message={brand.error} /> : <form onSubmit={save}>
            {message ? <div className={message.includes("atualizada") ? "success" : "error"}>{message}</div> : null}
            <div className="field"><label>Nome da instituição</label><input className="input" value={name} onChange={e => setName(e.target.value)} required minLength={3} /></div>
            <div className="form-grid">
              <div className="field"><label>Cor primária</label><input className="input" type="color" value={primary} onChange={e => setPrimary(e.target.value)} style={{ padding: 7 }} /></div>
              <div className="field"><label>Cor secundária</label><input className="input" type="color" value={secondary} onChange={e => setSecondary(e.target.value)} style={{ padding: 7 }} /></div>
            </div>
            <div className="field"><label>URL do logotipo</label><input className="input" type="url" value={logoUrl} onChange={e => setLogoUrl(e.target.value)} placeholder="https://…" /></div>
            <div className="form-grid">
              <div className="field"><label>Localidade</label><input className="input" value={locale} onChange={e => setLocale(e.target.value)} required /></div>
              <div className="field"><label>Fuso horário</label><input className="input" value={timezone} onChange={e => setTimezone(e.target.value)} required /></div>
            </div>
            <button className="button" disabled={saving}><Save size={17} /> {saving ? "Salvando…" : "Salvar identidade"}</button>
          </form>}
        </GlassCard>
        <GlassCard>
          <div className="section-title"><h2>Segurança</h2><ShieldCheck /></div>
          <div className="grid">
            <div style={{ display: "flex", gap: 14 }}><KeyRound /><div><strong>Cookies HttpOnly + refresh rotativo</strong><div className="muted">O painel web não expõe tokens JWT ao JavaScript do navegador.</div></div></div>
            <div style={{ display: "flex", gap: 14 }}><Webhook /><div><strong>Webhooks idempotentes</strong><div className="muted">Eventos financeiros devem ser validados por assinatura e identificador único.</div></div></div>
            <div style={{ display: "flex", gap: 14 }}><ShieldCheck /><div><strong>Isolamento por tenant</strong><div className="muted">tenant_id, conta PostgreSQL restrita, RLS habilitado e forçado.</div></div></div>
          </div>
        </GlassCard>
      </div>
    </>
  );
}
