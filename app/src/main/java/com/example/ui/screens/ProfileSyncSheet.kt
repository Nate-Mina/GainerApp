package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.local.UserProfileEntity
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.FgEyebrow
import com.example.ui.theme.FloorGainTokens
import com.example.ui.viewmodel.SyncState
import com.google.firebase.auth.FirebaseUser
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSyncSheet(
    profile: UserProfileEntity,
    currentUser: FirebaseUser?,
    syncState: SyncState,
    onSaveProfile: (UserProfileEntity) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreNow: () -> Unit,
    onAuthChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = FloorGainTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var heightText by remember(profile.heightInches) { mutableStateOf("%.0f".format(profile.heightInches)) }
    var ageText by remember(profile.age) { mutableStateOf("${profile.age}") }
    var neckText by remember(profile.neckInches) { mutableStateOf("%.1f".format(profile.neckInches)) }
    var waistText by remember(profile.waistInches) { mutableStateOf("%.1f".format(profile.waistInches)) }
    var bulkGoalText by remember(profile.bulkGoalWeightLbs) { mutableStateOf("%.0f".format(profile.bulkGoalWeightLbs)) }
    var bulkCalsText by remember(profile.bulkCaloriesTarget) { mutableStateOf("${profile.bulkCaloriesTarget}") }
    var bulkProtText by remember(profile.bulkProteinTargetG) { mutableStateOf("${profile.bulkProteinTargetG}") }
    var cutGoalText by remember(profile.cutGoalWeightLbs) { mutableStateOf("%.0f".format(profile.cutGoalWeightLbs)) }
    var cutCalsText by remember(profile.cutCaloriesTarget) { mutableStateOf("${profile.cutCaloriesTarget}") }
    var cutProtText by remember(profile.cutProteinTargetG) { mutableStateOf("${profile.cutProteinTargetG}") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FgEyebrow("Profile & Cloud Backup")
            Text("Body Metrics & Targets", style = MaterialTheme.typography.headlineSmall)

            // Cloud Sync Card (Google Sign-In via Jetpack Credential Manager)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.cardSubtle,
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FgEyebrow("Optional Firestore Cloud Backup", color = ext.sky)
                    if (currentUser == null) {
                        Text(
                            "All tracking works offline on your device. Sign in with Google to back up and restore your logs in the cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Button(
                            onClick = {
                                authLoading = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        authLoading = false
                                        onAuthChanged()
                                    },
                                    onAuthCancelled = { authLoading = false },
                                    onAuthError = { msg ->
                                        authLoading = false
                                        authError = msg
                                    }
                                )
                            },
                            enabled = !authLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_sign_in_button")
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Sign in with Google")
                            }
                        }
                        if (authError != null) {
                            Text(authError!!, style = MaterialTheme.typography.bodySmall, color = ext.rose)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    currentUser.displayName ?: "Signed in",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    currentUser.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted
                                )
                            }
                            TextButton(
                                onClick = {
                                    signOutGoogle(credentialManager, scope) {
                                        onAuthChanged()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Sign Out")
                            }
                        }

                        if (profile.lastSyncedAtMs > 0L) {
                            Text(
                                "Last synced: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(profile.lastSyncedAtMs))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.emeraldGlow
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onBackupNow,
                                enabled = syncState !is SyncState.Working,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloud_backup_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Back Up")
                            }
                            OutlinedButton(
                                onClick = onRestoreNow,
                                enabled = syncState !is SyncState.Working,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloud_restore_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Restore")
                            }
                        }

                        when (syncState) {
                            SyncState.Working -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Syncing with Firestore…", style = MaterialTheme.typography.bodySmall)
                            }
                            is SyncState.Success -> Text(
                                syncState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.emeraldGlow
                            )
                            is SyncState.Error -> Text(
                                syncState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.rose
                            )
                            SyncState.Idle -> Unit
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.border)

            // Body Measurements
            FgEyebrow("Body Stats (U.S. Navy & TDEE)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Height (in)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                    label = { Text("Age") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = neckText,
                    onValueChange = { neckText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Neck (in)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waistText,
                    onValueChange = { waistText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Waist (in)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // Bulk Profile Targets
            FgEyebrow("Bulk Mode Targets", color = ext.emeraldGlow)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = bulkGoalText,
                    onValueChange = { bulkGoalText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Goal (lb)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bulkCalsText,
                    onValueChange = { bulkCalsText = it.filter { c -> c.isDigit() } },
                    label = { Text("kcal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bulkProtText,
                    onValueChange = { bulkProtText = it.filter { c -> c.isDigit() } },
                    label = { Text("Prot (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            // Cut Profile Targets
            FgEyebrow("Cut Mode Targets", color = ext.rose)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cutGoalText,
                    onValueChange = { cutGoalText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Goal (lb)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cutCalsText,
                    onValueChange = { cutCalsText = it.filter { c -> c.isDigit() } },
                    label = { Text("kcal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cutProtText,
                    onValueChange = { cutProtText = it.filter { c -> c.isDigit() } },
                    label = { Text("Prot (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        onSaveProfile(
                            profile.copy(
                                heightInches = heightText.toDoubleOrNull()?.coerceIn(48.0, 90.0) ?: profile.heightInches,
                                age = ageText.toIntOrNull()?.coerceIn(13, 100) ?: profile.age,
                                neckInches = neckText.toDoubleOrNull()?.coerceIn(10.0, 26.0) ?: profile.neckInches,
                                waistInches = waistText.toDoubleOrNull()?.coerceIn(20.0, 70.0) ?: profile.waistInches,
                                bulkGoalWeightLbs = bulkGoalText.toDoubleOrNull()?.coerceIn(80.0, 400.0) ?: profile.bulkGoalWeightLbs,
                                bulkCaloriesTarget = bulkCalsText.toIntOrNull()?.coerceIn(1200, 6000) ?: profile.bulkCaloriesTarget,
                                bulkProteinTargetG = bulkProtText.toIntOrNull()?.coerceIn(50, 350) ?: profile.bulkProteinTargetG,
                                cutGoalWeightLbs = cutGoalText.toDoubleOrNull()?.coerceIn(80.0, 400.0) ?: profile.cutGoalWeightLbs,
                                cutCaloriesTarget = cutCalsText.toIntOrNull()?.coerceIn(1100, 5000) ?: profile.cutCaloriesTarget,
                                cutProteinTargetG = cutProtText.toIntOrNull()?.coerceIn(50, 350) ?: profile.cutProteinTargetG
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_profile_button")
                ) {
                    Text("Save Targets")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
