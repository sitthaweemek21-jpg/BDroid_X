package com.example.bd2modmanager.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bd2modmanager.i18n.I18n
import com.example.bd2modmanager.i18n.tr

/** Language picker. [dismissible] is false on first launch (a choice is required). */
@Composable
fun LanguageDialog(
    initial: String,
    dismissible: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var picked by remember { mutableStateOf(initial) }

    @Composable
    fun Option(label: String, code: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { picked = code }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = picked == code, onClick = { picked = code })
            Text(label)
        }
    }

    AlertDialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        title = { Text(tr("Choose language")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Option(tr("System default"), I18n.SYSTEM)
                I18n.languages.forEach { Option(it.nativeName, it.code) }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(picked) }) { Text(tr("Apply")) } },
        dismissButton = if (dismissible) {
            { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
        } else null
    )
}
