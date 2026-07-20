"use client";

import { BookOpenCheck, Building2, CalendarCheck, CircleDollarSign, Users, ArrowUpRight } from "lucide-react";
import { useApiQuery } from "@/hooks/use-api";
import { ErrorState, GlassCard, LoadingState, MetricCard, PageHeader } from "@/components/ui";

type Summary = { activeStudents: number; activeClasses: number; attendanceRate: number; openInvoicesCents: number; overdueInvoicesCents: number };
const money = (cents: number) => new Intl.NumberFormat("pt-MZ", { style: "currency", currency: "MZN" }).format(cents / 100);

export default function DashboardPage() {
  const { data, loading, error } = useApiQuery<Summary>("/dashboard/summary");
  if (loading) return <LoadingState />;
  if (error || !data) return <ErrorState message={error ?? "Resumo indisponível."} />;
  return (
    <>
      <PageHeader title="Visão geral" description="Indicadores em tempo real da instituição e atalhos operacionais." action={<button className="button"><ArrowUpRight size={17} /> Abrir relatório executivo</button>} />
      <div className="grid metrics">
        <MetricCard icon={Users} value={String(data.activeStudents)} label="Alunos ativos" support="Matrículas acadêmicas" />
        <MetricCard icon={Building2} value={String(data.activeClasses)} label="Turmas ativas" support="Ano letivo atual" />
        <MetricCard icon={CalendarCheck} value={`${data.attendanceRate.toFixed(1)}%`} label="Frequência" support="Presente ou atrasado" />
        <MetricCard icon={CircleDollarSign} value={money(data.openInvoicesCents)} label="Em aberto" support="Cobranças a vencer" />
        <MetricCard icon={BookOpenCheck} value={money(data.overdueInvoicesCents)} label="Inadimplência" support="Cobranças vencidas" />
      </div>
      <div className="grid two" style={{ marginTop: 20 }}>
        <GlassCard>
          <div className="section-title"><h2>Saúde acadêmica</h2><span className="badge success">Atualizado</span></div>
          <p className="muted">O motor de regras acadêmicas utiliza períodos, escalas de avaliação e frequência mínima configuráveis por instituição.</p>
          <div style={{ height: 12, borderRadius: 999, background: "var(--primary-soft)", overflow: "hidden", marginTop: 28 }}><div style={{ width: `${Math.max(4, data.attendanceRate)}%`, height: "100%", background: "linear-gradient(90deg, var(--primary), var(--gold))" }} /></div>
        </GlassCard>
        <GlassCard>
          <div className="section-title"><h2>Próximas ações</h2></div>
          <div className="grid">
            {["Fechar chamadas pendentes", "Revisar alunos com risco de evasão", "Conciliar pagamentos recebidos", "Publicar conteúdos preparados"].map((item, index) => <div key={item} style={{ display: "flex", gap: 12, alignItems: "center" }}><span className="badge">{index + 1}</span><span>{item}</span></div>)}
          </div>
        </GlassCard>
      </div>
    </>
  );
}
