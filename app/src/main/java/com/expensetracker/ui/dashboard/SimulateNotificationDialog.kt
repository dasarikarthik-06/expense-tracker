package com.expensetracker.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.expensetracker.domain.model.RawNotificationData
import com.expensetracker.notification.NotificationProcessor

@Composable
fun SimulateNotificationDialog(
    processor: NotificationProcessor,
    onDismiss: () -> Unit
) {
    var selectedPackage by remember { mutableStateOf("com.google.android.apps.messaging") }
    var title by remember { mutableStateOf("VK-HDFCBK") }
    var text by remember {
        mutableStateOf("Your account XX1234 is debited by INR 1,250.00 towards AMAZON on 26-Nov-2026. Ref: UPI776655")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simulate Notification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Preset Scenarios:",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SuggestionChip(
                        onClick = {
                            selectedPackage = "com.google.android.apps.messaging"
                            title = "VK-HDFCBK"
                            text = "Your account XX1234 is debited by INR 1,250 towards AMAZON on 26-Nov-2026. Ref: UPI1234"
                        },
                        label = { Text("HDFC Debit") }
                    )
                    SuggestionChip(
                        onClick = {
                            selectedPackage = "com.phonepe.app"
                            title = "Payment Successful"
                            text = "Paid ₹ 350 to SWIGGY. Txn ID: UPI_987654321"
                        },
                        label = { Text("PhonePe") }
                    )
                    SuggestionChip(
                        onClick = {
                            selectedPackage = "com.google.android.apps.messaging"
                            title = "SBINBNK"
                            text = "INR 25,000.00 credited to a/c 9876 from SALARY. Ref: TXN9988"
                        },
                        label = { Text("Salary") }
                    )
                }

                OutlinedTextField(
                    value = selectedPackage,
                    onValueChange = { selectedPackage = it },
                    label = { Text("App Package Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title / Sender ID") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Notification Text") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    processor.process(
                        RawNotificationData(
                            packageName = selectedPackage,
                            title = title,
                            text = text,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                    onDismiss()
                }
            ) {
                Text("Simulate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
