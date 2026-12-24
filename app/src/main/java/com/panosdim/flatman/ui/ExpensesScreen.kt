package com.panosdim.flatman.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.panosdim.flatman.R
import com.panosdim.flatman.data.MainViewModel
import com.panosdim.flatman.models.Flat
import com.panosdim.flatman.models.Response
import com.panosdim.flatman.models.Transaction
import com.panosdim.flatman.paddingLarge
import com.panosdim.flatman.utils.TransactionType
import com.panosdim.flatman.utils.formatDate
import com.panosdim.flatman.utils.moneyFormat
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: MainViewModel = viewModel()

    val editTransactionSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var selectedExpense: Transaction by remember { mutableStateOf(Transaction()) }
    var showFilters by remember { mutableStateOf(false) }
    var commentQuery by remember { mutableStateOf("") }
    var minimumAmount by remember { mutableStateOf("") }
    var maximumAmount by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }

    val flatsFlow = remember(viewModel) { viewModel.getFlats() }
    val flatsResponse by flatsFlow.collectAsStateWithLifecycle(initialValue = Response.Loading)
    val flats = (flatsResponse as? Response.Success<List<Flat>>)?.data.orEmpty()
    val pagerState = rememberPagerState(pageCount = { flats.size })
    val selectedFlat = flats.getOrNull(pagerState.currentPage)
    val selectedFlatId = selectedFlat?.id

    val expensesFlow = remember(viewModel, selectedFlatId) {
        selectedFlatId?.let(viewModel::getExpenses)
    }
    val expensesResponse by expensesFlow?.collectAsStateWithLifecycle(initialValue = Response.Loading)
        ?: remember { mutableStateOf<Response<List<Transaction>>>(Response.Loading) }
    val expenses = (expensesResponse as? Response.Success<List<Transaction>>)?.data.orEmpty()
    val filteredExpenses by remember(expenses, commentQuery, minimumAmount, maximumAmount, startDate, endDate) {
        derivedStateOf {
            val min = minimumAmount.replace(',', '.').toFloatOrNull()
            val max = maximumAmount.replace(',', '.').toFloatOrNull()
            val from = runCatching { LocalDate.parse(startDate) }.getOrNull()
            val until = runCatching { LocalDate.parse(endDate) }.getOrNull()
            expenses.filter { expense ->
                expense.comment.contains(commentQuery, ignoreCase = true) &&
                    (min == null || expense.amount >= min) &&
                    (max == null || expense.amount <= max) &&
                    (from == null || runCatching { LocalDate.parse(expense.date) }.getOrNull()?.let { !it.isBefore(from) } == true) &&
                    (until == null || runCatching { LocalDate.parse(expense.date) }.getOrNull()?.let { !it.isAfter(until) } == true)
            }
        }
    }
    val hasActiveFilters = commentQuery.isNotBlank() || minimumAmount.isNotBlank() || maximumAmount.isNotBlank() ||
        startDate.isNotBlank() || endDate.isNotBlank()

    val isLoading = flatsResponse is Response.Loading

    LaunchedEffect(flatsResponse, expensesResponse) {
        val error = (flatsResponse as? Response.Error)?.errorMessage
            ?: (expensesResponse as? Response.Error)?.errorMessage
        if (error != null) Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
    }

    if (isLoading) {
        Column(
            modifier = Modifier
                .padding(paddingLarge)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier
                    .padding(paddingLarge)
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier
                        .padding(paddingLarge)
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(start = paddingLarge)
                                .fillMaxWidth()
                        ) {
                            Text(text = stringResource(id = R.string.fetching_data))
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .padding(paddingLarge)
                .imePadding()
                .navigationBarsPadding()
                .systemBarsPadding()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = paddingLarge),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedFlat?.address.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                SmallFloatingActionButton(onClick = { showFilters = true }) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = "Filter expenses",
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == pagerState.currentPage) {
                    ExpenseList(
                        expensesResponse = expensesResponse,
                        filteredExpenses = filteredExpenses,
                        hasActiveFilters = hasActiveFilters,
                        onExpenseClick = { expense ->
                            selectedExpense = expense
                            scope.launch { editTransactionSheetState.show() }
                        }
                    )
                }
            }

            if (flats.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    flats.indices.forEach { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (index == pagerState.currentPage) 10.dp else 7.dp)
                                .background(
                                    if (index == pagerState.currentPage) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                        )
                    }
                }
            }
        }
    }

    if (showFilters) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFilters = false },
            title = { Text("Filter expenses") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(commentQuery, { commentQuery = it }, label = { Text("Comment contains") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(minimumAmount, { minimumAmount = it }, label = { Text("Minimum amount") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(maximumAmount, { maximumAmount = it }, label = { Text("Maximum amount") }, modifier = Modifier.fillMaxWidth())
                    FilterDatePicker(
                        label = "From date",
                        date = startDate,
                        onDateSelected = { startDate = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilterDatePicker(
                        label = "To date",
                        date = endDate,
                        onDateSelected = { endDate = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showFilters = false }) { Text("Apply") } },
            dismissButton = {
                TextButton(onClick = {
                    commentQuery = ""
                    minimumAmount = ""
                    maximumAmount = ""
                    startDate = ""
                    endDate = ""
                }) { Text("Clear") }
            }
        )
    }

    selectedFlat?.let {
        EditTransactionSheet(
            it,
            TransactionType.EXPENSES,
            selectedExpense,
            editTransactionSheetState
        )
    }
}

@Composable
private fun ExpenseList(
    expensesResponse: Response<List<Transaction>>,
    filteredExpenses: List<Transaction>,
    hasActiveFilters: Boolean,
    onExpenseClick: (Transaction) -> Unit
) {
    val listState = rememberLazyListState()
    if (expensesResponse is Response.Loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = paddingLarge, vertical = paddingLarge),
            state = listState
        ) {
            if (expensesResponse is Response.Success && filteredExpenses.isNotEmpty()) {
                filteredExpenses.forEach { expense ->
                    item {
                        ListItem(
                            onClick = { onExpenseClick(expense) },
                            supportingContent = {
                                if (expense.comment.isNotBlank()) Text(expense.comment)
                            },
                            trailingContent = {
                                Text(
                                    text = moneyFormat(expense.amount),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        ) {
                            Text(expense.date.formatDate(), style = MaterialTheme.typography.headlineSmall)
                        }
                        HorizontalDivider()
                    }
                }
            } else if (expensesResponse is Response.Success) {
                item {
                    Card(
                        modifier = Modifier.padding(paddingLarge).fillMaxWidth().wrapContentHeight(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(paddingLarge),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null)
                            Text(
                                if (hasActiveFilters) "No expenses match the filters"
                                else stringResource(id = R.string.no_expenses)
                            )
                        }
                    }
                }
            }
        }
    }
}
