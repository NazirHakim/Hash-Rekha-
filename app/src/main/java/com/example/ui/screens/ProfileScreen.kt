package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DominantHand
import com.example.data.model.Gender
import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    onUpdateProfile: (
        name: String?,
        gender: Gender?,
        dominantHand: DominantHand?,
        dateOfBirth: String?,
        timeOfBirth: String?,
        placeOfBirth: String?
    ) -> Unit,
    onBack: () -> Unit,
    onContinueToCapture: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val canContinue = profile.name.isNotBlank() && profile.dateOfBirth.isNotBlank()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Your Profile", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Traditional Hasta Samudrika Shastra considers your hand dominance and tradition alongside palm lines.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = profile.name,
                    onValueChange = { onUpdateProfile(it, null, null, null, null, null) },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g., Ananya Verma") },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                // Gender Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gender", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Gender.entries.forEach { option ->
                            FilterChip(
                                selected = profile.gender == option,
                                onClick = { onUpdateProfile(null, option, null, null, null, null) },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("gender_chip_${option.name.lowercase()}")
                            )
                        }
                    }
                }

                // Dominant Hand Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dominant Hand", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DominantHand.entries.forEach { option ->
                            FilterChip(
                                selected = profile.dominantHand == option,
                                onClick = { onUpdateProfile(null, null, option, null, null, null) },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("dominant_chip_${option.name.lowercase()}")
                            )
                        }
                    }
                }

                // Tradition note card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val conventionText = when (profile.gender) {
                            Gender.MALE -> "Traditional note: For men, the Right palm is read as primary (present & future) and the Left shows inherited traits. Traditions vary."
                            Gender.FEMALE -> "Traditional note: For women, the Left palm is traditionally read as primary (present & future) and the Right shows inherited traits. Traditions vary."
                            Gender.PREFER_NOT_TO_SAY -> "Your dominant hand (${profile.dominantHand.label}) will be used as the primary palm for your reading."
                        }
                        Text(
                            text = conventionText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Date of Birth (Required)
                OutlinedTextField(
                    value = profile.dateOfBirth,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date of Birth *") },
                    placeholder = { Text("Tap to select date") },
                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = { showDatePicker = true }) {
                            Text("Select")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("profile_dob_input")
                )

                // Time of Birth (Optional)
                OutlinedTextField(
                    value = profile.timeOfBirth,
                    onValueChange = { onUpdateProfile(null, null, null, null, it, null) },
                    label = { Text("Time of Birth (Optional)") },
                    placeholder = { Text("e.g., 08:15 AM") },
                    leadingIcon = { Icon(Icons.Outlined.AccessTime, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = { showTimePicker = true }) {
                            Text("Pick")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_tob_input")
                )

                // Place of Birth (Optional)
                OutlinedTextField(
                    value = profile.placeOfBirth,
                    onValueChange = { onUpdateProfile(null, null, null, null, null, it) },
                    label = { Text("Place of Birth (Optional)") },
                    placeholder = { Text("e.g., Varanasi, India") },
                    leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_pob_input")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onContinueToCapture,
                    enabled = canContinue,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("profile_continue_button")
                ) {
                    Text(
                        text = "Continue to Palm Capture",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            onUpdateProfile(null, null, null, fmt.format(Date(millis)), null, null)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState()
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time of Birth") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hour = timePickerState.hour
                        val min = timePickerState.minute
                        val amPm = if (hour >= 12) "PM" else "AM"
                        val displayHour = when {
                            hour == 0 -> 12
                            hour > 12 -> hour - 12
                            else -> hour
                        }
                        val formatted = String.format(Locale.ENGLISH, "%02d:%02d %s", displayHour, min, amPm)
                        onUpdateProfile(null, null, null, null, formatted, null)
                        showTimePicker = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
