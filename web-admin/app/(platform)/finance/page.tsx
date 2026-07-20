"use client";

import { CircleDollarSign, FileDown, Plus, ReceiptText } from "lucide-react";
import { useMemo, useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, Modal, PageHeader, StatusBadge } from "@/components/ui";

type Invoice = { id: string; number: string; studentId: string; description: string; amountCents: number; dueDate: string; status: string; pixCopyPaste?: string; boletoUrl?: string };
type Student = { id: string; registrationNumber: string; name: string; email?: string; status: string };
const money = (cents: number) => new Intl.NumberFormat("pt-MZ", { style: "currency", currency: "MZN" }).format(cents / 100);

export default function FinancePage() {
  const invoices = useApiQuery<Invoice[]>("/finance/invoices");
  const students = useApiQuery<Student[]>("/academic/students?limit=100");
  const [open, setOpen] = useState(false);
  const [studentId, setStudentId] = useState("");
  const [description, setDescription] = useState("Mensalidade escolar");
  const [amount, setAmount] = useState("2000");
  const [dueDate, setDueDate] = useState(new Date().toISOString().slice(0, 10));
  const [installments, setInstallments] = useState("1");
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const effectiveStudent = studentId || students.data?.[0]?.id || "";
  const total = useMemo(() => (invoices.data ?? []).filter(i => i.status !== "PAID").reduce((sum, i) => sum + i.amountCents, 0), [invoices.data]);

  async function createInvoice(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setFeedback(null);
    try {
      await api<Invoice[]>("/finance/invoices", {
        method: "POST",
        body: JSON.stringify({ studentId: effectiveStudent, description, amountCents: Math.round(Number(amount) * 100), dueDate, installments: Number(installments), discountCents: 0 }),
      });
      setOpen(false); setFeedback("Cobrança gerada com sucesso."); await invoices.reload();
    } catch (cause) { setFeedback(cause instanceof Error ? cause.message : "Falha ao gerar cobrança."); }
    finally { setSaving(false); }
  }

  async function confirmPayment(invoice: Invoice) {
    setFeedback(null);
    try {
      await api<Invoice>("/finance/payments/confirm", {
        method: "POST",
        body: JSON.stringify({
          invoiceId: invoice.id, gateway: "MANUAL", gatewayPaymentId: `web-${Date.now()}-${invoice.id}`,
          amountCents: invoice.amountCents, method: "CASH",
        }),
      });
      setFeedback(`Pagamento da fatura ${invoice.number} confirmado.`); await invoices.reload();
    } catch (cause) { setFeedback(cause instanceof Error ? cause.message : "Falha ao confirmar pagamento."); }
  }

  function exportCsv() {
    const rows = [["Número", "Descrição", "Vencimento", "Valor (centavos)", "Status"], ...(invoices.data ?? []).map(item => [item.number, item.description, item.dueDate, String(item.amountCents), item.status])];
    const csv = rows.map(row => row.map(value => `"${value.replaceAll('"', '""')}"`).join(",")).join("\n");
    const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a"); link.href = url; link.download = `theos-financeiro-${new Date().toISOString().slice(0, 10)}.csv`; link.click(); URL.revokeObjectURL(url);
  }

  return (
    <>
      <PageHeader title="Financeiro" description="Mensalidades, PIX, boletos, conciliação, descontos, multas e inadimplência." action={<div style={{ display: "flex", gap: 10 }}><button className="button secondary" onClick={exportCsv}><FileDown size={17} /> Exportar</button><button className="button" onClick={() => setOpen(true)}><Plus size={17} /> Nova cobrança</button></div>} />
      {feedback ? <div className={feedback.includes("sucesso") || feedback.includes("confirmado") ? "success" : "error"}>{feedback}</div> : null}
      <div className="grid three">
        <GlassCard className="metric"><div className="metric-icon"><CircleDollarSign /></div><strong>{money(total)}</strong><div>Total não quitado</div><span>Aberto e vencido</span></GlassCard>
        <GlassCard className="metric"><div className="metric-icon"><ReceiptText /></div><strong>{invoices.data?.length ?? 0}</strong><div>Faturas carregadas</div><span>Consulta atual</span></GlassCard>
        <GlassCard className="metric"><div className="metric-icon"><CircleDollarSign /></div><strong>{invoices.data?.filter(i => i.status === "OVERDUE").length ?? 0}</strong><div>Vencidas</div><span>Exigem cobrança ou negociação</span></GlassCard>
      </div>
      <GlassCard className="table-wrap">
        {invoices.loading ? <LoadingState /> : invoices.error ? <ErrorState message={invoices.error} /> : !invoices.data?.length ? <EmptyState message="Nenhuma cobrança registrada." /> : (
          <table><thead><tr><th>Número</th><th>Descrição</th><th>Vencimento</th><th>Valor</th><th>Status</th><th>Ações</th></tr></thead><tbody>{invoices.data.map(invoice => <tr key={invoice.id}><td><strong>{invoice.number}</strong></td><td>{invoice.description}</td><td>{new Date(`${invoice.dueDate}T12:00:00`).toLocaleDateString("pt-BR")}</td><td>{money(invoice.amountCents)}</td><td><StatusBadge status={invoice.status} /></td><td>{invoice.status === "PAID" ? "Quitada" : <button className="button secondary" onClick={() => void confirmPayment(invoice)}>Confirmar pagamento</button>}</td></tr>)}</tbody></table>
        )}
      </GlassCard>
      {open ? <Modal title="Nova cobrança" onClose={() => setOpen(false)}>
        {students.loading ? <LoadingState /> : students.error ? <ErrorState message={students.error} /> : <form onSubmit={createInvoice}>
          <div className="field"><label>Aluno</label><select className="select" value={effectiveStudent} onChange={e => setStudentId(e.target.value)} required>{students.data?.map(item => <option key={item.id} value={item.id}>{item.name} · {item.registrationNumber}</option>)}</select></div>
          <div className="field"><label>Descrição</label><input className="input" value={description} onChange={e => setDescription(e.target.value)} required /></div>
          <div className="form-grid">
            <div className="field"><label>Valor total (MZN)</label><input className="input" type="number" min="0.01" step="0.01" value={amount} onChange={e => setAmount(e.target.value)} required /></div>
            <div className="field"><label>Parcelas</label><input className="input" type="number" min="1" max="24" value={installments} onChange={e => setInstallments(e.target.value)} required /></div>
            <div className="field"><label>Primeiro vencimento</label><input className="input" type="date" value={dueDate} onChange={e => setDueDate(e.target.value)} required /></div>
          </div>
          <div className="form-actions"><button type="button" className="button secondary" onClick={() => setOpen(false)}>Cancelar</button><button className="button" disabled={saving || !effectiveStudent}>{saving ? "Gerando…" : "Gerar cobrança"}</button></div>
        </form>}
      </Modal> : null}
    </>
  );
}
