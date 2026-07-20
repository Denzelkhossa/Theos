"use client";

import { Bot, BrainCircuit, FileQuestion, Presentation, ShieldCheck, WandSparkles } from "lucide-react";
import { useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, PageHeader, StatusBadge } from "@/components/ui";

type AiJob = { id: string; jobType: string; status: string; inputJson: string; outputJson?: string; createdAt: string };

const features = [
  [WandSparkles, "Plano de aula", "LESSON_PLAN"],
  [FileQuestion, "Provas e quizzes", "QUIZ"],
  [Presentation, "Slides e resumos", "SLIDES"],
  [BrainCircuit, "Risco acadêmico", "RISK_ANALYSIS"],
  [Bot, "Tutor do aluno", "STUDENT_TUTOR"],
  [ShieldCheck, "Governança de IA", "SUMMARY"],
] as const;

export default function AiPage() {
  const jobs = useApiQuery<AiJob[]>("/ai/jobs");
  const [jobType, setJobType] = useState("LESSON_PLAN");
  const [prompt, setPrompt] = useState("Crie um plano de aula introdutório sobre hermenêutica bíblica para 90 minutos.");
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);

  async function queueJob(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setFeedback(null);
    try {
      await api<AiJob>("/ai/jobs", {
        method: "POST",
        body: JSON.stringify({ jobType, inputJson: JSON.stringify({ prompt, language: "pt", humanReviewRequired: true }) }),
      });
      setFeedback("Tarefa de IA registrada na fila com revisão humana obrigatória."); await jobs.reload();
    } catch (cause) { setFeedback(cause instanceof Error ? cause.message : "Falha ao registrar tarefa de IA."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Theos IA" description="Assistentes educacionais com governança, contexto da instituição e revisão humana." />
      <div className="grid three">{features.map(([Icon, title, type]) => <GlassCard key={title} className="feature-card"><div><div className="feature-icon"><Icon /></div><h3>{title}</h3><p>Geração assistida com registro de entrada, saída, provedor, aprovação e auditoria.</p></div><button className="button secondary" onClick={() => setJobType(type)}>Selecionar</button></GlassCard>)}</div>
      <div className="grid two" style={{ marginTop: 20 }}>
        <GlassCard>
          <div className="section-title"><h2>Nova tarefa</h2><span className="badge warning">Fila assíncrona</span></div>
          {feedback ? <div className={feedback.includes("registrada") ? "success" : "error"}>{feedback}</div> : null}
          <form onSubmit={queueJob}>
            <div className="field"><label>Tipo</label><select className="select" value={jobType} onChange={e => setJobType(e.target.value)}>{features.map(([, title, type]) => <option key={type} value={type}>{title}</option>)}</select></div>
            <div className="field"><label>Instrução</label><textarea className="textarea" value={prompt} onChange={e => setPrompt(e.target.value)} required minLength={10} /></div>
            <button className="button" disabled={saving}>{saving ? "Enviando…" : "Enviar para a fila"}</button>
          </form>
        </GlassCard>
        <GlassCard>
          <div className="section-title"><h2>Execuções recentes</h2></div>
          {jobs.loading ? <LoadingState /> : jobs.error ? <ErrorState message={jobs.error} /> : !jobs.data?.length ? <EmptyState message="Nenhuma tarefa de IA registrada." /> : <div className="attendance-list">{jobs.data.slice(0, 10).map(job => <div className="attendance-row" key={job.id}><div><strong>{job.jobType.replaceAll("_", " ")}</strong><div className="muted">{new Date(job.createdAt).toLocaleString("pt-BR")}</div></div><StatusBadge status={job.status} /></div>)}</div>}
        </GlassCard>
      </div>
    </>
  );
}
