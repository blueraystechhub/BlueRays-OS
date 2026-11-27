package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DomainVerification
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AdmissionStatus
import com.example.domain.CurrencyEngine
import com.example.domain.InvoiceStatus
import com.example.domain.ReferenceCatalog
import com.example.domain.SubscriptionPlan
import com.example.domain.Tenant
import com.example.domain.UserRole
import com.example.ui.components.ClassAttendanceBarChart
import com.example.ui.components.CollectionDonutChart
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.state.TenantWorkspaceData
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueRaysCobalt
import com.example.ui.theme.BlueRaysCyan
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.BlueRaysNavyLight
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun EmptyTenantOnboardingView(
    onSeedDemo: () -> Unit,
    onOpenOnboardingWizard: () -> Unit,
    isBusy: Boolean
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BlueRaysNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    StatusPill(
                        text = "BLUERAYS TECH HUB® • MULTI-TENANT OS",
                        containerColor = BlueRaysCyan.copy(alpha = 0.2f),
                        contentColor = BlueRaysCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Launch Your School Operating System",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Provision isolated Nigerian & global school tenants with SIS, Admissions, CBT, Multi-Currency Finance, and BlueRays AI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_bluerays_hero_1795808667260),
                        contentDescription = "BlueRays campus preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onSeedDemo,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlueRaysCyan,
                            contentColor = BlueRaysNavy
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("seed_demo_schools_button")
                    ) {
                        Icon(Icons.Default.School, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Load Nigerian Demo Sandbox (2 Isolated Schools)", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenOnboardingWizard,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_onboarding_wizard_button")
                    ) {
                        Icon(Icons.Default.AddBusiness, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Onboard New Custom School Tenant", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    workspace: TenantWorkspaceData,
    allTenants: List<Tenant>,
    activeRole: UserRole,
    selectedChildId: String?,
    onSelectChild: (String) -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onSwitchTenant: (String) -> Unit,
    onOpenOnboardingWizard: () -> Unit
) {
    val tenant = workspace.tenant
    val baseCurr = tenant.baseCurrency
    val displayCurr = tenant.displayCurrency
    val collectedBase = workspace.invoices.sumOf { it.amountPaidBase }
    val billedBase = workspace.invoices.sumOf { it.convertedBaseAmount }
    val outstandingBase = (billedBase - collectedBase).coerceAtLeast(0.0)
    val maleCount = workspace.students.count { it.gender == "MALE" }
    val femaleCount = workspace.students.count { it.gender == "FEMALE" }
    val avgAttendance = if (workspace.students.isEmpty()) 0 else workspace.students.map { it.attendancePercent }.average().toInt()
    val avgScore = if (workspace.students.isEmpty()) 0 else workspace.students.map { it.averageScore }.average().toInt()
    val pendingAdmissions = workspace.admissions.count {
        it.status != AdmissionStatus.ENROLLED.name && it.status != AdmissionStatus.DECLINED.name
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Tenant Identity Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = BlueRaysNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(BlueRaysNavy, BlueRaysNavyLight)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (tenant.demoData) "DEMO SANDBOX • ${activeRole.badge.uppercase()}" else "LIVE TENANT • ${activeRole.badge.uppercase()}",
                                containerColor = BlueRaysCyan.copy(alpha = 0.22f),
                                contentColor = BlueRaysCyan
                            )
                            StatusPill(
                                text = "${tenant.baseCurrency} → ${tenant.displayCurrency}",
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            )
                        }
                        Text(
                            text = tenant.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tenant.domain} • ${tenant.currentTerm} (${tenant.academicSession})",
                            style = MaterialTheme.typography.labelMedium,
                            color = BlueRaysCyan
                        )
                        Text(
                            text = "${tenant.lga}, ${tenant.state}, ${tenant.country} • Grading: ${tenant.gradingSystemName} (${tenant.caWeightPercent}/${tenant.examWeightPercent})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }

        // SUPER ADMIN SAAS CONSOLE VIEW
        if (activeRole == UserRole.SUPER_ADMIN) {
            item {
                SuperAdminSaasPanel(
                    tenants = allTenants,
                    activeTenantId = tenant.id,
                    onSwitchTenant = onSwitchTenant,
                    onOpenOnboarding = onOpenOnboardingWizard
                )
            }
        }

        // PARENT MULTI-CHILD SELECTOR
        if (activeRole == UserRole.PARENT && workspace.students.isNotEmpty()) {
            val activeChild = workspace.students.firstOrNull { it.id == selectedChildId } ?: workspace.students.first()
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ChildCare, contentDescription = null, tint = BlueRaysCobalt)
                            Text("Parent Multi-Child Switcher", style = MaterialTheme.typography.titleMedium)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(workspace.students, key = { it.id }) { child ->
                                FilterChip(
                                    selected = child.id == activeChild.id,
                                    onClick = { onSelectChild(child.id) },
                                    label = { Text("${child.fullName} (${child.className})") }
                                )
                            }
                        }
                        val childInvoices = workspace.invoices.filter { it.studentId == activeChild.id }
                        val childBalance = childInvoices.sumOf { (it.convertedBaseAmount - it.amountPaidBase).coerceAtLeast(0.0) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Admission: ${activeChild.admissionNo}", style = MaterialTheme.typography.labelMedium)
                                Text("Attendance: ${activeChild.attendancePercent}% • Avg Score: ${activeChild.averageScore}%", style = MaterialTheme.typography.bodyMedium)
                                Text("Hostel: ${activeChild.hostel} • Bus: ${activeChild.transportRoute}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = if (childBalance <= 0.01) "Fees Cleared" else "Due: ${CurrencyEngine.format(CurrencyEngine.convert(childBalance, baseCurr, displayCurr), displayCurr)}",
                                containerColor = if (childBalance <= 0.01) EmeraldSoft else Color(0xFFFEF3C7),
                                contentColor = if (childBalance <= 0.01) EmeraldSuccess else AmberWarning
                            )
                        }
                    }
                }
            }
        }

        // KPI GRID
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    label = "Total Students",
                    value = "${workspace.students.size}",
                    subtitle = "$maleCount Male • $femaleCount Female",
                    icon = Icons.Default.Groups,
                    accentColor = BlueRaysCobalt,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(1) }
                )
                KpiCard(
                    label = "Attendance Rate",
                    value = "$avgAttendance%",
                    subtitle = "${workspace.attendance.size} logs recorded",
                    icon = Icons.Default.FactCheck,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(1) }
                )
            }
        }

        if (activeRole in setOf(UserRole.SCHOOL_ADMIN, UserRole.SUPER_ADMIN, UserRole.PRINCIPAL, UserRole.BURSAR, UserRole.PARENT)) {
            item {
                val collectedDisplay = CurrencyEngine.convert(collectedBase, baseCurr, displayCurr)
                val outstandingDisplay = CurrencyEngine.convert(outstandingBase, baseCurr, displayCurr)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        label = "Fees Collected",
                        value = CurrencyEngine.format(collectedDisplay, displayCurr),
                        subtitle = "${workspace.invoices.count { it.status == InvoiceStatus.PAID.name }} settled",
                        icon = Icons.Default.Payments,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(2) }
                    )
                    KpiCard(
                        label = "Outstanding",
                        value = CurrencyEngine.format(outstandingDisplay, displayCurr),
                        subtitle = "$pendingAdmissions pending admissions",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = AmberWarning,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(2) }
                    )
                }
            }

            item {
                val collectedDisplay = CurrencyEngine.convert(collectedBase, baseCurr, displayCurr)
                val outstandingDisplay = CurrencyEngine.convert(outstandingBase, baseCurr, displayCurr)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Financial Collection Summary ($displayCurr)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        CollectionDonutChart(
                            collected = collectedDisplay,
                            outstanding = outstandingDisplay,
                            collectedLabel = CurrencyEngine.format(collectedDisplay, displayCurr),
                            outstandingLabel = CurrencyEngine.format(outstandingDisplay, displayCurr)
                        )
                    }
                }
            }
        }

        // Academic & At-Risk Analytics Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Student Attendance & Academic Health", style = MaterialTheme.typography.titleMedium)
                            Text("Class mean score: $avgScore% • CBT exams: ${workspace.cbtExams.size}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = BlueRaysCyan)
                    }
                    if (workspace.students.isNotEmpty()) {
                        ClassAttendanceBarChart(
                            bars = workspace.students.take(5).map { it.fullName.substringBefore(" ") to it.attendancePercent.toInt() }
                        )
                    }
                    val atRisk = workspace.students.filter { it.attendancePercent < 75 || it.averageScore < 65 }
                    if (atRisk.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning)
                                Text(
                                    text = "Early Risk Indicator: ${atRisk.joinToString { "${it.fullName} (${it.attendancePercent}% att)" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions + Today's Timetable Preview
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Quick Actions & Today's Schedule", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionChip("Admissions", Icons.Default.HowToReg, Modifier.weight(1f)) { onNavigateToTab(1) }
                        QuickActionChip("CBT Exam", Icons.Default.Quiz, Modifier.weight(1f)) { onNavigateToTab(1) }
                        QuickActionChip("AI Center", Icons.Default.AutoAwesome, Modifier.weight(1f)) { onNavigateToTab(3) }
                    }
                    ReferenceCatalog.sampleTimetable.take(3).forEach { slot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${slot.subject} • ${slot.className}", style = MaterialTheme.typography.labelLarge)
                                Text("${slot.teacher} (${slot.room})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(slot.period, style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                        }
                    }
                }
            }
        }

        // AI Quota Card
        item {
            val quota = tenant.aiCreditsQuota.coerceAtLeast(1L)
            val ratio = (tenant.aiCreditsUsed.toFloat() / quota.toFloat()).coerceIn(0f, 1f)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BlueRays AI Tenant Quota", style = MaterialTheme.typography.titleMedium)
                        Text("${tenant.aiCreditsUsed} / $quota credits", style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = BlueRaysCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "Subscription: ${SubscriptionPlan.safeParse(tenant.subscriptionPlan).label} (${tenant.subscriptionStatus})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SuperAdminSaasPanel(
    tenants: List<Tenant>,
    activeTenantId: String,
    onSwitchTenant: (String) -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val totalMrrUsd = tenants.sumOf { SubscriptionPlan.safeParse(it.subscriptionPlan).monthlyUsd }
    val totalAiUsed = tenants.sumOf { it.aiCreditsUsed }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.DomainVerification, contentDescription = null, tint = BlueRaysCobalt)
                    Text("BlueRays SaaS Super Admin Console", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill("Healthy 99.98%", EmeraldSoft, EmeraldSuccess)
            }
            Text(
                text = "Active Tenants: ${tenants.size} • SaaS MRR: $$totalMrrUsd/mo • Total AI Calls: $totalAiUsed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            tenants.forEach { t ->
                val isCurrent = t.id == activeTenantId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onSwitchTenant(t.id) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("${t.domain} • ${t.subscriptionPlan} (${t.baseCurrency})", style = MaterialTheme.typography.labelSmall)
                    }
                    if (isCurrent) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Active tenant", tint = EmeraldSuccess)
                    } else {
                        Icon(Icons.Default.Business, contentDescription = "Switch tenant", tint = BlueRaysCobalt)
                    }
                }
            }
            OutlinedButton(
                onClick = onOpenOnboarding,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddBusiness, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text("Onboard Additional School Tenant")
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = BlueRaysCobalt, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
