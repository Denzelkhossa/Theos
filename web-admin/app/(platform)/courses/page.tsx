"use client";

import { BookOpen, PlayCircle, Plus, Sparkles, Users } from "lucide-react";
import { useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, Modal, PageHeader, StatusBadge } from "@/components/ui";

type Course = { id: string; title: string; status: string; priceCents: number; studentCount: number; progress?: number };
const money = (cents: number) => new Intl.NumberFormat("pt-MZ", { style: "currency", currency: "MZN" }).format(cents / 100);

export default function CoursesPage() {
  const courses = useApiQuery<Course[]>("/lms/courses");
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [category, setCategory] = useState("Teologia");
  const [price, setPrice] = useState("0");
  const [certificate, setCertificate] = useState(true);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  async function createCourse(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setFormError(null);
    try {
      await api<Course>("/lms/courses", {
        method: "POST",
        body: JSON.stringify({ title, description, category, priceCents: Math.round(Number(price) * 100), certificateEnabled: certificate }),
      });
      setOpen(false); setTitle(""); setDescription(""); setPrice("0"); await courses.reload();
    } catch (cause) { setFormError(cause instanceof Error ? cause.message : "Falha ao criar curso."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Cursos e LMS" description="Conteúdo, vídeos, quizzes, tarefas, progresso, certificados e biblioteca digital." action={<button className="button" onClick={() => setOpen(true)}><Plus size={17} /> Criar curso</button>} />
      {courses.loading ? <LoadingState /> : courses.error ? <ErrorState message={courses.error} /> : !courses.data?.length ? <EmptyState message="Nenhum curso foi criado no backend." /> : (
        <div className="grid three">{courses.data.map(course => <GlassCard key={course.id} className="feature-card">
          <div><div className="feature-icon"><BookOpen /></div><h3>{course.title}</h3><p>{money(course.priceCents)} · progresso médio {course.progress?.toFixed(0) ?? "—"}%</p></div>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}><span className="badge"><Users size={13} /> {course.studentCount}</span><StatusBadge status={course.status} /></div>
        </GlassCard>)}</div>
      )}
      <div className="grid two" style={{ marginTop: 20 }}>
        <GlassCard><div className="section-title"><h2>Pipeline de vídeo</h2><PlayCircle /></div><p className="muted">Upload assinado → armazenamento S3/MinIO → transcodificação assíncrona → legendas → publicação → analytics.</p></GlassCard>
        <GlassCard><div className="section-title"><h2>Criação assistida</h2><Sparkles /></div><p className="muted">O módulo Theos IA registra tarefas assíncronas para plano de aula, quiz, flashcards e resumo com aprovação humana.</p></GlassCard>
      </div>
      {open ? <Modal title="Criar curso" onClose={() => setOpen(false)}>
        {formError ? <div className="error">{formError}</div> : null}
        <form onSubmit={createCourse}>
          <div className="field"><label>Título</label><input className="input" value={title} onChange={e => setTitle(e.target.value)} required minLength={4} /></div>
          <div className="field"><label>Descrição</label><textarea className="textarea" value={description} onChange={e => setDescription(e.target.value)} required minLength={20} /></div>
          <div className="form-grid">
            <div className="field"><label>Categoria</label><input className="input" value={category} onChange={e => setCategory(e.target.value)} required /></div>
            <div className="field"><label>Preço (MZN)</label><input className="input" type="number" min="0" step="0.01" value={price} onChange={e => setPrice(e.target.value)} required /></div>
          </div>
          <label style={{ display: "flex", gap: 10, alignItems: "center" }}><input type="checkbox" checked={certificate} onChange={e => setCertificate(e.target.checked)} /> Emitir certificado quando os critérios forem cumpridos</label>
          <div className="form-actions"><button type="button" className="button secondary" onClick={() => setOpen(false)}>Cancelar</button><button className="button" disabled={saving}>{saving ? "Criando…" : "Criar rascunho"}</button></div>
        </form>
      </Modal> : null}
    </>
  );
}
