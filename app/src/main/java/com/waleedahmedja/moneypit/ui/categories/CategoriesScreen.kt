package com.waleedahmedja.moneypit.ui.categories

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waleedahmedja.moneypit.R
import com.waleedahmedja.moneypit.data.db.CategoryEntity
import com.waleedahmedja.moneypit.data.db.CategoryType
import com.waleedahmedja.moneypit.data.repository.CategoryError

private const val MAX_NAME_LENGTH = 30

@Composable
fun CategoriesScreen(viewModel: CategoriesViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteCount by rememberSaveable { mutableIntStateOf(0) }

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
                text = stringResource(R.string.categories_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                editingId = null
                showEditor = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.category_add))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.categories, key = { it.id }) { category ->
                CategoryRow(
                    category = category,
                    onEdit = {
                        editingId = category.id
                        showEditor = true
                    },
                    onDelete = {
                        viewModel.countUsage(category.id) { count ->
                            deleteCount = count
                            deleteId = category.id
                        }
                    }
                )
            }
        }
    }

    if (showEditor) {
        val editing = state.categories.firstOrNull { it.id == editingId }
        var error by remember(showEditor, editingId) { mutableStateOf<CategoryError?>(null) }
        CategoryEditorDialog(
            initial = editing,
            incomeEnabled = state.incomeEnabled,
            error = error,
            onDismiss = { showEditor = false },
            onSave = { name, type, iconId ->
                viewModel.save(editing, name, type, iconId) { result ->
                    if (result == null) showEditor = false else error = result
                }
            }
        )
    }

    val pendingDelete = state.categories.firstOrNull { it.id == deleteId }
    if (pendingDelete != null) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(stringResource(R.string.delete_category_title, pendingDelete.name)) },
            text = { Text(usageMessage(context, deleteCount)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(pendingDelete)
                    deleteId = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

private fun usageMessage(context: Context, count: Int): String =
    if (count == 0) context.getString(R.string.delete_category_body_none)
    else context.resources.getQuantityString(R.plurals.delete_category_body_used, count, count)

@Composable
private fun CategoryRow(category: CategoryEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryIcons.forId(category.iconId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            val typeLabel = stringResource(
                when (category.type) {
                    CategoryType.EXPENSE -> R.string.type_expense
                    CategoryType.INCOME -> R.string.type_income
                    CategoryType.BOTH -> R.string.type_both
                }
            )
            Text(
                text = if (category.isPredefined) "$typeLabel \u00B7 ${stringResource(R.string.category_default)}" else typeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Default categories cannot be edited, only deleted.
        if (!category.isPredefined) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.category_edit))
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    initial: CategoryEntity?,
    incomeEnabled: Boolean,
    error: CategoryError?,
    onDismiss: () -> Unit,
    onSave: (String, CategoryType, String) -> Unit
) {
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var typeName by rememberSaveable(initial?.id) { mutableStateOf((initial?.type ?: CategoryType.EXPENSE).name) }
    var iconId by rememberSaveable(initial?.id) { mutableStateOf(initial?.iconId ?: CategoryIcons.DEFAULT_ID) }
    val type = CategoryType.valueOf(typeName)

    val errorText = error?.let { categoryErrorText(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial == null) R.string.category_add else R.string.category_edit))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.category_name_label)) },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText != null) {
                        { Text(errorText) }
                    } else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                if (incomeEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.category_type_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                CategoryType.EXPENSE to R.string.type_expense,
                                CategoryType.INCOME to R.string.type_income,
                                CategoryType.BOTH to R.string.type_both
                            ).forEach { (option, label) ->
                                FilterChip(
                                    selected = type == option,
                                    onClick = { typeName = option.name },
                                    label = { Text(stringResource(label)) }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.category_icon_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryIcons.all.forEach { entry ->
                            val selected = entry.id == iconId
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .selectable(
                                        selected = selected,
                                        onClick = { iconId = entry.id },
                                        role = Role.RadioButton
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = entry.id,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, type, iconId) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun categoryErrorText(error: CategoryError): String = stringResource(
    when (error) {
        CategoryError.BLANK_NAME -> R.string.category_error_blank
        CategoryError.DUPLICATE_NAME -> R.string.category_error_duplicate
        CategoryError.TYPE_IN_USE -> R.string.category_error_type_in_use
        CategoryError.NOT_EDITABLE -> R.string.category_error_default
        CategoryError.SAVE_FAILED -> R.string.error_save_failed
    }
)
