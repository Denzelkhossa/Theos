package com.theoslms.app.data.seed

import com.theoslms.app.core.business.CertificateCodeGenerator
import com.theoslms.app.core.security.PasswordHasher
import com.theoslms.app.data.local.*

object SeedData {
    const val SCHOOL_ID = "school-bereano"
    const val STUDENT_ID = "user-student"
    const val GUARDIAN_ID = "user-guardian"
    const val TEACHER_ID = "user-teacher"
    const val SECRETARY_ID = "user-secretary"
    const val ADMIN_ID = "user-admin"
    const val OWNER_ID = "user-owner"
    const val FINANCE_ID = "user-finance"
    const val SUPER_ID = "user-super"

    data class Bundle(
        val schools: List<SchoolEntity>,
        val users: List<UserEntity>,
        val courses: List<CourseEntity>,
        val modules: List<ModuleEntity>,
        val lessons: List<LessonEntity>,
        val enrollments: List<EnrollmentEntity>,
        val payments: List<PaymentEntity>,
        val questions: List<QuizQuestionEntity>,
        val flashcards: List<FlashcardEntity>,
        val notes: List<NoteEntity>,
        val certificates: List<CertificateEntity>,
        val notifications: List<NotificationEntity>
    )

    fun create(): Bundle {
        val school = SchoolEntity(
            id = SCHOOL_ID,
            name = "Instituto Bereano de Teologia",
            slug = "bereano",
            slogan = "Conhecimento bíblico para uma fé sólida.",
            email = "contato@bereano.demo",
            phone = "+258 84 000 0000",
            primaryColor = 0xFF14213D,
            secondaryColor = 0xFFD4A017
        )

        fun user(id: String, name: String, email: String, role: String, schoolId: String? = SCHOOL_ID): UserEntity {
            val salt = PasswordHasher.generateSalt()
            return UserEntity(
                id = id,
                schoolId = schoolId,
                name = name,
                email = email,
                passwordSalt = salt,
                passwordHash = PasswordHasher.hash("123456", salt),
                role = role
            )
        }

        val users = listOf(
            user(STUDENT_ID, "João Bereano", "aluno@bereano.demo", "STUDENT"),
            user(GUARDIAN_ID, "Maria Bereano", "responsavel@bereano.demo", "GUARDIAN"),
            user(TEACHER_ID, "Pr. Samuel Costa", "professor@bereano.demo", "TEACHER"),
            user(SECRETARY_ID, "Sara Machava", "secretaria@bereano.demo", "SECRETARY"),
            user(ADMIN_ID, "Ana Matola", "admin@bereano.demo", "SCHOOL_ADMIN"),
            user(OWNER_ID, "Dr. Elias Mucavele", "dono@bereano.demo", "SCHOOL_OWNER"),
            user(FINANCE_ID, "Marta Bila", "financeiro@bereano.demo", "FINANCE"),
            user(SUPER_ID, "Equipe Theos", "superadmin@theos.demo", "SUPER_ADMIN", null)
        )

        val courses = listOf(
            CourseEntity("course-systematic", SCHOOL_ID, TEACHER_ID, "teologia-sistematica", "Teologia Sistemática", "Uma visão organizada das principais doutrinas cristãs", "Estude Deus, Cristo, salvação, igreja e consumação com clareza, rigor bíblico e aplicação pastoral.", "Teologia Sistemática", "Intermediário", 48, 29900, 4.9, 284, accent = 0xFF375DFB, featured = true),
            CourseEntity("course-hermeneutics", SCHOOL_ID, TEACHER_ID, "hermeneutica-biblica", "Hermenêutica Bíblica", "Interprete as Escrituras com responsabilidade", "Contexto, gêneros literários, exegese e aplicação fiel.", "Hermenêutica", "Iniciante", 24, 18900, 4.8, 195, accent = 0xFF7A5AF8, featured = true),
            CourseEntity("course-history", SCHOOL_ID, TEACHER_ID, "historia-da-igreja", "História da Igreja", "Do Pentecostes aos movimentos contemporâneos", "Conheça concílios, reformas, avivamentos e personagens que marcaram a fé cristã.", "História da Igreja", "Iniciante", 32, 21900, 4.7, 162, accent = 0xFFF79009),
            CourseEntity("course-homiletics", SCHOOL_ID, TEACHER_ID, "homiletica", "Homilética", "Prepare sermões bíblicos, claros e transformadores", "Da exegese à comunicação: estrutura, ilustrações, aplicação e entrega.", "Homilética", "Intermediário", 20, 15900, 4.9, 139, accent = 0xFF12B76A),
            CourseEntity("course-greek", SCHOOL_ID, TEACHER_ID, "grego-biblico", "Introdução ao Grego Bíblico", "Primeiros passos no idioma do Novo Testamento", "Alfabeto, vocabulário, gramática e leitura orientada.", "Línguas Bíblicas", "Iniciante", 40, 34900, 4.8, 88, accent = 0xFF06AED4),
            CourseEntity("course-apologetics", SCHOOL_ID, TEACHER_ID, "apologetica-crista", "Apologética Cristã", "Defenda a fé com mansidão e consistência", "Razões para a fé, problema do mal, ressurreição e diálogo contemporâneo.", "Apologética", "Intermediário", 28, 24900, 4.9, 177, accent = 0xFFE04F9B),
            CourseEntity("course-salvation", SCHOOL_ID, TEACHER_ID, "doutrina-da-salvacao", "Doutrina da Salvação", "Graça, fé, justificação e santificação", "Uma jornada bíblica pela obra salvadora de Deus.", "Soteriologia", "Intermediário", 18, 14900, 4.8, 121, accent = 0xFF6172F3),
            CourseEntity("course-leadership", SCHOOL_ID, TEACHER_ID, "lideranca-pastoral", "Liderança Pastoral", "Cuidado, caráter e gestão no ministério", "Princípios para liderar pessoas e comunidades com integridade.", "Ministério Pastoral", "Avançado", 30, 27900, 4.7, 102, accent = 0xFFB54708)
        )

        val modules = listOf(
            ModuleEntity("mod-sys-1", "course-systematic", "1. Introdução à Teologia", 1),
            ModuleEntity("mod-sys-2", "course-systematic", "2. Doutrina de Deus", 2),
            ModuleEntity("mod-sys-3", "course-systematic", "3. Cristologia", 3),
            ModuleEntity("mod-sys-4", "course-systematic", "4. Soteriologia", 4),
            ModuleEntity("mod-herm-1", "course-hermeneutics", "1. Fundamentos da interpretação", 1),
            ModuleEntity("mod-hist-1", "course-history", "1. Igreja Antiga", 1),
            ModuleEntity("mod-hom-1", "course-homiletics", "1. Da exegese ao sermão", 1),
            ModuleEntity("mod-greek-1", "course-greek", "1. Alfabeto e pronúncia", 1),
            ModuleEntity("mod-apo-1", "course-apologetics", "1. Fundamentos da defesa da fé", 1),
            ModuleEntity("mod-sal-1", "course-salvation", "1. Graça e redenção", 1),
            ModuleEntity("mod-lead-1", "course-leadership", "1. Caráter do líder", 1)
        )

        fun lesson(id: String, moduleId: String, courseId: String, title: String, position: Int, type: String = "VIDEO", minutes: Int = 18, preview: Boolean = false, content: String): LessonEntity =
            LessonEntity(id, moduleId, courseId, title, "Uma aula objetiva, bíblica e aplicada.", type, position, minutes, content, isPreview = preview)

        val lessons = listOf(
            lesson("lesson-sys-1", "mod-sys-1", "course-systematic", "O que é teologia?", 1, preview = true, content = "Teologia é a reflexão ordenada sobre Deus, a sua revelação e a resposta humana. Ela não substitui a fé; ajuda a fé a compreender, confessar e viver aquilo que recebeu."),
            lesson("lesson-sys-2", "mod-sys-1", "course-systematic", "Por que estudar teologia?", 2, content = "Estudar teologia fortalece a adoração, protege contra erros, amadurece o serviço cristão e conecta doutrina com vida."),
            lesson("lesson-sys-3", "mod-sys-1", "course-systematic", "Fontes da teologia", 3, type = "TEXT", content = "A Escritura ocupa o lugar normativo. Tradição, razão e experiência servem como testemunhas e instrumentos, sempre avaliados pela Palavra."),
            lesson("lesson-sys-4", "mod-sys-1", "course-systematic", "Quiz: fundamentos", 4, type = "QUIZ", minutes = 10, content = "Avalie a compreensão dos conceitos introdutórios."),
            lesson("lesson-sys-5", "mod-sys-2", "course-systematic", "A existência de Deus", 1, content = "A fé cristã parte do Deus que se dá a conhecer na criação, na história e de modo culminante em Cristo."),
            lesson("lesson-sys-6", "mod-sys-2", "course-systematic", "Atributos incomunicáveis", 2, content = "Eternidade, independência, imutabilidade e infinitude apontam para a singularidade de Deus."),
            lesson("lesson-sys-7", "mod-sys-2", "course-systematic", "Atributos comunicáveis", 3, content = "Amor, justiça, santidade, bondade e sabedoria são refletidos de modo finito nas criaturas."),
            lesson("lesson-sys-8", "mod-sys-2", "course-systematic", "A Trindade", 4, type = "AUDIO", content = "Um só Deus em três pessoas: Pai, Filho e Espírito Santo, iguais em divindade e distintos em relação."),
            lesson("lesson-sys-9", "mod-sys-3", "course-systematic", "A pessoa de Cristo", 1, content = "Jesus Cristo é plenamente Deus e plenamente homem, uma pessoa em duas naturezas sem confusão nem separação."),
            lesson("lesson-sys-10", "mod-sys-3", "course-systematic", "A obra de Cristo", 2, content = "Vida obediente, morte substitutiva, ressurreição, ascensão e intercessão formam uma obra indivisível de redenção."),
            lesson("lesson-sys-11", "mod-sys-4", "course-systematic", "Graça e fé", 1, content = "A salvação é dom de Deus, recebida pela fé, produzindo uma vida renovada e frutífera."),
            lesson("lesson-sys-12", "mod-sys-4", "course-systematic", "Justificação e santificação", 2, type = "ASSIGNMENT", content = "Compare a declaração de justiça em Cristo com o processo de transformação pelo Espírito."),
            lesson("lesson-herm-1", "mod-herm-1", "course-hermeneutics", "Contexto antes do texto", 1, preview = true, content = "Ler bem começa por reconhecer autor, audiência, ocasião, género e fluxo argumentativo."),
            lesson("lesson-hist-1", "mod-hist-1", "course-history", "Comunidades do primeiro século", 1, preview = true, content = "A igreja cresceu em meio a diversidade cultural, perseguição e intensa missão."),
            lesson("lesson-hom-1", "mod-hom-1", "course-homiletics", "A ideia central do sermão", 1, preview = true, content = "Um sermão claro comunica uma ideia bíblica central com propósito definido."),
            lesson("lesson-greek-1", "mod-greek-1", "course-greek", "Conhecendo o alfabeto", 1, preview = true, content = "Reconheça as letras gregas e pratique a leitura em voz alta."),
            lesson("lesson-apo-1", "mod-apo-1", "course-apologetics", "Fé e razão", 1, preview = true, content = "A fé cristã não rejeita a razão; convida a mente a examinar evidências dentro de uma visão coerente do mundo."),
            lesson("lesson-sal-1", "mod-sal-1", "course-salvation", "A iniciativa da graça", 1, preview = true, content = "Deus toma a iniciativa da redenção e chama o ser humano a responder com arrependimento e fé."),
            lesson("lesson-lead-1", "mod-lead-1", "course-leadership", "Caráter antes da plataforma", 1, preview = true, content = "Liderança cristã começa no caráter, no serviço e na responsabilidade diante de Deus e das pessoas.")
        )

        val questions = listOf(
            QuizQuestionEntity("q1", "lesson-sys-4", "Qual é a fonte normativa da teologia cristã?", "Tradição|Experiência|Escritura|Cultura", 2, "A Escritura é a norma principal; as demais fontes são avaliadas à sua luz."),
            QuizQuestionEntity("q2", "lesson-sys-4", "O estudo teológico deve conduzir principalmente a quê?", "Orgulho intelectual|Adoração e vida fiel|Debate permanente|Isolamento", 1, "Conhecimento de Deus deve formar adoração, caráter e serviço."),
            QuizQuestionEntity("q3", "lesson-sys-4", "Teologia sistemática organiza doutrinas de forma temática.", "Verdadeiro|Falso", 0, "Ela reúne o ensino bíblico por temas e relações doutrinárias.")
        )

        val flashcards = listOf(
            FlashcardEntity("fc1", "course-systematic", "O que é teologia sistemática?", "Organização coerente do ensino bíblico por temas doutrinários."),
            FlashcardEntity("fc2", "course-systematic", "O que significa Trindade?", "Um só Deus em três pessoas: Pai, Filho e Espírito Santo."),
            FlashcardEntity("fc3", "course-systematic", "Diferença entre justificação e santificação", "Justificação é a declaração de justiça em Cristo; santificação é a transformação progressiva do crente."),
            FlashcardEntity("fc4", "course-systematic", "Cristologia", "Área da teologia que estuda a pessoa e a obra de Jesus Cristo."),
            FlashcardEntity("fc5", "course-systematic", "Soteriologia", "Área da teologia que estuda a salvação.")
        )

        val enrollments = listOf(
            EnrollmentEntity(STUDENT_ID, "course-systematic", progress = 0.42f, completedLessonIds = "lesson-sys-1,lesson-sys-2,lesson-sys-3,lesson-sys-4,lesson-sys-5", lastLessonId = "lesson-sys-6"),
            EnrollmentEntity(STUDENT_ID, "course-hermeneutics", progress = 0.18f, completedLessonIds = "", lastLessonId = "lesson-herm-1")
        )

        val payments = listOf(
            PaymentEntity("payment-1", SCHOOL_ID, STUDENT_ID, "course-systematic", 29900, "APPROVED", "Cartão"),
            PaymentEntity("payment-2", SCHOOL_ID, STUDENT_ID, "course-hermeneutics", 18900, "APPROVED", "Transferência")
        )

        val notes = listOf(
            NoteEntity("note-1", STUDENT_ID, "course-systematic", "lesson-sys-1", "Teologia e adoração", "O estudo deve terminar em adoração e obediência, não apenas em informação.", "teologia,adoração", pinned = true)
        )

        val certificates = listOf(
            CertificateEntity("cert-demo", STUDENT_ID, "course-history", CertificateCodeGenerator.generate(), System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
        )

        val notifications = listOf(
            NotificationEntity("n1", STUDENT_ID, "Nova aula disponível", "A aula “Atributos incomunicáveis” já está liberada."),
            NotificationEntity("n2", STUDENT_ID, "Revisão de flashcards", "Você tem 5 cartões prontos para revisar."),
            NotificationEntity("n3", ADMIN_ID, "Nova matrícula", "Um novo estudante matriculou-se em Teologia Sistemática."),
            NotificationEntity("n4", TEACHER_ID, "Tarefa enviada", "Há uma nova tarefa aguardando avaliação."),
            NotificationEntity("n5", FINANCE_ID, "Pagamento pendente", "Uma transação requer conferência manual.")
        )

        return Bundle(listOf(school), users, courses, modules, lessons, enrollments, payments, questions, flashcards, notes, certificates, notifications)
    }
}
