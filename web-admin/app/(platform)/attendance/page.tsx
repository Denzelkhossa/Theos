"use client";

import { CalendarCheck, CheckCircle2, Clock3, QrCode, UserX } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { api } from "@/lib/api";
import { useApiQuery } from "@/hooks/use-api";
import { ErrorState, GlassCard, LoadingState, PageHeader } from "@/components/ui";

type SchoolClass = { id: string; name: string; gradeLevel: string; shift: string; academicYear: number; studentCount: number };
type Student = { id: string; registrationNumber: string; name: string; email?: string; status: string; className?: string };
type Ref = { id: string; name: string; code?: string; year?: number };
type Setup = { subjects: Ref[] };
type AttendanceSession = { id: string; classId: string; date: string; status: string; records: AttendanceMark[] };
type AttendanceMark = { studentId: string; status: string; note?: string };

export default function AttendancePage() {
  const classes = useApiQuery<SchoolClass[]>("/academic/classes");
  const setup = useApiQuery<Setup>("/academic/setup");
  const [classId, setClassId] = useState("");
  const [subjectId, setSubjectId] = useState("");
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [lessonContent, setLessonContent] = useState("");
  const [students, setStudents] = useState<Student[]>([]);
  const [marks, setMarks] = useState<Record<string, string>>({});
  const [session, setSession] = useState<AttendanceSession | null>(null);
  const [loadingStudents, setLoadingStudents] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const effectiveClass = classId || classes.data?.[0]?.id || "";
  const effectiveSubject = subjectId || setup.data?.subjects[0]?.id || "";

  useEffect(() => {
    if (!effectiveClass) return;
    let active = true;
    setLoadingStudents(true); setMessage(null); setSession(null);
    api<Student[]>(`/academic/classes/${effectiveClass}/students`)
      .then(response => {
        if (!active) return;
        const items = response.data ?? [];
        setStudents(items); setMarks(Object.fromEntries(items.map(student => [student.id, "PRESENT"])));
      })
      .catch(cause => { if (active) setMessage(cause instanceof Error ? cause.message : "Falha ao carregar alunos."); })
      .finally(() => { if (active) setLoadingStudents(false); });
    return () => { active = false; };
  }, [effectiveClass]);

  const counts = useMemo(() => Object.values(marks).reduce((result, status) => ({ ...result, [status]: (result[status] ?? 0) + 1 }), {} as Record<string, number>), [marks]);

  async function openSession() {
    setSaving(true); setMessage(null);
    try {
      const response = await api<AttendanceSession>("/academic/attendance/sessions", {
        method: "POST",
        body: JSON.stringify({ classId: effectiveClass, date, subjectId: effectiveSubject || null, lessonContent: lessonContent || null }),
      });
      setSession(response.data ?? null); setMessage("Chamada aberta. Revise os estados e salve a presença.");
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Falha ao abrir chamada."); }
    finally { setSaving(false); }
  }

  async function saveAttendance() {
    if (!session) return;
    setSaving(true); setMessage(null);
    try {
      const payload = students.map(student => ({ studentId: student.id, status: marks[student.id] ?? "PRESENT", note: null }));
      await api<AttendanceSession>(`/academic/attendance/sessions/${session.id}/records`, { method: "PUT", body: JSON.stringify(payload) });
      if (effectiveSubject && lessonContent.trim()) {
        await api(`/academic/diary`, {
          method: "POST",
          body: JSON.stringify({
            classId: effectiveClass, subjectId: effectiveSubject, date,
            plannedContent: null, taughtContent: lessonContent.trim(), homework: null, observations: null,
          }),
        });
      }
      const closed = await api<AttendanceSession>(`/academic/attendance/sessions/${session.id}/close`, { method: "POST" });
      setSession(closed.data ?? { ...session, status: "CLOSED" });
      setMessage("Presença e diário registrados; a chamada foi fechada.");
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Falha ao registrar presença."); }
    finally { setSaving(false); }
  }

  return (
    <>
      <PageHeader title="Presença e diário de classe" description="Chamada oficial, conteúdo ministrado, justificativas e notificações aos responsáveis." action={<button className="button" onClick={() => void openSession()} disabled={saving || !effectiveClass || students.length === 0}><CalendarCheck size={17} /> {session ? "Reabrir sessão" : "Abrir chamada"}</button>} />
      {message ? <div className={message.includes("registrada") || message.includes("aberta") ? "success" : "error"}>{message}</div> : null}
      <div className="grid metrics">
        <GlassCard className="metric"><div className="metric-icon"><CheckCircle2 /></div><strong>{counts.PRESENT ?? 0}</strong><div>Presentes</div><span>Na seleção atual</span></GlassCard>
        <GlassCard className="metric"><div className="metric-icon"><UserX /></div><strong>{counts.ABSENT ?? 0}</strong><div>Ausentes</div><span>Aviso automático preparado</span></GlassCard>
        <GlassCard className="metric"><div className="metric-icon"><Clock3 /></div><strong>{counts.LATE ?? 0}</strong><div>Atrasados</div><span>Registro nominal</span></GlassCard>
      </div>
      <div className="grid two" style={{ marginTop: 20 }}>
        <GlassCard>
          <div className="section-title"><h2>Configuração da aula</h2><span className="badge">Professor</span></div>
          {classes.loading || setup.loading ? <LoadingState /> : classes.error || setup.error ? <ErrorState message={classes.error ?? setup.error ?? "Falha de configuração."} /> : <>
            <div className="field"><label>Turma</label><select className="select" value={effectiveClass} onChange={e => setClassId(e.target.value)}>{classes.data?.map(item => <option key={item.id} value={item.id}>{item.name} · {item.gradeLevel}</option>)}</select></div>
            <div className="field"><label>Disciplina</label><select className="select" value={effectiveSubject} onChange={e => setSubjectId(e.target.value)}><option value="">Sem disciplina específica</option>{setup.data?.subjects.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
            <div className="field"><label>Data</label><input className="input" type="date" value={date} onChange={e => setDate(e.target.value)} /></div>
            <div className="field"><label>Conteúdo ministrado</label><textarea className="textarea" value={lessonContent} onChange={e => setLessonContent(e.target.value)} placeholder="Conteúdo programático efetivamente trabalhado na aula" /></div>
          </>}
        </GlassCard>
        <GlassCard>
          <div className="section-title"><h2>Lista da turma</h2><QrCode /></div>
          {loadingStudents ? <LoadingState /> : students.length === 0 ? <p className="muted">A turma ainda não possui alunos ativos.</p> : <div className="attendance-list">{students.map(student => <div className="attendance-row" key={student.id}><div><strong>{student.name}</strong><div className="muted">{student.registrationNumber}</div></div><select className="select" value={marks[student.id] ?? "PRESENT"} onChange={e => setMarks(current => ({ ...current, [student.id]: e.target.value }))}><option value="PRESENT">Presente</option><option value="ABSENT">Ausente</option><option value="LATE">Atrasado</option><option value="EXCUSED">Justificado</option></select></div>)}</div>}
          <div className="form-actions"><button className="button" onClick={() => void saveAttendance()} disabled={!session || saving || students.length === 0}>{saving ? "Salvando…" : "Salvar e fechar chamada"}</button></div>
        </GlassCard>
      </div>
    </>
  );
}
