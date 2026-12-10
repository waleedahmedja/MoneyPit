package com.waleedahmedja.moneypit.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.waleedahmedja.moneypit.BuildConfig
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.ProjectLinks

/** Opens [url] only because the user tapped. Returns false if nothing on the device can open it. */
private fun openLink(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    true
} catch (e: ActivityNotFoundException) {
    false
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenDocument: (LegalDocument) -> Unit
) {
    val context = LocalContext.current
    val noAppMessage = stringResource(R.string.about_no_app)
    fun open(url: String) {
        if (!openLink(context, url)) Toast.makeText(context, noAppMessage, Toast.LENGTH_LONG).show()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(
                text = stringResource(R.string.about_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.version_format, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.built_by),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionLabel(stringResource(R.string.about_project))
            SettingsCard {
                NavRow(
                    title = stringResource(R.string.about_github),
                    body = stringResource(R.string.about_github_body),
                    onClick = { open(ProjectLinks.REPOSITORY) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavRow(
                    title = stringResource(R.string.about_report_bug),
                    body = stringResource(R.string.about_report_bug_body),
                    onClick = { open(ProjectLinks.ISSUES) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavRow(
                    title = stringResource(R.string.about_request_feature),
                    body = stringResource(R.string.about_request_feature_body),
                    onClick = { open(ProjectLinks.ISSUES) }
                )
            }

            SectionLabel(stringResource(R.string.about_legal))
            SettingsCard {
                LegalDocument.entries.forEachIndexed { index, document ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavRow(
                        title = stringResource(document.title),
                        body = stringResource(R.string.legal_offline_note),
                        onClick = { onOpenDocument(document) }
                    )
                }
            }
        }
    }
}
