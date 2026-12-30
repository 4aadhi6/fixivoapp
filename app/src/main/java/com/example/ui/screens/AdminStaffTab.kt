package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.StaffMember
import com.example.data.StaffRole
import com.example.data.isValidEmailAddress
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight

@Composable
fun AdminStaffTab(
    isMasterAdmin: Boolean,
    staffState: UiState<List<StaffMember>>,
    isProcessing: Boolean,
    onAddStaff: (email: String, displayName: String, role: StaffRole, onSuccess: () -> Unit) -> Unit,
    onUpdateAccess: (member: StaffMember, newRole: StaffRole, active: Boolean) -> Unit,
    onRemoveStaff: (member: StaffMember) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(StaffRole.CO_ADMIN) }
    var pendingDelete by remember { mutableStateOf<StaffMember?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove Team Member?") },
            text = {
                Text("${target.displayName} (${target.email}) will immediately lose access to the Fixivo Admin Console.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveStaff(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FixivoCrimson, contentColor = Color.White)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = FixivoCharcoal)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Staff & Co-Admins",
                    style = MaterialTheme.typography.headlineLarge,
                    color = FixivoCharcoal,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Grant Google-verified team members access to approve technicians and manage live operations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedLight
                )
            }
        }

        // Master Admin Protected Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FixivoGoldSoft,
                border = BorderStroke(1.5.dp, FixivoGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FixivoGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Master Admin",
                            tint = FixivoCharcoal,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Master Admin",
                            style = MaterialTheme.typography.titleMedium,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = ADMIN_BOOTSTRAP_EMAIL,
                            style = MaterialTheme.typography.bodySmall,
                            color = FixivoOnGoldContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        label = "OWNER",
                        containerColor = FixivoCharcoal,
                        contentColor = FixivoGold
                    )
                }
            }
        }

        // Add Staff / Co-Admin Form (Master Admin only)
        if (isMasterAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = FixivoGoldDark)
                            Text(
                                text = "Add Staff / Co-Admin",
                                style = MaterialTheme.typography.titleMedium,
                                color = FixivoCharcoal,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full name") },
                            placeholder = { Text("e.g., Rahul Nair") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_name_input")
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Google email address") },
                            placeholder = { Text("staff@gmail.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_email_input")
                        )

                        Text(
                            text = "Assign Access Role",
                            style = MaterialTheme.typography.labelLarge,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StaffRole.entries.forEach { role ->
                                val selected = selectedRole == role
                                Surface(
                                    onClick = { selectedRole = role },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) FixivoGoldContainer else Color.White,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) FixivoGoldRich else Color(0xFFE5E7EB)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = role.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FixivoCharcoal,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (role == StaffRole.CO_ADMIN) "Full ops & KYC" else "Review & monitor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateMutedLight
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onAddStaff(email.trim(), displayName.trim(), selectedRole) {
                                    email = ""
                                    displayName = ""
                                }
                            },
                            enabled = !isProcessing && isValidEmailAddress(email),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FixivoCharcoal,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_staff_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(color = FixivoGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = FixivoGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Grant ${selectedRole.label} Access", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF9FAFB),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    Text(
                        text = "Only the Master Admin ($ADMIN_BOOTSTRAP_EMAIL) can add, modify, or remove staff and co-admins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Team List
        item {
            Text(
                text = "Team Members",
                style = MaterialTheme.typography.titleLarge,
                color = FixivoCharcoal,
                fontWeight = FontWeight.Black
            )
        }

        when (staffState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = FixivoGoldRich)
                    }
                }
            }

            is UiState.Error -> {
                item { ErrorBanner(message = staffState.message) }
            }

            is UiState.Success -> {
                if (staffState.data.isEmpty()) {
                    item {
                        EmptyIllustrationState(
                            title = "No staff added yet",
                            subtitle = "Add trusted team members by their verified Google email to help manage technician approvals and live dispatches.",
                            showIllustration = false
                        )
                    }
                } else {
                    items(staffState.data, key = { it.id.ifBlank { it.email } }) { member ->
                        StaffMemberCard(
                            member = member,
                            canManage = isMasterAdmin,
                            onToggleActive = { active -> onUpdateAccess(member, member.parsedRole, active) },
                            onToggleRole = {
                                val nextRole = if (member.parsedRole == StaffRole.CO_ADMIN) StaffRole.STAFF else StaffRole.CO_ADMIN
                                onUpdateAccess(member, nextRole, member.active)
                            },
                            onRemove = { pendingDelete = member }
                        )
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun StaffMemberCard(
    member: StaffMember,
    canManage: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onToggleRole: () -> Unit,
    onRemove: () -> Unit
) {
    val initials = remember(member.displayName) {
        member.displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "ST" }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_card_${member.email}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (member.active) 1.dp else 1.dp,
            color = if (member.active) Color(0xFFE5E7EB) else Color(0xFFF3F4F6)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (member.active) FixivoCharcoal else Color(0xFFE5E7EB)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (member.active) FixivoGold else SlateMutedLight,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = member.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = FixivoCharcoal,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = member.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canManage) {
                    Switch(
                        checked = member.active,
                        onCheckedChange = onToggleActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FixivoCharcoal,
                            checkedTrackColor = FixivoGold
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = member.parsedRole.label,
                        containerColor = if (member.parsedRole == StaffRole.CO_ADMIN) FixivoGoldContainer else Color(0xFFF3F4F6),
                        contentColor = if (member.parsedRole == StaffRole.CO_ADMIN) FixivoOnGoldContainer else FixivoCharcoal
                    )
                    StatusPill(
                        label = if (member.active) "Active" else "Paused",
                        containerColor = if (member.active) FixivoTealContainer else Color(0xFFF3F4F6),
                        contentColor = if (member.active) FixivoTeal else SlateMutedLight
                    )
                }

                if (canManage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onToggleRole,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = FixivoCharcoal)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (member.parsedRole == StaffRole.CO_ADMIN) "Set Staff" else "Co-Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoCharcoal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove staff member",
                                tint = FixivoCrimson
                            )
                        }
                    }
                }
            }
        }
    }
}
