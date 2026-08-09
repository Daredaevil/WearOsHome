package com.arcos.launcher.ui.common

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.*

@Composable
fun RationaleDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = { Text("Improve your Orbit") },
        text = { Text("Arc OS uses sensors to surface the right apps at the right time. Your data never leaves this watch.") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Grant")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Later")
            }
        }
    )
}
