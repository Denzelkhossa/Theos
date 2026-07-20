"use client";

import { Plus, Search, UserRoundPlus } from "lucide-react";
import { useMemo, useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { EmptyState, ErrorState, GlassCard, LoadingState, Modal, PageHeader, StatusBadge } from "@/components/ui";

type Student = { id: string; registrationNumber: string; name: string; email?: string; status: string; className?: string; classId?: string };
type SchoolClass = { id: string; name: string; gradeLevel: string; shift: string; academicYear: number; studentCount: number };
type Enrollment = { id: string; studentId: string; classId: string; status: string; enrolledAt: string };

export default function StudentsPage() {
  const students = useApiQuery<Student[]>("/academic/students?limit=100");
  const classes = useApiQuery<SchoolClass[]>("/academic/classes");
  const [query, setQuery] = useState("");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [creating, setCreating] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [selectedStudent, setSelectedStudent] = useState<Student | null>(null);
  const [classId, setClassId] = useState("");
  const [enrolling, setEnrolling] = useState(false);
  const filtered = useMemo(() => (students.data ?? []).filter(student => `${student.name} ${student.registrationNumber} ${student.email ?? ""}`.toLowerCase().includes(query.toLowerCase())), [query, students.data]);
  const effectiveClass = classId || classes.data?.[0]?.id || "";

  async function createStudent(event: React.FormEvent) {
    event.preventDefault(); setCreating(true); setFeedback(null);
    try {
      await api<Student>("/academic/students", { method: "POST", body: JSON.stringify({ name, email: email || null }) });
      setName(""); setEmail(""); setFeedback("Aluno cadastrado como candidato. Agora faça a matrícula em uma turma.");
      await students.reload();
    } catch (cause) { setFeedback(cause instanceof Error ? cause.message : "Falha ao cadastrar aluno."); }
    finally { setCreating(false); }
  }

  async function enroll(event: React.FormEvent) {
    event.preventDefault();
    if (!selectedStudent) return;
    setEnrolling(true); setFeedback(null);
    try {
      await api<Enrollment>("/academic/enrollments", { method: "POST", body: JSON.stringify({ studentId: selectedStudent.id, classId: effectiveClass }) });
      setFeedback(`${selectedStudent.name} foi matriculado com sucesso.`); setSelectedStudent(null); setClassId("");
      await Promise.all([students.reload(), classes.reload()]);
    } catch (cause) { setFeedback(cause instanceof Error ? cause.message : "Falha ao matricular aluno."); }
    finally { setEnrolling(false); }
  }

  return (
    <>
      <PageHeader title="Alunos e matrículas" description="Cadastro central, responsáveis, contratos e alocação em turmas." action={<button className="button secondary" onClick={() => document.getElementById("new-candidate")?.scrollIntoView({ behavior: "smooth" })}><UserRoundPlus size={17} /> Novo candidato</button>} />
      {feedback ? <div className={feedback.includes("sucesso") || feedback.startsWith("Aluno") ? "success" : "error"}>{feedback}</div> : null}
      <div className="grid two" id="new-candidate">
        <GlassCard>
          <div className="section-title"><h2>Novo candidato</h2><span className="badge">Admissão</span></div>
          <form onSubmit={createStudent}>
            <div className="field"><label>Nome completo</label><input className="input" value={name} onChange={e => setName(e.target.value)} required /></div>
            <div className="field"><label>E-mail</label><input className="input" type="email" value={email} onChange={e => setEmail(e.target.value)} /></div>
            <button className="button" disabled={creating}><Plus size={17} /> {creating ? "Salvando…" : "Cadastrar candidato"}</button>
          </form>
        </GlassCard>
        <GlassCard>
          <div className="section-title"><h2>Pesquisa rápida</h2></div>
          <div style={{ position: "relative" }}><Search size={18} style={{ position: "absolute", left: 14, top: 15, color: "var(--muted)" }} /><input className="input" style={{ paddingLeft: 42 }} placeholder="Nome, matrícula ou e-mail" value={query} onChange={e => setQuery(e.target.value)} /></div>
          <p className="muted">A API utiliza paginação; esta tela carrega até 100 registros para a demonstração administrativa.</p>
        </GlassCard>
      </div>
      <GlassCard className="table-wrap">
        {students.loading ? <LoadingState /> : students.error ? <ErrorState message={students.error} /> : filtered.length === 0 ? <EmptyState message="Nenhum aluno encontrado." /> : (
          <table><thead><tr><th>Matrícula</th><th>Aluno</th><th>E-mail</th><th>Turma</th><th>Status</th><th>Ações</th></tr></thead><tbody>{filtered.map(student => <tr key={student.id}><td><strong>{student.registrationNumber}</strong></td><td>{student.name}</td><td>{student.email ?? "—"}</td><td>{student.className ?? "Não alocado"}</td><td><StatusBadge status={student.status} /></td><td><button className="button secondary" onClick={() => setSelectedStudent(student)}>{student.classId ? "Transferir / rematricular" : "Matricular"}</button></td></tr>)}</tbody></table>
        )}
      </GlassCard>
      {selectedStudent ? <Modal title={`Matricular ${selectedStudent.name}`} onClose={() => setSelectedStudent(null)}>
        {classes.loading ? <LoadingState /> : classes.error ? <ErrorState message={classes.error} /> : !classes.data?.length ? <EmptyState message="Crie uma turma antes de matricular alunos." /> : <form onSubmit={enroll}>
          <div className="field"><label>Turma</label><select className="select" value={effectiveClass} onChange={e => setClassId(e.target.value)}>{classes.data.map(item => <option key={item.id} value={item.id}>{item.name} · {item.gradeLevel} · {item.studentCount} alunos</option>)}</select></div>
          <p className="muted">A operação ativa a matrícula acadêmica e altera o estado do candidato para aluno ativo.</p>
          <div className="form-actions"><button type="button" className="button secondary" onClick={() => setSelectedStudent(null)}>Cancelar</button><button className="button" disabled={enrolling || !effectiveClass}>{enrolling ? "Matriculando…" : "Confirmar matrícula"}</button></div>
        </form>}
      </Modal> : null}
    </>
  );
}
