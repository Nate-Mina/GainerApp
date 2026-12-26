package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomMealEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodLogEntryEntity
import com.example.data.local.GroceryItemEntity
import com.example.data.local.MealSlot
import com.example.data.local.UserProfileEntity
import com.example.domain.FitnessCalculations
import com.example.domain.QuickBooster
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.FgCard
import com.example.ui.components.FgEmptyState
import com.example.ui.components.FgEyebrow
import com.example.ui.components.FgPill
import com.example.ui.components.FgProgressBar
import com.example.ui.theme.FloorGainTokens
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.viewmodel.BarcodeState
import com.example.ui.viewmodel.DailyMacroSummary
import com.example.ui.viewmodel.FoodSearchState
import com.example.ui.viewmodel.NutritionSubTab

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    selectedSubTab: NutritionSubTab,
    onSelectSubTab: (NutritionSubTab) -> Unit,
    profile: UserProfileEntity,
    todayLogs: List<FoodLogEntryEntity>,
    todayMacros: DailyMacroSummary,
    localFoods: List<FoodItemEntity>,
    customMeals: List<CustomMealEntity>,
    groceries: List<GroceryItemEntity>,
    foodSearchQuery: String,
    foodSearchState: FoodSearchState,
    barcodeState: BarcodeState,
    onToggleMeal: (FoodLogEntryEntity) -> Unit,
    onDeleteFoodLog: (FoodLogEntryEntity) -> Unit,
    onAddBooster: (QuickBooster) -> Unit,
    onLogFoodItem: (FoodItemEntity, Double, MealSlot) -> Unit,
    onLogCustomEntry: (String, Double, Double, Double, Double, MealSlot, Boolean) -> Unit,
    onLogCustomMeal: (CustomMealEntity) -> Unit,
    onDeleteCustomMeal: (CustomMealEntity) -> Unit,
    onResetDay: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchOnline: () -> Unit,
    onLookupBarcode: (String) -> Unit,
    onResetBarcode: () -> Unit,
    onToggleGrocery: (GroceryItemEntity) -> Unit,
    onAddGrocery: (String, String) -> Unit,
    onDeleteGrocery: (GroceryItemEntity) -> Unit,
    onResetGroceries: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val ext = FloorGainTokens.colors
    var showScanner by remember { mutableStateOf(false) }
    var foodToLog by remember { mutableStateOf<FoodItemEntity?>(null) }

    LaunchedEffect(barcodeState) {
        if (barcodeState is BarcodeState.Found) {
            showScanner = false
            foodToLog = barcodeState.item
            onResetBarcode()
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            barcodeState = barcodeState,
            onBarcodeDetected = onLookupBarcode,
            onDismiss = {
                showScanner = false
                onResetBarcode()
            }
        )
    }

    foodToLog?.let { item ->
        LogFoodServingDialog(
            food = item,
            onConfirm = { servings, slot ->
                onLogFoodItem(item, servings, slot)
                foodToLog = null
            },
            onDismiss = { foodToLog = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            // Segmented Sub-Tabs: Log · Foods · Micros · Groceries
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.cardSubtle)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NutritionSubTab.entries.forEach { tab ->
                    val active = tab == selectedSubTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) ext.track else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                            .clickable { onSelectSubTab(tab) }
                            .padding(vertical = 8.dp)
                            .testTag("nutrition_subtab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            when (selectedSubTab) {
                NutritionSubTab.LOG -> NutritionLogTab(
                    profile = profile,
                    todayLogs = todayLogs,
                    todayMacros = todayMacros,
                    customMeals = customMeals,
                    onToggleMeal = onToggleMeal,
                    onDeleteFoodLog = onDeleteFoodLog,
                    onAddBooster = onAddBooster,
                    onLogCustomEntry = onLogCustomEntry,
                    onLogCustomMeal = onLogCustomMeal,
                    onDeleteCustomMeal = onDeleteCustomMeal,
                    onResetDay = onResetDay,
                    onOpenScanner = { showScanner = true }
                )

                NutritionSubTab.FOODS -> NutritionFoodsTab(
                    query = foodSearchQuery,
                    localFoods = localFoods,
                    searchState = foodSearchState,
                    onQueryChange = onSearchQueryChange,
                    onSearchOnline = onSearchOnline,
                    onOpenScanner = { showScanner = true },
                    onPickFood = { foodToLog = it }
                )

                NutritionSubTab.MICROS -> NutritionMicrosTab(todayMacros = todayMacros)

                NutritionSubTab.GROCERIES -> NutritionGroceriesTab(
                    groceries = groceries,
                    onToggle = onToggleGrocery,
                    onAdd = onAddGrocery,
                    onDelete = onDeleteGrocery,
                    onReset = onResetGroceries,
                    onShowToast = onShowToast
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NutritionLogTab(
    profile: UserProfileEntity,
    todayLogs: List<FoodLogEntryEntity>,
    todayMacros: DailyMacroSummary,
    customMeals: List<CustomMealEntity>,
    onToggleMeal: (FoodLogEntryEntity) -> Unit,
    onDeleteFoodLog: (FoodLogEntryEntity) -> Unit,
    onAddBooster: (QuickBooster) -> Unit,
    onLogCustomEntry: (String, Double, Double, Double, Double, MealSlot, Boolean) -> Unit,
    onLogCustomMeal: (CustomMealEntity) -> Unit,
    onDeleteCustomMeal: (CustomMealEntity) -> Unit,
    onResetDay: () -> Unit,
    onOpenScanner: () -> Unit
) {
    val ext = FloorGainTokens.colors
    var snackName by remember { mutableStateOf("") }
    var snackCals by remember { mutableStateOf("") }
    var snackProt by remember { mutableStateOf("") }
    var snackCarbs by remember { mutableStateOf("") }
    var snackFat by remember { mutableStateOf("") }
    var saveTemplate by remember { mutableStateOf(false) }
    var swapsExpanded by remember { mutableStateOf(false) }

    val defaultMeals = todayLogs.filter { it.templateKey != null }
    val customEntries = todayLogs.filter { it.templateKey == null }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily Macro Summary Card
        item {
            FgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        FgEyebrow("Daily Target")
                        Text("${profile.calorieTarget} kcal Meal Plan", style = MaterialTheme.typography.titleLarge)
                    }
                    Row {
                        IconButton(onClick = onOpenScanner, modifier = Modifier.testTag("scan_barcode_button")) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan food barcode", tint = ext.sky)
                        }
                        TextButton(onClick = onResetDay) { Text("Reset") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                MacroMeterRow("Calories", todayMacros.calories.toInt(), profile.calorieTarget, "kcal", ext.amber)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        MacroMeterRow("Protein", todayMacros.proteinG.toInt(), profile.proteinTargetG, "g", ext.sky)
                    }
                    Column(Modifier.weight(1f)) {
                        MacroMeterRow("Carbs", todayMacros.carbsG.toInt(), profile.carbsTargetG, "g", ext.emeraldGlow)
                    }
                    Column(Modifier.weight(1f)) {
                        MacroMeterRow("Fat", todayMacros.fatG.toInt(), profile.fatTargetG, "g", ext.rose)
                    }
                }
            }
        }

        // FloorGain 155 Core Daily Meals
        items(defaultMeals, key = { it.id }) { meal ->
            val checked = meal.isCompleted
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleMeal(meal) }
                    .testTag("meal_${meal.templateKey}"),
                shape = RoundedCornerShape(14.dp),
                color = if (checked) ext.emeraldSoft.copy(alpha = 0.14f) else ext.cardSubtle,
                border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border)
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (checked) MaterialTheme.colorScheme.primary else ext.track),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checked) {
                            Icon(Icons.Rounded.Check, contentDescription = "Logged", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                meal.name,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${meal.calories.toInt()} kcal · ${meal.proteinG.toInt()}g P",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.emeraldGlow
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(meal.description, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }
            }
        }

        // 2-Week Scale Rule Boosters + Custom Meal Creator
        item {
            FgCard {
                FgEyebrow("2-Week Scale Rule Booster")
                Text("Quick Add / Custom Meal", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FitnessCalculations.QUICK_BOOSTERS.forEach { booster ->
                        FilledTonalButton(
                            onClick = { onAddBooster(booster) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("booster_${booster.id}")
                        ) {
                            Text(booster.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = snackName,
                    onValueChange = { snackName = it },
                    placeholder = { Text("Meal or snack name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = snackCals,
                        onValueChange = { snackCals = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("kcal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = snackProt,
                        onValueChange = { snackProt = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("P(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = snackCarbs,
                        onValueChange = { snackCarbs = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("C(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = snackFat,
                        onValueChange = { snackFat = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("F(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { saveTemplate = !saveTemplate }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (saveTemplate) MaterialTheme.colorScheme.primary else ext.track),
                            contentAlignment = Alignment.Center
                        ) {
                            if (saveTemplate) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text("Save as reusable meal", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    Button(
                        onClick = {
                            val c = snackCals.toDoubleOrNull() ?: 0.0
                            if (snackName.isNotBlank() && c > 0) {
                                onLogCustomEntry(
                                    snackName,
                                    c,
                                    snackProt.toDoubleOrNull() ?: 0.0,
                                    snackCarbs.toDoubleOrNull() ?: 0.0,
                                    snackFat.toDoubleOrNull() ?: 0.0,
                                    MealSlot.SNACK,
                                    saveTemplate
                                )
                                snackName = ""; snackCals = ""; snackProt = ""; snackCarbs = ""; snackFat = ""
                                saveTemplate = false
                            }
                        },
                        enabled = snackName.isNotBlank() && (snackCals.toDoubleOrNull() ?: 0.0) > 0
                    ) {
                        Text("Add")
                    }
                }

                // Logged Extras
                if (customEntries.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FgEyebrow("Extra Logged Today")
                    Spacer(Modifier.height(4.dp))
                    customEntries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.cardSubtle)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${entry.calories.toInt()} kcal · ${entry.proteinG.toInt()}g P · ${entry.carbsG.toInt()}g C · ${entry.fatG.toInt()}g F",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted
                                )
                            }
                            IconButton(onClick = { onDeleteFoodLog(entry) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove entry", tint = ext.textDim, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Saved Custom Meals
                if (customMeals.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FgEyebrow("Saved Custom Meals")
                    Spacer(Modifier.height(4.dp))
                    customMeals.forEach { meal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.cardSubtle)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(meal.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${meal.calories.toInt()} kcal · ${meal.proteinG.toInt()}g P",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.emeraldGlow
                                )
                            }
                            Row {
                                IconButton(onClick = { onLogCustomMeal(meal) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Log saved meal", tint = ext.emeraldGlow)
                                }
                                IconButton(onClick = { onDeleteCustomMeal(meal) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Delete saved meal", tint = ext.textDim, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Best Calorie-Dense Swaps collapsible card from FloorGain 155
        item {
            FgCard(modifier = Modifier.clickable { swapsExpanded = !swapsExpanded }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Best Calorie-Dense Swaps", style = MaterialTheme.typography.titleMedium)
                    Icon(
                        if (swapsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ext.textMuted
                    )
                }
                AnimatedVisibility(visible = swapsExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FitnessCalculations.CALORIE_SWAPS.forEach { cat ->
                            Column {
                                Text(cat.title, style = MaterialTheme.typography.labelLarge, color = ext.emeraldGlow)
                                Text(cat.items, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionFoodsTab(
    query: String,
    localFoods: List<FoodItemEntity>,
    searchState: FoodSearchState,
    onQueryChange: (String) -> Unit,
    onSearchOnline: () -> Unit,
    onOpenScanner: () -> Unit,
    onPickFood: (FoodItemEntity) -> Unit
) {
    val ext = FloorGainTokens.colors
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search foods or brands…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("food_search_input")
                    )
                    IconButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.testTag("foods_scan_barcode_button")
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan barcode", tint = ext.sky)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${localFoods.size} offline foods cached",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                    OutlinedButton(
                        onClick = onSearchOnline,
                        enabled = query.trim().length >= 2 && searchState !is FoodSearchState.Loading,
                        modifier = Modifier.testTag("search_open_food_facts_button")
                    ) {
                        if (searchState is FoodSearchState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Search Open Food Facts")
                        }
                    }
                }
                if (searchState is FoodSearchState.Error) {
                    Spacer(Modifier.height(6.dp))
                    Text(searchState.message, style = MaterialTheme.typography.bodySmall, color = ext.rose)
                }
            }
        }

        if (localFoods.isEmpty()) {
            item {
                FgEmptyState(
                    icon = Icons.Rounded.Restaurant,
                    title = "No local foods matched",
                    message = "Tap 'Search Open Food Facts' or scan a barcode to fetch it."
                )
            }
        } else {
            items(localFoods, key = { it.id }) { food ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPickFood(food) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(food.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                buildString {
                                    if (food.brand.isNotBlank()) append("${food.brand} · ")
                                    append(food.servingLabel)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                            Text(
                                "P ${"%.0f".format(food.proteinG)}g · C ${"%.0f".format(food.carbsG)}g · F ${"%.0f".format(food.fatG)}g",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.sky
                            )
                        }
                        FgPill(
                            text = "${food.calories.toInt()} kcal",
                            containerColor = ext.amberSoft,
                            contentColor = ext.amber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionMicrosTab(todayMacros: DailyMacroSummary) {
    val ext = FloorGainTokens.colors
    val entries = listOf(
        Triple("fiber", todayMacros.fiberG, ext.emeraldGlow),
        Triple("sugar", todayMacros.sugarG, ext.rose),
        Triple("sodium", todayMacros.sodiumMg, ext.amber),
        Triple("calcium", todayMacros.calciumMg, ext.sky),
        Triple("iron", todayMacros.ironMg, ext.rose),
        Triple("vitC", todayMacros.vitaminCMg, ext.amber),
        Triple("vitD", todayMacros.vitaminDMcg, ext.sky),
        Triple("potassium", todayMacros.potassiumMg, ext.emeraldGlow),
        Triple("magnesium", todayMacros.magnesiumMg, ext.emeraldGlow)
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FgCard {
                FgEyebrow("Cronometer-Style Breakdown")
                Text("Daily Micronutrients", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Tracked automatically from FloorGain 155 meals, cached whole foods, and Open Food Facts barcode scans.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
        }
        items(entries, key = { it.first }) { (key, amount, color) ->
            val target = FitnessCalculations.MICRO_TARGETS[key] ?: return@items
            val pct = (amount / target.target).toFloat()
            val overUpper = target.isUpperLimit && amount > target.target
            FgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(target.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${"%.1f".format(amount)} / ${target.target.toInt()} ${target.unit}",
                        style = MetricStyleSmall,
                        color = if (overUpper) ext.rose else color
                    )
                }
                Spacer(Modifier.height(8.dp))
                FgProgressBar(
                    progress = pct,
                    brush = Brush.horizontalGradient(
                        if (overUpper) listOf(ext.rose, ext.amber) else listOf(color.copy(alpha = 0.7f), color)
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (target.isUpperLimit) "${(pct * 100).toInt()}% of daily upper limit"
                    else "${(pct * 100).toInt()}% of daily target",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
        }
    }
}

@Composable
private fun NutritionGroceriesTab(
    groceries: List<GroceryItemEntity>,
    onToggle: (GroceryItemEntity) -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (GroceryItemEntity) -> Unit,
    onReset: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = FloorGainTokens.colors
    val doneCount = groceries.count { it.isChecked }
    val total = groceries.size
    var newName by remember { mutableStateOf("") }
    var newQty by remember { mutableStateOf("") }
    val grouped = remember(groceries) { groceries.groupBy { it.aisle } }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        FgEyebrow("1-Week Shopping List")
                        Text("$doneCount / $total Items", style = MaterialTheme.typography.titleLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("FloorGain 155 — 7-Day Grocery List")
                                    groceries.forEach {
                                        val mark = if (it.isChecked) "x" else " "
                                        appendLine("[$mark] ${it.name} (${it.quantity})")
                                    }
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Grocery List", text))
                                onShowToast("Grocery list copied!")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy grocery list", tint = ext.sky)
                        }
                        TextButton(onClick = onReset) { Text("Reset") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                FgProgressBar(
                    progress = if (total == 0) 0f else doneCount.toFloat() / total,
                    brush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, ext.sky))
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("Add custom item…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newQty,
                        onValueChange = { newQty = it },
                        placeholder = { Text("Qty") },
                        singleLine = true,
                        modifier = Modifier.widthIn(max = 88.dp)
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onAdd(newName, newQty)
                                newName = ""; newQty = ""
                            }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.height(52.dp)
                    ) { Text("Add") }
                }
            }
        }

        grouped.forEach { (aisle, aisleItems) ->
            item(key = "aisle_$aisle") {
                FgEyebrow(aisle, color = ext.sky, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            }
            items(aisleItems, key = { it.id }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggle(item) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.isChecked) ext.cardSubtle else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (item.isChecked) MaterialTheme.colorScheme.primary else ext.track),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isChecked) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(item.quantity, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        if (item.isCustom) {
                            IconButton(onClick = { onDelete(item) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete item", tint = ext.textDim, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.cardSubtle,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Text(
                    "Quick Prep Tip: Cook a batch of white rice and chicken thighs twice a week (Sunday and Wednesday) so lunches are grab-and-go.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun MacroMeterRow(
    label: String,
    current: Int,
    target: Int,
    unit: String,
    color: androidx.compose.ui.graphics.Color
) {
    val ext = FloorGainTokens.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = ext.textMuted)
            Text("$current/$target$unit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        FgProgressBar(
            progress = current.toFloat() / target.coerceAtLeast(1),
            brush = Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)),
            heightDp = 7
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogFoodServingDialog(
    food: FoodItemEntity,
    onConfirm: (Double, MealSlot) -> Unit,
    onDismiss: () -> Unit
) {
    var servingsText by remember { mutableStateOf("1.0") }
    var slot by remember { mutableStateOf(MealSlot.LUNCH) }
    val servings = servingsText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(food.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${(food.calories * servings).toInt()} kcal · P ${(food.proteinG * servings).toInt()}g · C ${(food.carbsG * servings).toInt()}g · F ${(food.fatG * servings).toInt()}g",
                    style = MaterialTheme.typography.titleSmall,
                    color = FloorGainTokens.colors.emeraldGlow
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Servings (${food.servingLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { s ->
                        val active = s == slot
                        FilledTonalButton(
                            onClick = { slot = s },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(s.label, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(servings, slot) }) { Text("Log Food") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
