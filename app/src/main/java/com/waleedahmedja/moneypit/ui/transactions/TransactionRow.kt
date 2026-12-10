package com.waleedahmedja.moneypit.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.data.db.TransactionEntity
import com.waleedahmedja.moneypit.data.db.TransactionType
import com.waleedahmedja.moneypit.domain.Money
import com.waleedahmedja.moneypit.domain.TransactionMath
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val rowDateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/**
 * One transaction line. Shared by Activity and Home's recent list (Stage 5).
 * [showDate] is false where a date header already shows the day.
 */
@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    categoryName: String?,
    currencyCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true
) {
    val colors = LocalMoneyColors.current
    val isIncome = transaction.type == TransactionType.INCOME
    val title = transaction.description
        ?: stringResource(if (isIncome) R.string.unnamed_income else R.string.unnamed_expense)
    val amountText = remember(transaction.amount, currencyCode, isIncome) {
        (if (isIncome) "+" else "\u2212") + Money.format(transaction.amount, currencyCode)
    }
    val meta = listOfNotNull(
        categoryName,
        if (showDate) rowDateFormatter.format(transaction.date) else null
    ).joinToString(" \u00B7 ")
    val planned = TransactionMath.isPlanned(transaction.date)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (meta.isNotEmpty() || planned) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (planned) {
                        if (meta.isNotEmpty()) Spacer(Modifier.width(8.dp))
                        PlannedBadge()
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium,
            color = if (isIncome) colors.income else colors.expense,
            maxLines = 1
        )
    }
}

/** Small "Planned" label for future-dated transactions. */
@Composable
fun PlannedBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Text(
        text = stringResource(R.string.planned),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
