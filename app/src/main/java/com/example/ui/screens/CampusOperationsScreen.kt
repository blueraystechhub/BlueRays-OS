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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyEngine
import com.example.domain.GradingEngine
import com.example.domain.ReferenceCatalog
import com.example.domain.SubscriptionPlan
import com.example.domain.Tenant
import com.example.domain.TenantType
import com.example.domain.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.state.TenantWorkspaceData
import com.example.ui.theme.BlueRaysCobalt
import com.example.ui.theme.BlueRaysNavy
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun CampusOperationsScreen(
    workspace: TenantWorkspaceData,
    allTenants: List<Tenant>,
    activeRole: UserRole,
    userEmail: String,
    onSwitchRole: (UserRole) -> Unit,
    onSwitchTenant: (String) -> Unit,
    onOpenOnboardingWizard: () -> Unit,
    onSeedDemo: () -> Unit,
    onUpdateTenantConfig: (String, String, Int) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tenants & RBAC", "Staff", "Library & Boarding", "Transport & Alerts", "Audit Logs")
    var confirmSignOut by remember { mutableStateOf(false) }

    if (confirmSignOut) {
        BackHandler { confirmSignOut = false }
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Role Switcher Card
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Account & RBAC Portal Switcher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Signed in as: $userEmail", style = MaterialTheme.typography.labelMedium, color = BlueRaysCobalt)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(UserRole.entries, key = { it.name }) { role ->
                                        FilterChip(
                                            selected = role == activeRole,
                                            onClick = { onSwitchRole(role) },
                                            label = { Text(role.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Multi-Tenant Switcher (Workflow G)
                    item {
                        Card(shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Domain, contentDescription = null, tint = BlueRaysCobalt)
                                    Text("Isolated School Tenants (${allTenants.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                allTenants.forEach { t ->
                                    val isCurrent = t.id == workspace.tenant.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onSwitchTenant(t.id) }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("${t.domain} • ${t.baseCurrency} • ${t.gradingSystemName}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (isCurrent) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = EmeraldSuccess)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onOpenOnboardingWizard,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Onboard School")
                                    }
                                    OutlinedButton(
                                        onClick = onSeedDemo,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Sync Demo Schools")
                                    }
                                }
                            }
                        }
                    }

                    // Tenant Academic Configuration
                    item {
                        TenantConfigEditorCard(
                            tenant = workspace.tenant,
                            onSave = onUpdateTenantConfig
                        )
                    }

                    // Sign Out Button
                    item {
                        Button(
                            onClick = { confirmSignOut = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Sign Out of BlueRays School OS")
                        }
                    }
                }

                1 -> {
                    items(ReferenceCatalog.sampleStaff(workspace.tenant.name), key = { it.staffId }) { staff ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Badge, contentDescription = null, tint = BlueRaysCobalt)
                                    Column {
                                        Text(staff.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${staff.roleTitle} • ${staff.department}", style = MaterialTheme.typography.bodyMedium)
                                        Text("${staff.staffId} • ${staff.qualification}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                StatusPill(staff.attendanceStatus, EmeraldSoft, EmeraldSuccess)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Text("Library Inventory & ISBN Tracking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(ReferenceCatalog.sampleLibrary, key = { it.isbn }) { book ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.LocalLibrary, contentDescription = null, tint = BlueRaysCobalt)
                                    Column {
                                        Text(book.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("${book.author} • ISBN ${book.isbn}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                StatusPill("${book.availableCopies}/${book.totalCopies}", EmeraldSoft, EmeraldSuccess)
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Hostel & Boarding Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(ReferenceCatalog.sampleHostels, key = { it.name }) { hostel ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Hotel, contentDescription = null, tint = BlueRaysNavy)
                                    Column {
                                        Text(hostel.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("Warden: ${hostel.warden} (${hostel.gender})", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text("${hostel.occupancy}/${hostel.capacity} beds", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Text("School Transport Fleet & GPS API Ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(ReferenceCatalog.sampleTransport, key = { it.routeCode }) { route ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = BlueRaysCobalt)
                                    Column {
                                        Text("${route.routeCode}: ${route.routeName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("Driver: ${route.driverName} • Plate ${route.vehiclePlate}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                StatusPill("${route.studentsAssigned}/${route.capacity}", EmeraldSoft, EmeraldSuccess)
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = BlueRaysCobalt)
                                    Text("Notification & WhatsApp Business Architecture", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "Templated SMS, Email & Official WhatsApp Business API notifications (Fee reminders, Payment receipts, Result alerts, Absence notices). External provider credentials are configured via backend environment secrets.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                4 -> {
                    if (workspace.auditLogs.isEmpty()) {
                        item { Text("No audit events logged yet.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(workspace.auditLogs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = BlueRaysCobalt)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${log.action} (${log.actorRole})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                        Text("Resource: ${log.resourceType}/${log.resourceId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of BlueRays School OS?") },
            text = { Text("Active cloud listeners will close safely and local cached records will remain protected.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmSignOut = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Sign Out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TenantConfigEditorCard(
    tenant: Tenant,
    onSave: (String, String, Int) -> Unit
) {
    var displayCurrency by remember(tenant.id) { mutableStateOf(tenant.displayCurrency) }
    var grading by remember(tenant.id) { mutableStateOf(tenant.gradingSystemName) }
    var caWeight by remember(tenant.id) { mutableIntStateOf(tenant.caWeightPercent.toInt()) }

    Card(shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = BlueRaysCobalt)
                Text("Tenant Academic & Currency Config", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("Grading System:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GradingEngine.availableSystems, key = { it }) { sys ->
                    FilterChip(selected = grading == sys, onClick = { grading = sys }, label = { Text(sys) })
                }
            }
            Text("Display Currency:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CurrencyEngine.supportedCurrencies.take(6), key = { it.code }) { spec ->
                    FilterChip(selected = displayCurrency == spec.code, onClick = { displayCurrency = spec.code }, label = { Text(spec.code) })
                }
            }
            Text("Assessment Weighting (CA / Exam): $caWeight% / ${100 - caWeight}%", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 40, 50).forEach { w ->
                    FilterChip(selected = caWeight == w, onClick = { caWeight = w }, label = { Text("$w/${100 - w}") })
                }
            }
            Button(
                onClick = { onSave(displayCurrency, grading, caWeight) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Tenant Configuration")
            }
        }
    }
}

@Composable
fun SchoolOnboardingWizardDialog(
    onDismiss: () -> Unit,
    onCreateTenant: (
        name: String,
        slug: String,
        tenantType: TenantType,
        country: String,
        state: String,
        lga: String,
        address: String,
        principalName: String,
        baseCurrency: String,
        gradingSystemName: String,
        caWeight: Int,
        plan: SubscriptionPlan
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    var tenantType by remember { mutableStateOf(TenantType.INDIVIDUAL_SCHOOL) }
    var country by remember { mutableStateOf("Nigeria") }
    var state by remember { mutableStateOf("Lagos") }
    var lga by remember { mutableStateOf("Ikeja") }
    var address by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("NGN") }
    var grading by remember { mutableStateOf(GradingEngine.availableSystems.first()) }
    var plan by remember { mutableStateOf(SubscriptionPlan.PROFESSIONAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Onboard New School Tenant") },
        text = {
            LazyColumn(modifier = Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = name, onValueChange = {
                        name = it
                        if (slug.isBlank()) slug = it.lowercase().replace(Regex("[^a-z0-9]"), "").take(14)
                    }, label = { Text("School Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Subdomain (e.g. kingsacademy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Principal / Head Teacher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Country & Currency:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReferenceCatalog.countries, key = { it }) { c ->
                            FilterChip(selected = country == c, onClick = { country = c }, label = { Text(c) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("NGN", "USD", "GBP", "EUR", "GHS", "KES"), key = { it }) { code ->
                            FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                        }
                    }
                }
                item {
                    Text("State / Region:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReferenceCatalog.nigerianStatesWithSampleLgas.keys.take(10).toList(), key = { it }) { st ->
                            FilterChip(selected = state == st, onClick = {
                                state = st
                                lga = ReferenceCatalog.nigerianStatesWithSampleLgas[st]?.firstOrNull() ?: st
                            }, label = { Text(st) })
                        }
                    }
                }
                item {
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Campus Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Tenant Structure & SaaS Plan:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TenantType.entries, key = { it.name }) { tt ->
                            FilterChip(selected = tenantType == tt, onClick = { tenantType = tt }, label = { Text(tt.label) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SubscriptionPlan.entries, key = { it.name }) { p ->
                            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p.label) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().length >= 2) {
                    onCreateTenant(
                        name, slug.ifBlank { "school" }, tenantType, country, state, lga,
                        address, principal, currency, grading, 40, plan
                    )
                }
            }) { Text("Provision Tenant") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
