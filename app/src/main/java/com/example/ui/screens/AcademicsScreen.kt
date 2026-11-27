package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AcademicResult
import com.example.domain.AdmissionApplication
import com.example.domain.AdmissionStatus
import com.example.domain.AttendanceStatus
import com.example.domain.CbtExam
import com.example.domain.GradingEngine
import com.example.domain.ReferenceCatalog
import com.example.domain.Student
import com.example.domain.Tenant
import com.example.domain.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.state.TenantWorkspaceData
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueRaysCobalt
import com.example.ui.theme.BlueRaysCyan
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AcademicsScreen(
    workspace: TenantWorkspaceData,
    activeRole: UserRole,
    onSubmitAdmission: (String, String, String, String, String, String, String, String) -> Unit,
    onEnrollApplicant: (AdmissionApplication, String, String) -> Unit,
    onMarkAttendance: (Student, String, AttendanceStatus, String) -> Unit,
    onSaveResult: (AcademicResult?, Student, String, Double, Double, String, String, Boolean, String) -> Unit,
    onSubmitCbtAttempt: (CbtExam, Double) -> Unit
) {
    val tenant = workspace.tenant
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Students SIS", "Admissions", "Attendance", "Results & Report", "CBT Engine")

    var searchQuery by remember { mutableStateOf("") }
    var inspectingStudent by remember { mutableStateOf<Student?>(null) }
    var showAdmissionDialog by remember { mutableStateOf(false) }
    var editingResultPair by remember { mutableStateOf<Pair<Student, AcademicResult?>?>(null) }
    var reportCardStudent by remember { mutableStateOf<Student?>(null) }
    var activeCbtExam by remember { mutableStateOf<CbtExam?>(null) }

    if (inspectingStudent != null || showAdmissionDialog || editingResultPair != null || reportCardStudent != null || activeCbtExam != null) {
        BackHandler {
            inspectingStudent = null
            showAdmissionDialog = false
            editingResultPair = null
            reportCardStudent = null
            activeCbtExam = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val filtered = workspace.students.filter {
                    searchQuery.isBlank() ||
                        it.fullName.contains(searchQuery, ignoreCase = true) ||
                        it.admissionNo.contains(searchQuery, ignoreCase = true) ||
                        it.className.contains(searchQuery, ignoreCase = true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text("Search students by name, ID, or class...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filtered, key = { it.id }) { student ->
                        StudentSisCard(student = student, onClick = { inspectingStudent = student })
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAdmissionDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("new_admission_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("New Online Admission Application")
                        }
                    }
                    items(workspace.admissions, key = { it.id }) { app ->
                        AdmissionPipelineCard(
                            app = app,
                            canApprove = activeRole in setOf(UserRole.SCHOOL_ADMIN, UserRole.SUPER_ADMIN, UserRole.PRINCIPAL),
                            onEnroll = { onEnrollApplicant(app, "FEMALE", "${tenant.state} Main Campus") }
                        )
                    }
                }
            }

            2 -> {
                val dateIso = "2026-11-27"
                val todayMap = workspace.attendance
                    .filter { it.dateIso == dateIso }
                    .associateBy { it.studentId }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Offline-First Roll Call ($dateIso) • Queued updates automatically sync to ${tenant.domain} when online.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    items(workspace.students, key = { it.id }) { student ->
                        val currentStatus = todayMap[student.id]?.status?.let { AttendanceStatus.safeParse(it) }
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${student.className} • Cumulative: ${student.attendancePercent}%", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (currentStatus != null) {
                                        StatusPill(
                                            text = currentStatus.label,
                                            containerColor = if (currentStatus == AttendanceStatus.PRESENT) EmeraldSoft else AmberSoft,
                                            contentColor = if (currentStatus == AttendanceStatus.PRESENT) EmeraldSuccess else AmberWarning
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AttendanceStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = currentStatus == st,
                                            onClick = { onMarkAttendance(student, dateIso, st, "") },
                                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                val canEditResults = activeRole in setOf(UserRole.SCHOOL_ADMIN, UserRole.SUPER_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = BlueRaysNavy)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Grading Engine: ${tenant.gradingSystemName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "Weighting: CA ${tenant.caWeightPercent}% + Exam ${tenant.examWeightPercent}% • Locked results enforce audit amendment reasons.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BlueRaysCyan
                                )
                            }
                        }
                    }
                    if (canEditResults && workspace.students.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { editingResultPair = workspace.students.first() to null },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Record New CA & Exam Score")
                            }
                        }
                    }
                    items(workspace.results, key = { it.id }) { res ->
                        ResultCard(
                            result = res,
                            canEdit = canEditResults,
                            onEdit = {
                                val stu = workspace.students.firstOrNull { it.id == res.studentId } ?: workspace.students.firstOrNull()
                                if (stu != null) editingResultPair = stu to res
                            },
                            onViewReportCard = {
                                val stu = workspace.students.firstOrNull { it.id == res.studentId } ?: workspace.students.firstOrNull()
                                if (stu != null) reportCardStudent = stu
                            }
                        )
                    }
                }
            }

            4 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(workspace.cbtExams, key = { it.id }) { exam ->
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusPill(exam.status, EmeraldSoft, EmeraldSuccess)
                                }
                                Text(
                                    "${exam.subject} • ${exam.className} • ${exam.durationMinutes} mins • ${exam.questions.size} questions",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Attempts: ${exam.totalAttempts} • Latest Score: ${exam.lastScorePercent.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BlueRaysCobalt
                                )
                                Button(
                                    onClick = { activeCbtExam = exam },
                                    enabled = exam.parsedQuestions().isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_cbt_${exam.id}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Launch Timed CBT Examination")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingStudent?.let { stu ->
        AlertDialog(
            onDismissRequest = { inspectingStudent = null },
            title = { Text(stu.fullName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Admission No: ${stu.admissionNo}", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                    Text("Class: ${stu.className} (${stu.campus})")
                    Text("Gender: ${stu.gender} • House: ${stu.house}")
                    Text("Origin: ${stu.lga}, ${stu.stateOfOrigin} (${stu.nationality})")
                    Text("Hostel: ${stu.hostel}")
                    Text("Transport: ${stu.transportRoute}")
                    Text("Guardian: ${stu.guardianName} (${stu.guardianPhone})")
                    Text("Attendance: ${stu.attendancePercent}% • Academic Avg: ${stu.averageScore}%")
                }
            },
            confirmButton = {
                Button(onClick = {
                    reportCardStudent = stu
                    inspectingStudent = null
                }) { Text("Report Card") }
            },
            dismissButton = {
                TextButton(onClick = { inspectingStudent = null }) { Text("Close") }
            }
        )
    }

    if (showAdmissionDialog) {
        NewAdmissionDialog(
            onDismiss = { showAdmissionDialog = false },
            onSubmit = { name, cls, parent, phone, email, state, lga, notes ->
                onSubmitAdmission(name, cls, parent, phone, email, state, lga, notes)
                showAdmissionDialog = false
            }
        )
    }

    editingResultPair?.let { (defaultStudent, existing) ->
        EditResultDialog(
            tenant = tenant,
            students = workspace.students,
            initialStudent = defaultStudent,
            existingResult = existing,
            onDismiss = { editingResultPair = null },
            onSave = { stu, sub, ca, exam, tc, pc, locked, reason ->
                onSaveResult(existing, stu, sub, ca, exam, tc, pc, locked, reason)
                editingResultPair = null
            }
        )
    }

    reportCardStudent?.let { stu ->
        ReportCardDialog(
            tenant = tenant,
            student = stu,
            results = workspace.results.filter { it.studentId == stu.id },
            onDismiss = { reportCardStudent = null }
        )
    }

    activeCbtExam?.let { exam ->
        LiveCbtRunnerDialog(
            exam = exam,
            onDismiss = { activeCbtExam = null },
            onComplete = { scorePercent ->
                onSubmitCbtAttempt(exam, scorePercent)
                activeCbtExam = null
            }
        )
    }
}

