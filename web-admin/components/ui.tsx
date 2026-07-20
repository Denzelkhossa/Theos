import type { LucideIcon } from "lucide-react";

export function GlassCard({ children, className = "" }: { children: React.ReactNode; className?: string }) {
  return <section className={`glass card ${className}`}>{children}</section>;
}

export function MetricCard({ icon: Icon, value, label, support }: { icon: LucideIcon; value: string; label: string; support?: string }) {
  return (
    <GlassCard className="metric">
      <div className="metric-icon"><Icon size={21} /></div>
      <strong>{value}</strong>
      <div>{label}</div>
      {support ? <span>{support}</span> : null}
    </GlassCard>
  );
}

export function PageHeader({ title, description, action }: { title: string; description: string; action?: React.ReactNode }) {
  return (
    <header className="page-head">
      <div><h1>{title}</h1><p>{description}</p></div>
      {action}
    </header>
  );
}

export function LoadingState() { return <div className="glass loading">Carregando dados seguros da instituição…</div>; }
export function ErrorState({ message }: { message: string }) { return <div className="error">{message}</div>; }
export function EmptyState({ message }: { message: string }) { return <div className="empty">{message}</div>; }

export function StatusBadge({ status }: { status: string }) {
  const normalized = status.toUpperCase();
  const className = ["PAID", "ACTIVE", "PUBLISHED", "PRESENT"].includes(normalized)
    ? "success" : ["OVERDUE", "SUSPENDED", "FAILED"].includes(normalized) ? "danger" : "warning";
  return <span className={`badge ${className}`}>{status}</span>;
}


export function Modal({ title, children, onClose }: { title: string; children: React.ReactNode; onClose: () => void }) {
  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={onClose}>
      <section className="glass modal" role="dialog" aria-modal="true" aria-label={title} onMouseDown={event => event.stopPropagation()}>
        <div className="section-title"><h2>{title}</h2><button className="icon-button" aria-label="Fechar" onClick={onClose}>×</button></div>
        {children}
      </section>
    </div>
  );
}
