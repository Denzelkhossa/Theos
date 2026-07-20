"use client";

import { Building2, Plus, Users } from "lucide-react";
import { useMemo, useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, Modal, PageHeader, StatusBadge } from "@/components/ui";

type SchoolClass = { id: string; name: string; gradeLevel: string; shift: string; academicYear: number; studentCount: number };
type Ref = { id: string; name: string; code?: string; year?: number };
type Setup = { academicYears: Ref[]; gradeLevels: Ref[]; shifts: Ref[]; subjects: Ref[]; rooms: Ref[]; periods: Ref[] };

export default function ClassesPage() {
  const classes = useApiQuery<SchoolClass[]>("/academic/classes");
  const setup = useApiQuery<Setup>("/academic/setup");
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const [yearId, setYearId] = useState("");
  const [levelId, setLevelId] = useState("");
  const [shiftId, setShiftId] = useState("");
  const [roomId, setRoomId] = useState("");
  const [capacity, setCapacity] = useState("40");
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const defaults = useMemo(() => ({
    year: yearId || setup.data?.academicYears[0]?.id || "",
    level: levelId || setup.data?.gradeLevels[0]?.id || "",
    shift: shiftId || setup.data?.shifts[0]?.id || "",
  }), [levelId, setup.data, shiftId, yearId]);

  async function createClass(event: React.FormEvent) {
    event.preventDefault(); setSaving(true); setFormError(null);
    try {
      await api<SchoolClass>("/academic/classes", {
        method: "POST",
        body: JSON.stringify({
          name, academicYearId: defaults.year, gradeLevelId: defaults.level,
          shiftId: defaults.shift, roomId: roomId || null, capacity: Number(capacity),
        }),
      });
      setOpen(false); setName(""); await classes.reload();
    } catch (cause) { setFormError(cause instanceof Error ? cause.message : "Falha ao criar turma."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Turmas e grade curricular" description="Estrutura acadêmica por ano letivo, nível, turno, sala e professores." action={<button className="button" onClick={() => setOpen(true)}><Plus size={17} /> Nova turma</button>} />
      {classes.loading ? <LoadingState /> : classes.error ? <ErrorState message={classes.error} /> : !classes.data?.length ? <EmptyState message="Nenhuma turma configurada." /> : (
        <div className="grid three">{classes.data.map(item => (
          <GlassCard key={item.id} className="feature-card">
            <div><div className="feature-icon"><Building2 /></div><h3>{item.name}</h3><p>{item.gradeLevel} · {item.shift} · {item.academicYear}</p></div>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}><span className="badge"><Users size={13} /> {item.studentCount} alunos</span><StatusBadge status="ACTIVE" /></div>
          </GlassCard>
        ))}</div>
      )}
      {open ? <Modal title="Criar turma" onClose={() => setOpen(false)}>
        {formError ? <div className="error">{formError}</div> : null}
        {setup.loading ? <LoadingState /> : setup.error ? <ErrorState message={setup.error} /> : <form onSubmit={createClass}>
          <div className="field"><label>Nome da turma</label><input className="input" value={name} onChange={e => setName(e.target.value)} required /></div>
          <div className="form-grid">
            <div className="field"><label>Ano letivo</label><select className="select" value={defaults.year} onChange={e => setYearId(e.target.value)} required>{setup.data?.academicYears.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
            <div className="field"><label>Nível</label><select className="select" value={defaults.level} onChange={e => setLevelId(e.target.value)} required>{setup.data?.gradeLevels.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
            <div className="field"><label>Turno</label><select className="select" value={defaults.shift} onChange={e => setShiftId(e.target.value)} required>{setup.data?.shifts.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
            <div className="field"><label>Sala (opcional)</label><select className="select" value={roomId} onChange={e => setRoomId(e.target.value)}><option value="">Sem sala fixa</option>{setup.data?.rooms.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
            <div className="field"><label>Capacidade</label><input className="input" type="number" min="1" max="200" value={capacity} onChange={e => setCapacity(e.target.value)} required /></div>
          </div>
          <div className="form-actions"><button type="button" className="button secondary" onClick={() => setOpen(false)}>Cancelar</button><button className="button" disabled={saving || !defaults.year || !defaults.level || !defaults.shift}>{saving ? "Criando…" : "Criar turma"}</button></div>
        </form>}
      </Modal> : null}
    </>
  );
}
