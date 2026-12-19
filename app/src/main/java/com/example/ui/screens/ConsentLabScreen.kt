package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountRole
import com.example.data.local.StatusPostEntity
import com.example.data.local.TestAccountEntity
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.formatDateTimeShort
import com.example.ui.state.ResearchUiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberSoft
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldSoft
import com.example.ui.theme.CyberOnPrimary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberTextTertiary
import com.example.ui.theme.CyberVoid

@Composable
fun ConsentLabScreen(
    state: ResearchUiState,
    onAddAccount: (String, AccountRole, Boolean, Boolean, String) -> Unit,
    onToggleReceipts: (TestAccountEntity) -> Unit,
    onToggleConsent: (TestAccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onCreatePost: (TestAccountEntity, String) -> Unit,
    onRecordEvent: (StatusPostEntity, TestAccountEntity, Boolean, String) -> Unit,
    onRunAbPair: (StatusPostEntity, TestAccountEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showNewPostDialog by remember { mutableStateOf(false) }
    var includeGroundTruth by remember { mutableStateOf(true) }
    var trialNote by remember { mutableStateOf("") }

    val publishers = remember(state.accounts) {
        state.accounts.filter { it.role == AccountRole.PUBLISHER.key }.ifEmpty { state.accounts }
    }
    val viewers = remember(state.accounts) {
        state.accounts.filter { it.role == AccountRole.VIEWER.key }.ifEmpty { state.accounts }
    }

    var selectedPostId by remember(state.statusPosts) { mutableStateOf(state.statusPosts.firstOrNull()?.id) }
    var selectedViewerId by remember(viewers) { mutableStateOf(viewers.firstOrNull()?.id) }

    val activePost = state.statusPosts.find { it.id == selectedPostId } ?: state.statusPosts.firstOrNull()
    val activeViewer = viewers.find { it.id == selectedViewerId } ?: viewers.firstOrNull()
    val publisherForPost = activePost?.let { p -> state.accounts.find { it.id == p.publisherAccountId } } ?: publishers.firstOrNull()
    val bothConsented = (publisherForPost?.consentGranted == true) && (activeViewer?.consentGranted == true)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Lab Visual Header
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    color = CyberSurface,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_consent_lab_mesh),
                            contentDescription = stringResource(R.string.lab_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(CyberVoid.copy(alpha = 0.72f), CyberVoid.copy(alpha = 0.94f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.lab_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = CyberTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.lab_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberTextSecondary
                            )
                        }
                    }
                }
            }

            // Read Receipts Simulator & Paired A/B Comparator
            item {
                CyberCard(borderColor = CyberCyan.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.simulator_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = CyberTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.simulator_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScenarioBox(
                            title = stringResource(R.string.sim_scenario_on),
                            body = stringResource(R.string.sim_result_on),
                            accent = CyberEmerald,
                            bg = CyberEmeraldSoft,
                            icon = Icons.Rounded.Visibility,
                            modifier = Modifier.weight(1f)
                        )
                        ScenarioBox(
                            title = stringResource(R.string.sim_scenario_off),
                            body = stringResource(R.string.sim_result_off),
                            accent = CyberAmber,
                            bg = CyberAmberSoft,
                            icon = Icons.Rounded.VisibilityOff,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.include_ground_truth),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includeGroundTruth,
                            onCheckedChange = { includeGroundTruth = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberOnPrimary,
                                checkedTrackColor = CyberEmerald
                            ),
                            modifier = Modifier.testTag("ground_truth_switch")
                        )
                    }

                    if (!bothConsented && activePost != null && activeViewer != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.consent_required_msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (activePost != null && activeViewer != null && bothConsented) {
                                onRunAbPair(activePost, activeViewer, includeGroundTruth)
                            }
                        },
                        enabled = activePost != null && activeViewer != null && bothConsented,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = CyberVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_ab_pair_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.sim_run_pair))
                    }
                }
            }

            // Controlled Status Event Recorder
            item {
                CyberCard {
                    SectionHeader(
                        title = stringResource(R.string.record_event_title),
                        trailing = {
                            TextButton(
                                onClick = { showNewPostDialog = true },
                                enabled = publishers.isNotEmpty(),
                                modifier = Modifier.testTag("create_post_open_btn")
                            ) {
                                Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.create_post_btn), maxLines = 1)
                            }
                        }
                    )

                    if (state.statusPosts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.active_posts_section),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextTertiary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.statusPosts.forEach { post ->
                                val selected = post.id == activePost?.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedPostId = post.id },
                                    label = { Text("${post.postCode} (${formatDateTimeShort(post.postedAt)})", maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberEmeraldSoft,
                                        selectedLabelColor = CyberEmerald
                                    )
                                )
                            }
                        }
                    }

                    if (viewers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.viewer_select),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextTertiary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            viewers.forEach { viewer ->
                                val selected = viewer.id == activeViewer?.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedViewerId = viewer.id },
                                    label = { Text(viewer.alias, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                        selectedLabelColor = CyberCyan
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = trialNote,
                        onValueChange = { trialNote = it },
                        label = { Text(stringResource(R.string.event_note_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trial_note_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            if (activePost != null && activeViewer != null && bothConsented) {
                                onRecordEvent(activePost, activeViewer, includeGroundTruth, trialNote)
                                trialNote = ""
                            }
                        },
                        enabled = activePost != null && activeViewer != null && bothConsented,
                        border = BorderStroke(1.dp, CyberEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("record_event_button")
                    ) {
                        Text(
                            text = stringResource(R.string.record_event_btn),
                            color = if (bothConsented) CyberEmerald else CyberTextTertiary
                        )
                    }
                }
            }

            // Authorized Test Accounts Section
            item {
                SectionHeader(
                    title = stringResource(R.string.accounts_section),
                    trailing = {
                        Button(
                            onClick = { showAddAccountDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberEmerald,
                                contentColor = CyberOnPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_account_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.add_account), maxLines = 1)
                        }
                    }
                )
            }

            items(state.accounts, key = { it.id }) { acc ->
                CyberCard(containerColor = CyberSurface) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = acc.alias,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyberTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberSurfaceHigh,
                                    border = BorderStroke(1.dp, CyberBorder)
                                ) {
                                    Text(
                                        text = if (acc.role == AccountRole.PUBLISHER.key) {
                                            stringResource(R.string.account_role_publisher)
                                        } else {
                                            stringResource(R.string.account_role_viewer)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "SHA-256: ${acc.pseudonymHash}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberTextTertiary
                            )
                        }
                        IconButton(onClick = { onDeleteAccount(acc.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = CyberTextTertiary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TogglePillButton(
                            label = if (acc.readReceiptsEnabled) {
                                stringResource(R.string.receipts_on)
                            } else {
                                stringResource(R.string.receipts_off)
                            },
                            active = acc.readReceiptsEnabled,
                            activeColor = CyberEmerald,
                            icon = if (acc.readReceiptsEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            onClick = { onToggleReceipts(acc) },
                            modifier = Modifier.weight(1f)
                        )
                        TogglePillButton(
                            label = if (acc.consentGranted) {
                                stringResource(R.string.consent_verified)
                            } else {
                                stringResource(R.string.consent_pending)
                            },
                            active = acc.consentGranted,
                            activeColor = CyberCyan,
                            icon = Icons.Rounded.VerifiedUser,
                            onClick = { onToggleConsent(acc) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onSave = { alias, role, receipts, consent ->
                onAddAccount(alias, role, receipts, consent, "")
                showAddAccountDialog = false
            }
        )
    }

    if (showNewPostDialog && publishers.isNotEmpty()) {
        NewPostDialog(
            publishers = publishers,
            onDismiss = { showNewPostDialog = false },
            onCreate = { pub, title ->
                onCreatePost(pub, title)
                showNewPostDialog = false
            }
        )
    }
}

@Composable
private fun ScenarioBox(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary
            )
        }
    }
}

@Composable
private fun TogglePillButton(
    label: String,
    active: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor.copy(alpha = 0.14f) else CyberSurfaceHigh,
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.55f) else CyberBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else CyberTextTertiary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) activeColor else CyberTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, AccountRole, Boolean, Boolean) -> Unit
) {
    var alias by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AccountRole.VIEWER) }
    var receipts by remember { mutableStateOf(true) }
    var consent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface,
        title = { Text(stringResource(R.string.add_account), color = CyberTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text(stringResource(R.string.account_alias_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_account_alias_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == AccountRole.VIEWER,
                        onClick = { role = AccountRole.VIEWER },
                        label = { Text(stringResource(R.string.account_role_viewer)) }
                    )
                    FilterChip(
                        selected = role == AccountRole.PUBLISHER,
                        onClick = { role = AccountRole.PUBLISHER },
                        label = { Text(stringResource(R.string.account_role_publisher)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.receipts_on), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = receipts, onCheckedChange = { receipts = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.consent_verified), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = consent, onCheckedChange = { consent = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(alias, role, receipts, consent) },
                enabled = alias.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun NewPostDialog(
    publishers: List<TestAccountEntity>,
    onDismiss: () -> Unit,
    onCreate: (TestAccountEntity, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedPub by remember { mutableStateOf(publishers.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface,
        title = { Text(stringResource(R.string.create_post_btn), color = CyberTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.post_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    publishers.forEach { pub ->
                        FilterChip(
                            selected = selectedPub.id == pub.id,
                            onClick = { selectedPub = pub },
                            label = { Text(pub.alias) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(selectedPub, title) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
