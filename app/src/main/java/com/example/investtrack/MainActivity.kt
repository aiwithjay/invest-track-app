package com.example.investtrack

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.investtrack.data.AppDatabase
import com.example.investtrack.data.CreditEventEntity
import com.example.investtrack.data.InvestmentEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            MaterialTheme {
                InvestTrackScreen(
                    onEnableAlerts = {
                        startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestTrackScreen(onEnableAlerts: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNotificationDisclosure by remember { mutableStateOf(false) }
    val tabs = listOf("Investments", "Credits Log")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("InvestTrack") },
                actions = {
                    TextButton(onClick = { showNotificationDisclosure = true }) {
                        Text("Enable Alerts")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            if (selectedTab == 0) InvestmentsTab() else CreditsTab()
        }
    }

    if (showNotificationDisclosure) {
        AlertDialog(
            onDismissRequest = { showNotificationDisclosure = false },
            title = { Text("Notification access") },
            text = {
                Text(
                    "InvestTrack reads notification text on this device to detect possible " +
                        "investment credits. A detected message, amount, reference ID, and " +
                        "source app may be saved locally in the Credits Log. InvestTrack does " +
                        "not send this data off your device. Android may provide other " +
                        "notification text to the listener as well. You can revoke access " +
                        "anytime in Android Settings."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationDisclosure = false
                    onEnableAlerts()
                }) {
                    Text("Continue to settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationDisclosure = false }) {
                    Text("Not now")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentsTab() {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val investments by db.investmentDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var payoutDays by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("FD") }
    var maturityMillis by remember { mutableLongStateOf(0L) }
    var showDatePicker by remember { mutableStateOf(false) }
    val types = listOf("FD", "EQUITY", "MUTUAL_FUND", "PENSION", "BOND_PPF")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = principal,
                        onValueChange = { principal = it },
                        label = { Text("Principal") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it },
                        label = { Text("Expected rate (%)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        types.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = payoutDays,
                        onValueChange = { payoutDays = it },
                        label = { Text("Payout cycle days") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = { showDatePicker = true }) {
                            Text(
                                if (maturityMillis == 0L) "Choose maturity date"
                                else "Maturity: ${formatDate(maturityMillis)}"
                            )
                        }
                        if (maturityMillis != 0L) {
                            TextButton(onClick = { maturityMillis = 0L }) { Text("Clear") }
                        }
                    }
                    Button(
                        onClick = {
                            val principalValue = principal.toDoubleOrNull()
                            if (name.isBlank() || principalValue == null) return@Button
                            scope.launch {
                                db.investmentDao().insert(
                                    InvestmentEntity(
                                        name = name.trim(),
                                        type = selectedType,
                                        principal = principalValue,
                                        expectedRate = rate.toDoubleOrNull() ?: 0.0,
                                        maturityDateMillis = maturityMillis.takeIf { it > 0L },
                                        payoutCycleDays = payoutDays.toIntOrNull() ?: 0
                                    )
                                )
                            }
                            name = ""
                            principal = ""
                            rate = ""
                            payoutDays = ""
                            maturityMillis = 0L
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Investment")
                    }
                }
            }
        }
        items(investments, key = { it.id }) { investment ->
            InvestmentCard(investment)
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    maturityMillis = dateState.selectedDateMillis ?: 0L
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
}

@Composable
private fun InvestmentCard(investment: InvestmentEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(investment.name, fontWeight = FontWeight.Bold)
            Text("${investment.type} • ₹${"%.2f".format(investment.principal)}")
            Text("Expected rate: ${investment.expectedRate}%")
            Text(
                "Maturity: " +
                    (investment.maturityDateMillis?.let(::formatDate) ?: "Not set")
            )
        }
    }
}

@Composable
fun CreditsTab() {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val credits by db.creditDao().observeAll().collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val visibleCredits = credits.filter {
            it.kind in setOf("FD_INTEREST", "DIVIDEND", "PENSION", "INTEREST_OTHER")
        }
        if (visibleCredits.isEmpty()) {
            item {
                Text(
                    "No detected credit alerts yet.",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            items(visibleCredits, key = { it.id }) { credit ->
                CreditCard(credit)
            }
        }
    }
}

@Composable
private fun CreditCard(credit: CreditEventEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(credit.kind.replace('_', ' '), fontWeight = FontWeight.Bold)
            Text("₹${"%.2f".format(credit.amount)}")
            Text(
                listOfNotNull(
                    credit.accountTail?.let { "A/c ••••$it" },
                    credit.referenceId?.let { "Ref $it" }
                ).joinToString(" • ").ifEmpty { "Detected credit" }
            )
            Text("${formatDateTime(credit.timestampMillis)} • ${credit.sourcePackage}")
        }
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))

private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
