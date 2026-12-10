package com.waleedahmedja.moneypit.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.domain.TypeFilter
import com.waleedahmedja.moneypit.ui.categories.CategoryIcons
import com.waleedahmedja.moneypit.ui.components.MonthSelector
import com.waleedahmedja.moneypit.ui.components.formatMonth
import com.waleedahmedja.moneypit.ui.transactions.TransactionRow
import com.waleedahmedja.moneypit.ui.theme.LocalMoneyColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM")

@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.deleted_snackbar)
    val undoLabel = stringResource(R.string.undo)

    // Insets are already handled by the outer scaffold, so this one adds none.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = LocalMoneyColors.current.accent,
                contentColor = LocalMoneyColors.current.onAccent
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
            }
        }
    ) { padding ->
        // Header controls are list items so they scroll away and leave room when the keyboard is open.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.nav_activity),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            item(key = "month") {
                MonthSelector(
                    month = state.month,
                    canGoPrevious = state.canGoPrevious,
                    canGoNext = state.canGoNext,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth
                )
            }
            item(key = "search") {
                SearchField(query = state.filters.query, onQueryChange = viewModel::onQueryChange)
            }
            item(key = "filters") {
                FilterBar(
                    state = state,
                    onType = viewModel::onTypeFilter,
                    onCategory = viewModel::onCategoryFilter
                )
            }

            if (!state.isLoading) {
                if (!state.monthHasTransactions) {
                    item(key = "empty-month") {
                        MessageCard(
                            title = stringResource(R.string.activity_empty_month_title, formatMonth(state.month)),
                            body = stringResource(R.string.activity_empty_month_body)
                        )
                    }
                } else if (state.groups.isEmpty()) {
                    item(key = "no-matches") {
                        MessageCard(
                            title = stringResource(R.string.activity_no_matches_title),
                            body = stringResource(R.string.activity_no_matches_body),
                            actionLabel = stringResource(R.string.clear_filters),
                            onAction = viewModel::clearFilters
                        )
                    }
                } else {
                    state.groups.forEach { group ->
                        item(key = "header-${group.date}") { DayHeader(group.date) }
                        items(group.rows, key = { it.transaction.id }) { row ->
                            SwipeableTransaction(
                                row = row,
                                currencyCode = state.currencyCode,
                                onClick = { onEditClick(row.transaction.id) },
                                onDelete = {
                                    val deleted = row.transaction
                                    viewModel.delete(deleted)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = deletedMessage,
                                            actionLabel = undoLabel,
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.undoDelete(deleted)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBar(
    state: ActivityUiState,
    onType: (TypeFilter) -> Unit,
    onCategory: (String?) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // The type filter only exists when income tracking is on.
        if (state.incomeEnabled) {
            TypeFilter.entries.forEach { type ->
                FilterChip(
                    selected = state.filters.type == type,
                    onClick = { onType(type) },
                    label = {
                        Text(
                            stringResource(
                                when (type) {
                                    TypeFilter.ALL -> R.string.filter_all
                                    TypeFilter.EXPENSE -> R.string.filter_expenses
                                    TypeFilter.INCOME -> R.string.filter_income
                                }
                            )
                        )
                    }
                )
            }
        }
        CategoryFilter(state = state, onCategory = onCategory)
    }
}

@Composable
private fun CategoryFilter(state: ActivityUiState, onCategory: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.categoryOptions.firstOrNull { it.id == state.filters.categoryId }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(selected?.name ?: stringResource(R.string.filter_category)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.filter_all_categories)) },
                onClick = {
                    onCategory(null)
                    expanded = false
                }
            )
            state.categoryOptions.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name) },
                    leadingIcon = { Icon(CategoryIcons.forId(category.iconId), contentDescription = null) },
                    onClick = {
                        onCategory(category.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate) {
    val today = LocalDate.now()
    val label = when (date) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> dayHeaderFormatter.format(date)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransaction(
    row: ActivityRow,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                currentOnDelete()
                true
            } else {
                false
            }
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.clip(MaterialTheme.shapes.medium),
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.error)
                        .padding(end = 20.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }
    ) {
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            TransactionRow(
                transaction = row.transaction,
                categoryName = row.categoryName,
                currencyCode = currencyCode,
                onClick = onClick,
                showDate = false // the date header above already shows the day
            )
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
