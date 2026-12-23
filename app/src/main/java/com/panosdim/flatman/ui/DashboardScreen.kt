package com.panosdim.flatman.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.panosdim.flatman.R
import com.panosdim.flatman.data.MainViewModel
import com.panosdim.flatman.data.YearlySavings
import com.panosdim.flatman.models.Flat
import com.panosdim.flatman.models.Response
import com.panosdim.flatman.utils.formatDate
import com.panosdim.flatman.utils.moneyFormat
import com.panosdim.flatman.utils.toLocalDate
import java.math.BigDecimal
import java.time.LocalDate

@Composable
fun DashboardScreen(viewModel: MainViewModel = viewModel()) {
    val flatsFlow = remember(viewModel) { viewModel.getFlats() }
    val savingsFlow = remember(viewModel) { viewModel.getSavings() }
    val lastYearFlow = remember(viewModel) { viewModel.getLastYearSavings() }
    val yearlyFlow = remember(viewModel) { viewModel.getYearlySavings() }
    val flatsResponse: Response<List<Flat>> by flatsFlow.collectAsStateWithLifecycle(initialValue = Response.Loading)
    val savings by savingsFlow.collectAsStateWithLifecycle(initialValue = BigDecimal.ZERO)
    val lastYearSavings by lastYearFlow.collectAsStateWithLifecycle(initialValue = BigDecimal.ZERO)
    val yearlySavings by yearlyFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    when (val response = flatsResponse) {
        is Response.Loading -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.fetching_data), modifier = Modifier.padding(top = 12.dp))
        }
        is Response.Error -> Text(
            text = response.errorMessage,
            modifier = Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.error
        )
        is Response.Success -> DashboardContent(response.data, savings, lastYearSavings, yearlySavings)
    }
}

@Composable
private fun DashboardContent(
    flats: List<Flat>, savings: BigDecimal, lastYearSavings: BigDecimal,
    yearlySavings: List<YearlySavings>
) {
    val today = LocalDate.now()
    val endingSoon = flats.filter { flat ->
        flat.lessee?.end?.toLocalDate()?.let { end ->
            !end.isBefore(today) && !end.isAfter(today.plusDays(30))
        } ?: false
    }.sortedBy { it.lessee?.end }
    val expired = flats.filter { it.lessee?.end?.toLocalDate()?.isBefore(today) == true }
        .sortedByDescending { it.lessee?.end }
    val monthlyRent = flats.filter { it.lessee != null && !it.lessee!!.end.toLocalDate().isBefore(today) }
        .sumOf { it.lessee!!.rent.toDouble() }.toBigDecimal()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.dashboard_overview), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            DashboardCard {
                Text(stringResource(R.string.savings), style = MaterialTheme.typography.titleMedium)
                Text(moneyFormat(savings), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${stringResource(R.string.last_year)}: ${moneyFormat(lastYearSavings)}",
                    style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${stringResource(R.string.dashboard_monthly_rent)}: ${moneyFormat(monthlyRent)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item { YearlySavingsChart(yearlySavings) }
        if (flats.isNotEmpty()) {
            item {
                DashboardCard {
                    Text(
                        stringResource(R.string.dashboard_flat_savings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    flats.forEach { flat ->
                        FlatSavingsRow(flat)
                    }
                }
            }
        }
        if (flats.isEmpty()) {
            item { Text(stringResource(R.string.dashboard_no_properties)) }
        } else {
            item {
                Text(stringResource(R.string.dashboard_contracts), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
            }
            if (endingSoon.isEmpty() && expired.isEmpty()) {
                item { Text(stringResource(R.string.dashboard_no_contracts)) }
            }
            items(endingSoon + expired, key = { it.id ?: it.address }) { flat ->
                val end = flat.lessee?.end.orEmpty()
                DashboardCard {
                    Text(flat.address, style = MaterialTheme.typography.titleMedium)
                    Text(flat.lessee?.name.orEmpty())
                    Text(
                        if (end.toLocalDate().isBefore(today))
                            stringResource(R.string.dashboard_contract_ended, end.formatDate())
                        else stringResource(R.string.dashboard_contract_ends, end.formatDate()),
                        color = if (end.toLocalDate().isBefore(today)) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun YearlySavingsChart(years: List<YearlySavings>) {
    DashboardCard {
        Text(stringResource(R.string.dashboard_yearly_savings), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        if (years.isEmpty()) {
            Text(stringResource(R.string.dashboard_no_yearly_savings),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val maxPositive = years.filter { it.amount.signum() > 0 }
                .maxOfOrNull { it.amount.toDouble() } ?: 0.0
            val maxNegative = years.filter { it.amount.signum() < 0 }
                .maxOfOrNull { it.amount.abs().toDouble() } ?: 0.0
            val positiveColor = MaterialTheme.colorScheme.primary
            val negativeColor = MaterialTheme.colorScheme.error
            val axisColor = MaterialTheme.colorScheme.outline
            // Keep space for both sides of zero when losses are present.
            val positiveHeight = if (maxPositive > 0 || maxNegative == 0.0) 100.dp else 0.dp
            val negativeHeight = if (maxNegative > 0) 100.dp else 0.dp
            Box(modifier = Modifier.fillMaxWidth()) {
                if (maxNegative > 0) {
                    Canvas(modifier = Modifier.fillMaxWidth()
                        .padding(top = positiveHeight).height(1.dp)) {
                        drawLine(axisColor, start = androidx.compose.ui.geometry.Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx())
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    years.forEach { entry ->
                        val negative = entry.amount.signum() < 0
                        val ratio = if (negative) {
                            entry.amount.abs().toDouble() / maxNegative
                        } else if (maxPositive > 0) {
                            entry.amount.toDouble() / maxPositive
                        } else 0.0
                        val barHeight = (100f * ratio.toFloat().coerceIn(0f, 1f)).dp
                        val color: Color = if (negative) negativeColor else positiveColor
                        val description = stringResource(R.string.dashboard_year_savings_value,
                            entry.year, moneyFormat(entry.amount))
                        Column(
                            modifier = Modifier.weight(1f).semantics { contentDescription = description },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(positiveHeight),
                                contentAlignment = Alignment.BottomCenter) {
                                if (!negative && entry.amount.signum() != 0) {
                                    Box(modifier = Modifier.fillMaxWidth().height(barHeight)
                                        .background(color, MaterialTheme.shapes.small))
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(negativeHeight),
                                contentAlignment = Alignment.TopCenter) {
                                if (negative) {
                                    Box(modifier = Modifier.fillMaxWidth().height(barHeight)
                                        .background(color, MaterialTheme.shapes.small))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(entry.year.toString(), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            // Values live in full-width rows so none are truncated when columns are narrow.
            years.forEach { entry ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(entry.year.toString(), style = MaterialTheme.typography.bodySmall)
                    Text(moneyFormat(entry.amount), style = MaterialTheme.typography.bodySmall,
                        color = if (entry.amount.signum() < 0) negativeColor else positiveColor)
                }
            }
        }
    }
}

@Composable
private fun FlatSavingsRow(flat: Flat, viewModel: MainViewModel = viewModel()) {
    val flatId = flat.id ?: return
    val flatSavingsFlow = remember(viewModel, flatId) { viewModel.getSavings(flatId) }
    val flatSavings by flatSavingsFlow.collectAsStateWithLifecycle(initialValue = BigDecimal.ZERO)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = flat.address,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = moneyFormat(flatSavings),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DashboardCard(content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}
