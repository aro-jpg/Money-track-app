package com.example.mymoneytracker

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Bundle
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var store: TransactionStore
    private var refresh by mutableIntStateOf(0)
    private val smsPermission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TransactionStore(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF5636C9), secondary = Color(0xFF16A36A))) {
                var items by remember { mutableStateOf(store.all()) }
                var showAdd by remember { mutableStateOf(false) }
                var salary by remember { mutableStateOf("0") }
                LaunchedEffect(refresh) { items = store.all() }
                val credits = items.filter { it.type == "Credit" }.sumOf { it.amount }
                val debits = items.filter { it.type == "Debit" }.sumOf { it.amount }
                val balance = credits - debits
                Column(Modifier.fillMaxSize().background(Color(0xFFF5F4FA))) {
                    Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF4321A8), Color(0xFF2877E8)))).padding(20.dp)) {
                        Text("My Money Tracker", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("Track • Manage • Save", color = Color.White.copy(alpha = .85f))
                        Spacer(Modifier.height(18.dp))
                        Text("Available balance", color = Color.White.copy(alpha = .8f))
                        Text("₹${"%,.2f".format(balance)}", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryCard("Total credited", credits, Color(0xFFE0F5E9), Modifier.weight(1f))
                        SummaryCard("Total debited", debits, Color(0xFFFFE7EA), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAdd = true }, modifier = Modifier.weight(1f)) { Text("+ Add transaction") }
                        OutlinedButton(onClick = {
                            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
                                smsPermission.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                            } else {
                                scanInbox()
                                items = store.all()
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Sync bank SMS") }
                    }
                    Text("Recent transactions", Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (items.isEmpty()) {
                        Text("No transactions yet. Add your salary or first expense.", Modifier.padding(18.dp), color = Color.Gray)
                    } else {
                        LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items, key = { it.id }) { t ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(t.category, fontWeight = FontWeight.SemiBold)
                                            Text(t.note.ifBlank { t.source }, color = Color.Gray, fontSize = 12.sp)
                                            Text(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(t.date)), color = Color.Gray, fontSize = 11.sp)
                                        }
                                        Text((if (t.type == "Credit") "+ " else "− ") + "₹${"%,.2f".format(t.amount)}",
                                            color = if (t.type == "Credit") Color(0xFF13834A) else Color(0xFFD52D45), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                if (showAdd) AddTransactionDialog(onDismiss = { showAdd = false }, onSave = { amount, type, category, note ->
                    store.add(MoneyTransaction(System.currentTimeMillis(), amount, type, category, note, System.currentTimeMillis()))
                    items = store.all()
                    showAdd = false
                })
            }
        }
    }

    private fun scanInbox() {
        val cursor: Cursor? = contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.BODY, Telephony.Sms.DATE), null, null, "${Telephony.Sms.DATE} DESC")
        cursor?.use {
            val bodyCol = it.getColumnIndex(Telephony.Sms.BODY)
            val dateCol = it.getColumnIndex(Telephony.Sms.DATE)
            var scanned = 0
            while (it.moveToNext() && scanned < 300) {
                scanned++
                val body = it.getString(bodyCol).orEmpty()
                val parsed = SmsParser.parse(body) ?: continue
                val date = it.getLong(dateCol)
                store.add(MoneyTransaction(date, parsed.amount, parsed.type, "Bank SMS",
                    parsed.description, date, "SMS (review)"))
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, amount: Double, color: Color, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontSize = 12.sp, color = Color.DarkGray)
            Text("₹${"%,.2f".format(amount)}", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddTransactionDialog(onDismiss: () -> Unit, onSave: (Double, String, String, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Debit") }
    var category by remember { mutableStateOf("Food") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = type == "Credit", onClick = { type = "Credit" }, label = { Text("Credit") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = type == "Debit", onClick = { type = "Debit" }, label = { Text("Debit") })
                }
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Description") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { amount.toDoubleOrNull()?.takeIf { it > 0 }?.let { onSave(it, type, category, note) } }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