@Composable
private fun StudentSisCard(student: Student, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${student.admissionNo} • ${student.className}", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                Text("${student.stateOfOrigin} (${student.lga}) • ${student.campus}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill("${student.attendancePercent}% Att", EmeraldSoft, EmeraldSuccess)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Avg ${student.averageScore}%", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AdmissionPipelineCard(
    app: AdmissionApplication,
    canApprove: Boolean,
    onEnroll: () -> Unit
) {
    val isEnrolled = app.status == AdmissionStatus.ENROLLED.name
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.applicantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Target: ${app.targetClass} • ${app.lga}, ${app.stateOfOrigin}", style = MaterialTheme.typography.bodyMedium)
                }
                StatusPill(
                    text = app.status,
                    containerColor = if (isEnrolled) EmeraldSoft else AmberSoft,
                    contentColor = if (isEnrolled) EmeraldSuccess else AmberWarning
                )
            }
            Text("Guardian: ${app.parentName} (${app.parentPhone})", style = MaterialTheme.typography.labelSmall)
            if (app.notes.isNotBlank()) {
                Text(app.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canApprove && !isEnrolled) {
                Button(
                    onClick = onEnroll,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Approve & Enroll (Generate Student ID)")
                }
            }
        }
    }
}

@Composable
private fun ResultCard(
    result: AcademicResult,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onViewReportCard: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${result.studentName} — ${result.subject}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${result.className} • ${result.term} (${result.session})", style = MaterialTheme.typography.labelSmall)
                }
                StatusPill(
                    text = "${result.grade} (${result.totalScore.roundToInt()}%)",
                    containerColor = EmeraldSoft,
                    contentColor = EmeraldSuccess
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CA: ${result.caScore.roundToInt()} | Exam: ${result.examScore.roundToInt()} | ${result.remark}", style = MaterialTheme.typography.bodyMedium)
                Icon(
                    imageVector = if (result.resultLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = if (result.resultLocked) "Result locked" else "Result unlocked",
                    tint = if (result.resultLocked) AmberWarning else EmeraldSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onViewReportCard, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Report Card")
                }
                if (canEdit) {
                    Button(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(if (result.resultLocked) "Amend" else "Edit")
                    }
                }
            }
        }
    }
}

