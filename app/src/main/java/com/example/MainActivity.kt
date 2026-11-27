package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.BlueRaysAiService
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.SchoolRepository
import com.example.security.configureAppCheck
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.StatusPill
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.AiCenterScreen
import com.example.ui.screens.CampusOperationsScreen
import com.example.ui.screens.EmptyTenantOnboardingView
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SchoolOnboardingWizardDialog
import com.example.ui.state.SchoolViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.BlueRaysCyan
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.BlueRaysSchoolTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            BlueRaysSchoolTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BlueRaysAppRoot()
                }
            }
        }
    }
}

@Composable
fun BlueRaysAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = CredentialManager.create(context),
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedSchoolOsShell(
                currentUserId = user.uid,
                userEmail = user.email ?: "educator@blueraysschool.com"
            )
        }
    }
}

private data class NavDestination(
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedSchoolOsShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SchoolViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SchoolViewModel(
                    repository = SchoolRepository(db),
                    aiService = BlueRaysAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val tenantsState by viewModel.tenantsState.collectAsStateWithLifecycle()
    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val selectedChildId by viewModel.selectedChildId.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatStreaming by viewModel.chatStreaming.collectAsStateWithLifecycle()

    val isOnline = rememberNetworkConnectivityState(context)
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableIntStateOf(0) }
    var showOnboardingWizard by remember { mutableStateOf(false) }

    if (currentTab != 0 && !showOnboardingWizard) {
        BackHandler { currentTab = 0 }
    }
    if (showOnboardingWizard) {
        BackHandler { showOnboardingWizard = false }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val destinations = remember {
        listOf(
            NavDestination("Home", Icons.Default.Home, "nav_home"),
            NavDestination("Academics", Icons.Default.School, "nav_academics"),
            NavDestination("Finance", Icons.Default.AccountBalanceWallet, "nav_finance"),
            NavDestination("AI Center", Icons.Default.AutoAwesome, "nav_ai"),
            NavDestination("Campus", Icons.Default.Business, "nav_campus")
        )
    }

    val allTenants = (tenantsState as? UiState.Success)?.data.orEmpty()
    val activeWorkspace = (workspaceState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BlueRaysNavy,
                        titleContentColor = androidx.compose.ui.graphics.Color.White
                    ),
                    title = {
                        Column {
                            Text(
                                text = activeWorkspace?.tenant?.name ?: "BlueRays School OS™",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "BlueRays Tech Hub® • ${activeRole.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueRaysCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        ConnectivityBadge(isOnline = isOnline)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail && activeWorkspace != null) {
                    NavigationBar {
                        destinations.forEachIndexed { idx, dest ->
                            NavigationBarItem(
                                selected = currentTab == idx,
                                onClick = { currentTab = idx },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && activeWorkspace != null) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEachIndexed { idx, dest ->
                            NavigationRailItem(
                                selected = currentTab == idx,
                                onClick = { currentTab = idx },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val wState = workspaceState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = BlueRaysCyan)
                                Spacer(modifier = Modifier.size(12.dp))
                                Text("Loading isolated school workspace...")
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                StatusPill("Workspace Error", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.size(12.dp))
                                Text(wState.message, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.size(16.dp))
                                Button(onClick = { viewModel.seedDemoSchools() }) {
                                    Text("Retry / Provision Demo Sandbox")
                                }
                            }
                        }

                        is UiState.Success -> {
                            val workspace = wState.data
                            if (workspace == null) {
                                EmptyTenantOnboardingView(
                                    onSeedDemo = { viewModel.seedDemoSchools() },
                                    onOpenOnboardingWizard = { showOnboardingWizard = true },
                                    isBusy = isBusy
                                )
                            } else {
                                when (currentTab) {
                                    0 -> HomeDashboardScreen(
                                        workspace = workspace,
                                        allTenants = allTenants,
                                        activeRole = activeRole,
                                        selectedChildId = selectedChildId,
                                        onSelectChild = viewModel::selectChild,
                                        onNavigateToTab = { currentTab = it },
                                        onSwitchTenant = viewModel::selectTenant,
                                        onOpenOnboardingWizard = { showOnboardingWizard = true }
                                    )

                                    1 -> AcademicsScreen(
                                        workspace = workspace,
                                        activeRole = activeRole,
                                        onSubmitAdmission = { appName, cls, pName, pPhone, pEmail, st, lga, notes ->
                                            viewModel.submitAdmission(workspace.tenant.id, appName, cls, pName, pPhone, pEmail, st, lga, notes)
                                        },
                                        onEnrollApplicant = { app, gender, campus ->
                                            viewModel.enrollApplicant(workspace.tenant.id, app, gender, campus)
                                        },
                                        onMarkAttendance = { stu, dateIso, status, reason ->
                                            viewModel.markAttendance(workspace.tenant.id, stu, dateIso, status, reason)
                                        },
                                        onSaveResult = { existing, stu, sub, ca, exam, tc, pc, locked, reason ->
                                            viewModel.saveResult(workspace.tenant, existing, stu, sub, ca, exam, tc, pc, locked, reason)
                                        },
                                        onSubmitCbtAttempt = { exam, score ->
                                            viewModel.submitCbtAttempt(workspace.tenant.id, exam, score)
                                        }
                                    )

                                    2 -> FinanceScreen(
                                        workspace = workspace,
                                        activeRole = activeRole,
                                        onCreateInvoice = { stu, title, curr, amt ->
                                            viewModel.createInvoice(workspace.tenant, stu, title, curr, amt)
                                        },
                                        onSettleInvoice = { inv, gw, payCurr, amt, ref ->
                                            viewModel.settleInvoice(workspace.tenant, inv, gw, payCurr, amt, ref)
                                        },
                                        onUpdateDisplayCurrency = { newCurr ->
                                            viewModel.updateTenantConfig(
                                                workspace.tenant.id,
                                                newCurr,
                                                workspace.tenant.gradingSystemName,
                                                workspace.tenant.caWeightPercent.toInt()
                                            )
                                        }
                                    )

                                    3 -> AiCenterScreen(
                                        workspace = workspace,
                                        activeRole = activeRole,
                                        aiGenState = aiGenState,
                                        chatMessages = chatMessages,
                                        chatStreaming = chatStreaming,
                                        onGenerateLessonNote = { sub, cls, topic, dur, curr ->
                                            viewModel.generateLessonNote(workspace.tenant, sub, cls, topic, dur, curr)
                                        },
                                        onGenerateCbtQuiz = { sub, cls, topic, diff, count ->
                                            viewModel.generateCbtQuestions(workspace.tenant, sub, cls, topic, diff, count)
                                        },
                                        onApproveLesson = { sub, cls, topic, content ->
                                            viewModel.approveAndSaveAiLesson(workspace.tenant.id, sub, cls, topic, content)
                                        },
                                        onPublishAiCbt = { sub, cls, quiz ->
                                            viewModel.approveAndPublishAiCbt(workspace.tenant.id, sub, cls, quiz)
                                        },
                                        onSendChatPrompt = { prompt ->
                                            viewModel.sendAssistantPrompt(workspace, prompt)
                                        },
                                        onResetAiState = viewModel::resetAiState
                                    )

                                    4 -> CampusOperationsScreen(
                                        workspace = workspace,
                                        allTenants = allTenants,
                                        activeRole = activeRole,
                                        userEmail = userEmail,
                                        onSwitchRole = viewModel::switchRole,
                                        onSwitchTenant = viewModel::selectTenant,
                                        onOpenOnboardingWizard = { showOnboardingWizard = true },
                                        onSeedDemo = viewModel::seedDemoSchools,
                                        onUpdateTenantConfig = { dispCurr, grading, caW ->
                                            viewModel.updateTenantConfig(workspace.tenant.id, dispCurr, grading, caW)
                                        },
                                        onSignOut = {
                                            signOut(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOnboardingWizard) {
        SchoolOnboardingWizardDialog(
            onDismiss = { showOnboardingWizard = false },
            onCreateTenant = { name, slug, type, country, state, lga, addr, principal, curr, grading, caW, plan ->
                viewModel.onboardSchool(name, slug, type, country, state, lga, addr, principal, curr, grading, caW, plan)
                showOnboardingWizard = false
            }
        )
    }
}

@Composable
private fun rememberNetworkConnectivityState(context: Context): Boolean {
    val cm = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var isConnected by remember {
        mutableStateOf(
            cm?.getNetworkCapabilities(cm.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        )
    }

    DisposableEffect(cm) {
        if (cm == null) return@DisposableEffect onDispose {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isConnected = true
            }
            override fun onLost(network: Network) {
                isConnected = false
            }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
    return isConnected
}
