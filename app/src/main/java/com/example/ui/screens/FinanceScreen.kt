package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.FinanceEntryEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.tools.FinanceCalculators
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun FinanceScreen(
    state: GoluUiState,
    onBack: () -> Unit,
    onAddEntry: (String, Double, Boolean, String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onAddShopping: (String, Double) -> Unit,
    onToggleShopping: (ShoppingItemEntity) -> Unit,
    onDeleteShopping: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors

    var entryTitle by rememberSaveable { mutableStateOf("") }
    var entryAmount by rememberSaveable { mutableStateOf("") }
    var isIncome by rememberSaveable { mutableStateOf(false) }

    var principal by rememberSaveable { mutableStateOf("500000") }
    var ratePct by rememberSaveable { mutableStateOf("9.5") }
    var tenureMonths by rememberSaveable { mutableStateOf("60") }

    var ctc by rememberSaveable { mutableStateOf("600000") }
    var deductPct by rememberSaveable { mutableStateOf("12") }

    var wageRate by rememberSaveable { mutableStateOf("800") }
    var wageDays by rememberSaveable { mutableStateOf("26") }

    var shopName by rememberSaveable { mutableStateOf("") }
    var shopCost by rememberSaveable { mutableStateOf("") }

    val totalIncome = state.financeEntries.filter { it.isIncome }.sumOf { it.amount }
    val totalExpense = state.financeEntries.filter { !it.isIncome }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    val emi = FinanceCalculators.calculateEmi(
        principal.toDoubleOrNull() ?: 0.0,
        ratePct.toDoubleOrNull() ?: 0.0,
        tenureMonths.toIntOrNull() ?: 0
    )
    val (grossMo, netMo) = FinanceCalculators.calculateMonthlySalary(
        ctc.toDoubleOrNull() ?: 0.0,
        deductPct.toDoubleOrNull() ?: 0.0
    )
    val monthlyWage = FinanceCalculators.calculateDailyWage(
        wageRate.toDoubleOrNull() ?: 0.0,
        wageDays.toDoubleOrNull() ?: 0.0,
        0.0,
        0.0
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Finance & Life", "Local expenses, income, EMI, salary & shopping", "OFFLINE", onBack = onBack)
        }

        // Balance summary
        item {
            Row(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryBox("Income", "₹${"%.0f".format(totalIncome)}", colors.accentSuccess, Modifier.weight(1f))
                SummaryBox("Expense", "₹${"%.0f".format(totalExpense)}", colors.accentDanger, Modifier.weight(1f))
                SummaryBox("Balance", "₹${"%.0f".format(balance)}", colors.glowCore, Modifier.weight(1f))
            }
        }

        // Log Expense / Income
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { isIncome = false },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (!isIncome) colors.accentDanger.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Expense", color = if (!isIncome) colors.accentDanger else colors.textSecondary) }
                        OutlinedButton(
                            onClick = { isIncome = true },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isIncome) colors.accentSuccess.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Income", color = if (isIncome) colors.accentSuccess else colors.textSecondary) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = entryTitle,
                            onValueChange = { entryTitle = it },
                            label = { Text("Title") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = entryAmount,
                            onValueChange = { entryAmount = it },
                            label = { Text("₹ Amount") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val amt = entryAmount.toDoubleOrNull()
                            if (entryTitle.isBlank() || amt == null || amt <= 0.0) {
                                onNotify("Enter a valid title and positive amount")
                            } else {
                                onAddEntry(entryTitle.trim(), amt, isIncome, if (isIncome) "Income" else "Expense")
                                entryTitle = ""
                                entryAmount = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Save Local Entry")
                    }
                }
            }
        }

        items(state.financeEntries.take(8), key = { it.id }) { e: FinanceEntryEntity ->
            HoloCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(e.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(e.category, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                    Text(
                        "${if (e.isIncome) "+" else "-"}₹${"%.0f".format(e.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (e.isIncome) colors.accentSuccess else colors.accentDanger
                    )
                    IconButton(onClick = { onDeleteEntry(e.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = colors.textTertiary)
                    }
                }
            }
        }

        // EMI, Salary & Wage Calculators
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EMI CALCULATOR", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Loan ₹") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ratePct, onValueChange = { ratePct = it }, label = { Text("Rate %") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(0.7f))
                        OutlinedTextField(value = tenureMonths, onValueChange = { tenureMonths = it }, label = { Text("Mos") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(0.6f))
                    }
                    Text("Monthly EMI: ₹${"%.0f".format(emi.monthlyEmi)} • Interest: ₹${"%.0f".format(emi.totalInterest)}", style = MaterialTheme.typography.titleMedium, color = colors.glowCore)

                    Spacer(Modifier.height(4.dp))
                    Text("SALARY & DAILY WAGE", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = ctc, onValueChange = { ctc = it }, label = { Text("Annual CTC") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = deductPct, onValueChange = { deductPct = it }, label = { Text("Deduct %") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(0.7f))
                    }
                    Text("Gross/mo: ₹${"%.0f".format(grossMo)} • Est. Net/mo: ₹${"%.0f".format(netMo)}", style = MaterialTheme.typography.bodyMedium, color = colors.accentSuccess)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = wageRate, onValueChange = { wageRate = it }, label = { Text("₹/Day") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wageDays, onValueChange = { wageDays = it }, label = { Text("Days") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(1f))
                    }
                    Text("Total Wage: ₹${"%.0f".format(monthlyWage)}", style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                }
            }
        }

        // Shopping List
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val estTotal = state.shoppingItems.filter { !it.isChecked }.sumOf { it.estimatedCost }
                    Text("SHOPPING LIST (EST. ₹${"%.0f".format(estTotal)})", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Item") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = shopCost, onValueChange = { shopCost = it }, label = { Text("₹") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.weight(0.7f))
                        Button(
                            onClick = {
                                if (shopName.isNotBlank()) {
                                    onAddShopping(shopName.trim(), shopCost.toDoubleOrNull() ?: 0.0)
                                    shopName = ""; shopCost = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.height(52.dp)
                        ) { Text("Add") }
                    }
                    state.shoppingItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleShopping(item) }) {
                                Icon(if (item.isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = "Toggle item", tint = if (item.isChecked) colors.accentSuccess else colors.glowPrimary)
                            }
                            Text(
                                "${item.name}${if (item.estimatedCost > 0) " (₹${"%.0f".format(item.estimatedCost)})" else ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.isChecked) colors.textTertiary else colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteShopping(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete item", tint = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    HoloCard(contentPadding = 12.dp, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = GoluDesign.colors.textTertiary)
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, maxLines = 1)
        }
    }
}