@Composable
private fun NewAdmissionDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String, String) -> Unit
) {
    var applicant by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf("JSS1") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("+23480") }
    var parentEmail by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("Lagos") }
    var lga by remember { mutableStateOf("Ikeja") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Online Admission Application") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = applicant, onValueChange = { applicant = it }, label = { Text("Applicant Full Name") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Nursery 2", "Primary 1", "JSS1", "JSS2", "SS1 Science"), key = { it }) { cls ->
                        FilterChip(selected = targetClass == cls, onClick = { targetClass = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent / Guardian Name") }, singleLine = true)
                OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Guardian Phone") }, singleLine = true)
                OutlinedTextField(value = parentEmail, onValueChange = { parentEmail = it }, label = { Text("Guardian Email") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Lagos", "FCT Abuja", "Rivers", "Oyo", "Kano", "Enugu"), key = { it }) { st ->
                        FilterChip(
                            selected = state == st,
                            onClick = {
                                state = st
                                lga = ReferenceCatalog.nigerianStatesWithSampleLgas[st]?.firstOrNull() ?: st
                            },
                            label = { Text(st) }
                        )
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Screening / Medical Notes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (applicant.isNotBlank() && parentName.isNotBlank()) {
                    onSubmit(applicant, targetClass, parentName, parentPhone, parentEmail, state, lga, notes)
                }
            }) { Text("Submit Application") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditResultDialog(
    tenant: Tenant,
    students: List<Student>,
    initialStudent: Student,
    existingResult: AcademicResult?,
    onDismiss: () -> Unit,
    onSave: (Student, String, Double, Double, String, String, Boolean, String) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(initialStudent) }
    var subject by remember { mutableStateOf(existingResult?.subject ?: "Mathematics") }
    var caText by remember { mutableStateOf((existingResult?.caScore ?: 32.0).toInt().toString()) }
    var examText by remember { mutableStateOf((existingResult?.examScore ?: 50.0).toInt().toString()) }
    var teacherComment by remember { mutableStateOf(existingResult?.teacherComment ?: "Strong mastery of core concepts.") }
    var principalComment by remember { mutableStateOf(existingResult?.principalComment ?: "Promoted with commendation.") }
    var locked by remember { mutableStateOf(existingResult?.resultLocked ?: false) }
    var amendmentReason by remember { mutableStateOf("") }

    val caVal = caText.toDoubleOrNull() ?: 0.0
    val examVal = examText.toDoubleOrNull() ?: 0.0
    val preview = GradingEngine.evaluate(caVal + examVal, tenant.gradingSystemName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingResult == null) "Record Academic Result" else "Update / Amend Result") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existingResult == null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students, key = { it.id }) { s ->
                            FilterChip(selected = s.id == selectedStudent.id, onClick = { selectedStudent = s }, label = { Text(s.fullName) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReferenceCatalog.subjects.take(5), key = { it }) { sub ->
                            FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
                        }
                    }
                } else {
                    Text("${selectedStudent.fullName} — $subject", style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caText,
                        onValueChange = { caText = it },
                        label = { Text("CA (/${tenant.caWeightPercent})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = examText,
                        onValueChange = { examText = it },
                        label = { Text("Exam (/${tenant.examWeightPercent})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Computed: ${(caVal + examVal).roundToInt()}% -> ${preview.grade} (${preview.remark})", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                OutlinedTextField(value = teacherComment, onValueChange = { teacherComment = it }, label = { Text("Teacher Remark") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Lock Result After Publish", style = MaterialTheme.typography.labelLarge)
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
                if (existingResult?.resultLocked == true) {
                    OutlinedTextField(
                        value = amendmentReason,
                        onValueChange = { amendmentReason = it },
                        label = { Text("Mandatory Amendment Reason (Locked)") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(selectedStudent, subject, caVal, examVal, teacherComment, principalComment, locked, amendmentReason)
            }) { Text("Save Result") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReportCardDialog(
    tenant: Tenant,
    student: Student,
    results: List<AcademicResult>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Official Term Report Card") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = BlueRaysNavy, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(tenant.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${tenant.motto} • ${tenant.currentTerm} ${tenant.academicSession}", style = MaterialTheme.typography.labelSmall, color = BlueRaysCyan)
                    }
                }
                Text("${student.fullName} (${student.admissionNo})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Class: ${student.className} • Attendance: ${student.attendancePercent}%", style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider()
                if (results.isEmpty()) {
                    Text("No subject scores posted yet for this term.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    results.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(r.subject, style = MaterialTheme.typography.labelLarge)
                            Text("CA ${r.caScore.toInt()} + Ex ${r.examScore.toInt()} = ${r.totalScore.toInt()} (${r.grade})", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                        }
                    }
                }
                HorizontalDivider()
                Text("Principal: ${tenant.principalName}", style = MaterialTheme.typography.labelMedium)
                Text("Next Term Resumption: 11 Jan 2027 • Digitally Signed by BlueRays OS", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun LiveCbtRunnerDialog(
    exam: CbtExam,
    onDismiss: () -> Unit,
    onComplete: (Double) -> Unit
) {
    val questions = remember(exam.id) { exam.parsedQuestions() }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var remainingSeconds by remember { mutableIntStateOf((exam.durationMinutes.toInt().coerceAtLeast(1)) * 60) }
    var submittedScore by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(exam.id, submittedScore) {
        if (submittedScore == null) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            }
            // Auto-submit when timer expires
            val correct = questions.indices.count { idx -> selectedAnswers[idx] == questions[idx].correctIndex.toInt() }
            val pct = if (questions.isEmpty()) 0.0 else (correct * 100.0) / questions.size
            submittedScore = pct
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(exam.subject + " CBT", style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    text = String.format("%02d:%02d", mins, secs),
                    containerColor = CrimsonSoft,
                    contentColor = Color(0xFF991B1B)
                )
            }
        },
        text = {
            if (submittedScore != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                        Text("Auto-Marked Score: ${submittedScore!!.roundToInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                    }
                    questions.forEachIndexed { idx, q ->
                        val picked = selectedAnswers[idx]
                        val right = q.correctIndex.toInt()
                        Text(
                            text = "Q${idx + 1}: ${if (picked == right) "Correct" else "Missed (Ans: ${q.options.getOrNull(right).orEmpty()})"} — ${q.explanation}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(questions.indices.toList()) { qIdx ->
                        val q = questions[qIdx]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Text("Q${qIdx + 1}. ${q.prompt}", style = MaterialTheme.typography.labelLarge)
                            q.options.forEachIndexed { optIdx, opt ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedAnswers[qIdx] = optIdx }
                                ) {
                                    RadioButton(
                                        selected = selectedAnswers[qIdx] == optIdx,
                                        onClick = { selectedAnswers[qIdx] = optIdx }
                                    )
                                    Text(opt, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submittedScore != null) {
                Button(onClick = { onComplete(submittedScore!!) }) {
                    Text("Save Official CBT Result")
                }
            } else {
                Button(onClick = {
                    val correct = questions.indices.count { idx -> selectedAnswers[idx] == questions[idx].correctIndex.toInt() }
                    val pct = if (questions.isEmpty()) 0.0 else (correct * 100.0) / questions.size
                    submittedScore = pct
                }) {
                    Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Submit CBT")
                }
            }
        },
        dismissButton = {
            if (submittedScore == null) {
                TextButton(onClick = onDismiss) { Text("Exit") }
            }
        }
    )
}
