package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.GeneratedCbtQuiz
import com.example.domain.AiApprovalStatus
import com.example.domain.ReferenceCatalog
import com.example.domain.UserRole
import com.example.ui.components.AiSafetyNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.state.AiGenState
import com.example.ui.state.ChatMessage
import com.example.ui.state.TenantWorkspaceData
import com.example.ui.theme.BlueRaysCobalt
import com.example.ui.theme.BlueRaysCyan
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun AiCenterScreen(
    workspace: TenantWorkspaceData,
    activeRole: UserRole,
    aiGenState: AiGenState,
    chatMessages: List<ChatMessage>,
    chatStreaming: Boolean,
    onGenerateLessonNote: (String, String, String, Int, String) -> Unit,
    onGenerateCbtQuiz: (String, String, String, String, Int) -> Unit,
    onApproveLesson: (String, String, String, String) -> Unit,
    onPublishAiCbt: (String, String, GeneratedCbtQuiz) -> Unit,
    onSendChatPrompt: (String) -> Unit,
    onResetAiState: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Lesson Note", "CBT Generator", "AI Assistant", "Saved Drafts")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AiSafetyNoticeBanner()
            }

            when (selectedTab) {
                0 -> item {
                    LessonNoteGeneratorPanel(
                        aiGenState = aiGenState,
                        onGenerate = onGenerateLessonNote,
                        onApproveAndSave = onApproveLesson,
                        onReset = onResetAiState
                    )
                }
                1 -> item {
                    CbtGeneratorPanel(
                        aiGenState = aiGenState,
                        onGenerate = onGenerateCbtQuiz,
                        onPublishToCbt = onPublishAiCbt,
                        onReset = onResetAiState
                    )
                }
                2 -> {
                    item {
                        AiAssistantPromptBar(
                            activeRole = activeRole,
                            chatStreaming = chatStreaming,
                            onSend = onSendChatPrompt
                        )
                    }
                    items(chatMessages) { msg ->
                        ChatBubble(msg)
                    }
                }
                3 -> {
                    if (workspace.aiArtifacts.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text("No AI Artifacts Saved Yet", style = MaterialTheme.typography.titleMedium)
                                    Text("Generate a Lesson Note or CBT Quiz and approve it to store an auditable curriculum record.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    } else {
                        items(workspace.aiArtifacts, key = { it.id }) { artifact ->
                            Card(shape = RoundedCornerShape(16.dp)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(artifact.topic, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            text = AiApprovalStatus.safeParse(artifact.approvalStatus).label,
                                            containerColor = EmeraldSoft,
                                            contentColor = EmeraldSuccess
                                        )
                                    }
                                    Text("${artifact.subject} • ${artifact.className}", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                                    Text(artifact.content.take(400) + if (artifact.content.length > 400) "..." else "", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonNoteGeneratorPanel(
    aiGenState: AiGenState,
    onGenerate: (String, String, String, Int, String) -> Unit,
    onApproveAndSave: (String, String, String, String) -> Unit,
    onReset: () -> Unit
) {
    var subject by remember { mutableStateOf("Physics") }
    var className by remember { mutableStateOf("SS2 Science") }
    var topic by remember { mutableStateOf("Newton's Laws of Motion") }
    var curriculum by remember { mutableStateOf("Nigerian NERDC / WAEC") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = BlueRaysCobalt)
                    Text("AI Lesson Note Generator", style = MaterialTheme.typography.titleMedium)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReferenceCatalog.subjects.take(6), key = { it }) { sub ->
                        FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
                    }
                }
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Class / Grade") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Lesson Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = curriculum,
                    onValueChange = { curriculum = it },
                    label = { Text("Curriculum Standard") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onGenerate(subject, className, topic, 45, curriculum) },
                    enabled = aiGenState !is AiGenState.Loading && topic.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_lesson_note_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Generate Lesson Note with Gemini")
                }
            }
        }

        when (aiGenState) {
            is AiGenState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.size(10.dp))
                    Text("BlueRays AI is drafting your lesson note...")
                }
            }
            is AiGenState.LessonSuccess -> {
                var editableText by remember(aiGenState.text) { mutableStateOf(aiGenState.text) }
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusPill("AI DRAFT — REVIEW & EDIT BEFORE PUBLISHING", Color(0xFFFEF3C7), Color(0xFF92400E))
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { editableText = it },
                            label = { Text("Educator Review & Edit") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onApproveAndSave(aiGenState.subject, aiGenState.className, aiGenState.topic, editableText)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Approve & Publish")
                            }
                            OutlinedButton(onClick = onReset) { Text("Discard") }
                        }
                    }
                }
            }
            is AiGenState.Error -> {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(aiGenState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun CbtGeneratorPanel(
    aiGenState: AiGenState,
    onGenerate: (String, String, String, String, Int) -> Unit,
    onPublishToCbt: (String, String, GeneratedCbtQuiz) -> Unit,
    onReset: () -> Unit
) {
    var subject by remember { mutableStateOf("Mathematics") }
    var className by remember { mutableStateOf("JSS2") }
    var topic by remember { mutableStateOf("Linear Equations & Algebra") }
    var difficulty by remember { mutableStateOf("Intermediate (WAEC Foundation)") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Quiz, contentDescription = null, tint = BlueRaysCobalt)
                    Text("AI CBT Exam Question Generator", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = difficulty, onValueChange = { difficulty = it }, label = { Text("Difficulty") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = { onGenerate(subject, className, topic, difficulty, 5) },
                    enabled = aiGenState !is AiGenState.Loading && topic.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_cbt_quiz_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Generate 5 Structured CBT Questions")
                }
            }
        }

        when (aiGenState) {
            is AiGenState.Loading -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is AiGenState.CbtSuccess -> {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(aiGenState.quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        aiGenState.quiz.questions.forEachIndexed { idx, q ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Text("Q${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.labelLarge)
                                q.options.forEachIndexed { oIdx, opt ->
                                    val prefix = if (oIdx == q.correctIndex) "[Answer] " else " - "
                                    Text("$prefix$opt", style = MaterialTheme.typography.bodyMedium, color = if (oIdx == q.correctIndex) EmeraldSuccess else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPublishToCbt(aiGenState.subject, aiGenState.className, aiGenState.quiz) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Approve & Publish to CBT")
                            }
                            OutlinedButton(onClick = onReset) { Text("Clear") }
                        }
                    }
                }
            }
            is AiGenState.Error -> {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(aiGenState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun AiAssistantPromptBar(
    activeRole: UserRole,
    chatStreaming: Boolean,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Show students with attendance below 75%.",
        "How much school fees remain outstanding?",
        "Draft a parent announcement about resumption."
    )

    Card(shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Psychology, contentDescription = null, tint = BlueRaysCyan)
                Text("BlueRays AI Assistant (${activeRole.label} Scope)", style = MaterialTheme.typography.titleMedium)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(quickPrompts) { sample ->
                    FilterChip(
                        selected = false,
                        onClick = { if (!chatStreaming) onSend(sample) },
                        label = { Text(sample.take(34) + "...") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask BlueRays AI within your permissions...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank() && !chatStreaming) {
                            onSend(input)
                            input = ""
                        }
                    },
                    enabled = !chatStreaming && input.isNotBlank(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = BlueRaysCobalt)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val bg = if (message.isUser) BlueRaysNavy else MaterialTheme.colorScheme.surface
    val fg = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = if (message.isUser) "You" else "BlueRays AI",
                style = MaterialTheme.typography.labelSmall,
                color = if (message.isUser) BlueRaysCyan else BlueRaysCobalt,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message.text.ifBlank { if (message.isStreaming) "Thinking..." else "" },
                style = MaterialTheme.typography.bodyMedium,
                color = fg
            )
        }
    }
}
