"use client";

import { BadgeDollarSign, BookCopy, Building2, ShoppingBag } from "lucide-react";
import { useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, Modal, PageHeader, StatusBadge } from "@/components/ui";

type Offer = { id: string; sellerTenantName: string; courseId: string; title: string; description: string; licenseType: string; priceCents: number; status: string };
type Course = { id: string; title: string; status: string; priceCents: number };
const money = (cents: number) => new Intl.NumberFormat("pt-MZ", { style: "currency", currency: "MZN" }).format(cents / 100);

export default function MarketplacePage() {
  const offers = useApiQuery<Offer[]>("/marketplace/offers");
  const courses = useApiQuery<Course[]>("/lms/courses");
  const [open, setOpen] = useState(false);
  const [courseId, setCourseId] = useState("");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [licenseType, setLicenseType] = useState("PER_TERM");
  const [price, setPrice] = useState("15000");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const effectiveCourse = courseId || courses.data?.[0]?.id || "";

  async function createOffer(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setError(null);
    try {
      await api<Offer>("/marketplace/offers", {
        method: "POST",
        body: JSON.stringify({ courseId: effectiveCourse, title, description, licenseType, priceCents: Math.round(Number(price) * 100) }),
      });
      setOpen(false); setTitle(""); setDescription(""); await offers.reload();
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Falha ao criar oferta."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Marketplace de cursos" description="Distribuição de conteúdo entre instituições com licenciamento, comissão e curadoria." action={<button className="button" onClick={() => setOpen(true)}><ShoppingBag size={17} /> Publicar oferta</button>} />
      <div className="grid three" style={{ marginBottom: 20 }}>
        <GlassCard className="feature-card"><div><div className="feature-icon"><BookCopy /></div><h3>Catálogo institucional</h3><p>Cursos privados, públicos ou licenciáveis com isolamento dos dados internos.</p></div><span className="badge">Conteúdo</span></GlassCard>
        <GlassCard className="feature-card"><div><div className="feature-icon"><BadgeDollarSign /></div><h3>Licenciamento</h3><p>Preço por aluno, período ou acesso institucional ilimitado.</p></div><span className="badge success">API ativa</span></GlassCard>
        <GlassCard className="feature-card"><div><div className="feature-icon"><Building2 /></div><h3>Catálogo controlado</h3><p>A função de banco expõe apenas ofertas publicadas entre tenants.</p></div><span className="badge success">RLS</span></GlassCard>
      </div>
      {offers.loading ? <LoadingState /> : offers.error ? <ErrorState message={offers.error} /> : !offers.data?.length ? <EmptyState message="Nenhuma oferta disponível." /> : <div className="grid three">{offers.data.map(offer => <GlassCard key={offer.id} className="feature-card"><div><div className="feature-icon"><ShoppingBag /></div><h3>{offer.title}</h3><p>{offer.description}</p><p><strong>{money(offer.priceCents)}</strong> · {offer.licenseType.replaceAll("_", " ")}</p></div><div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}><span className="muted">{offer.sellerTenantName}</span><StatusBadge status={offer.status} /></div></GlassCard>)}</div>}
      {open ? <Modal title="Nova oferta" onClose={() => setOpen(false)}>
        {error ? <div className="error">{error}</div> : null}
        {courses.loading ? <LoadingState /> : courses.error ? <ErrorState message={courses.error} /> : <form onSubmit={createOffer}>
          <div className="field"><label>Curso</label><select className="select" value={effectiveCourse} onChange={e => setCourseId(e.target.value)}>{courses.data?.map(item => <option key={item.id} value={item.id}>{item.title}</option>)}</select></div>
          <div className="field"><label>Título comercial</label><input className="input" value={title} onChange={e => setTitle(e.target.value)} placeholder="Use vazio para herdar o título do curso" /></div>
          <div className="field"><label>Descrição da licença</label><textarea className="textarea" value={description} onChange={e => setDescription(e.target.value)} required /></div>
          <div className="form-grid">
            <div className="field"><label>Tipo de licença</label><select className="select" value={licenseType} onChange={e => setLicenseType(e.target.value)}><option value="PER_STUDENT">Por aluno</option><option value="PER_TERM">Por período</option><option value="UNLIMITED">Ilimitada</option></select></div>
            <div className="field"><label>Preço (MZN)</label><input className="input" type="number" min="0" step="0.01" value={price} onChange={e => setPrice(e.target.value)} /></div>
          </div>
          <div className="form-actions"><button type="button" className="button secondary" onClick={() => setOpen(false)}>Cancelar</button><button className="button" disabled={saving || !effectiveCourse}>{saving ? "Salvando…" : "Criar oferta"}</button></div>
        </form>}
      </Modal> : null}
    </>
  );
}
