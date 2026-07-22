package cz.cvut.fel.zan.cookingnotebook.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory
import cz.cvut.fel.zan.cookingnotebook.ui.components.RecipeCard
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel

/**
 * Screen used for searching and filtering recipes.
 *
 * Supports:
 * - text-based recipe search,
 * - category filtering,
 * - difficulty filtering,
 * - cooking time filtering,
 * - calorie filtering.
 *
 * Displays filtered recipe results and opens
 * a bottom sheet for advanced filters.
 *
 * @param sharedVm Shared ViewModel containing recipe state and actions.
 * @param onNavigateToDetail Callback triggered when recipe details should be opened.
 * @param modifier Modifier used for customizing the screen layout.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    sharedVm: SharedRecipeViewModel,
    onNavigateToDetail: (recipeId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(sharedVm))

   val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val activeFilterCount by viewModel.activeFilterCount.collectAsStateWithLifecycle()
    val hasActiveFilters by viewModel.hasActiveFilters.collectAsStateWithLifecycle()

    val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val maxTimeMinutes by viewModel.maxTimeMinutes.collectAsStateWithLifecycle()
    val maxCalories by viewModel.maxCalories.collectAsStateWithLifecycle()


    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            BadgedBox(
                badge = {
                    if (activeFilterCount > 0) {
                        Badge { Text("$activeFilterCount") }
                    }
                }
            ) {
                OutlinedButton(onClick = { showBottomSheet = true }) {
                    Icon(
                        painter = painterResource(R.drawable.tune_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                        contentDescription = stringResource(R.string.search_filter),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.search_filter))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.search_results, recipes.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasActiveFilters) {
                TextButton(onClick = viewModel::clearAllFilters) {
                    Text(
                        text = stringResource(R.string.search_clear_filters),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            items(
                items = recipes,
                key = { it.id }
            ) { recipe ->
                RecipeCard(
                    recipe = recipe,
                    onClick = {
                        if (sharedVm.isSelectionMode) sharedVm.toggleSelection(recipe.id)
                        else onNavigateToDetail(recipe.id)
                    },
                    onFavoriteClick = { sharedVm.onFavoriteToggle(recipe.id) },
                    onLongClick = { sharedVm.toggleSelection(recipe.id) },
                    isSelected = recipe.id in sharedVm.selectedIds,
                    isSelectionMode = sharedVm.isSelectionMode
                )
            }
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState  = sheetState
        ) {
            FilterBottomSheetContent(
                selectedCategories = selectedCategories,
                selectedDifficulty = selectedDifficulty,
                maxTimeMinutes = maxTimeMinutes,
                maxCalories = maxCalories,
                onApply = { categories, difficulty, time, cal ->
                    viewModel.applyFilters(
                        categories,
                        difficulty,
                        time,
                        cal)
                },
                onReset = viewModel::clearAllFilters,
                onDismiss = { showBottomSheet = false }
            )
        }
    }
}

/**
 * Bottom sheet content used for configuring recipe filters.
 *
 * Allows selecting:
 * - recipe categories,
 * - difficulty level,
 * - maximum cooking time,
 * - maximum calories.
 *
 * Filter values are edited locally inside the sheet
 * and applied only after confirmation.
 *
 * @param selectedCategories Currently selected recipe categories.
 * @param selectedDifficulty Currently selected difficulty level.
 * @param maxTimeMinutes Maximum cooking time filter value.
 * @param maxCalories Maximum calories filter value.
// * @param onCategoryToggle Callback triggered when category selection changes.
// * @param onDifficultyChange Callback triggered when difficulty changes.
// * @param onMaxTimeChange Callback triggered when cooking time changes.
// * @param onMaxCaloriesChange Callback triggered when calories change.
 * @param onApply Callback triggered when filters are applied.
 * @param onReset Callback triggered when all filters are reset.
 * @param onDismiss Callback triggered when the sheet is dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterBottomSheetContent(
    selectedCategories: Set<RecipeCategory>,
    selectedDifficulty: Difficulty?,
    maxTimeMinutes: Float,
    maxCalories: Float,
    onApply: (Set<RecipeCategory>, Difficulty?, Float, Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var localCategories by remember(selectedCategories) { mutableStateOf(selectedCategories) }
    var localDifficulty by remember(selectedDifficulty) { mutableStateOf(selectedDifficulty) }
    var localMaxTime by remember(maxTimeMinutes) { mutableStateOf(maxTimeMinutes) }
    var localMaxCal by remember(maxCalories) { mutableStateOf(maxCalories) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column {
                Text(
                    stringResource(R.string.filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.filter_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.close_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                    contentDescription = "Close", modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.menu_book_2_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                    contentDescription = null, modifier = Modifier.size(20.dp)
                )
                Text(
                    stringResource(R.string.filter_categories),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RecipeCategory.entries.forEach { category ->
                    val isSelected = category in localCategories
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            localCategories = if (isSelected) localCategories - category
                            else localCategories + category
                        },
                        label = { Text(category.displayName) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp))
                            }
                        } else null
                    )
                }
                val allSelected = localCategories.isEmpty()
                FilterChip(
                    selected = allSelected,
                    onClick = { localCategories = emptySet() },
                    label = {
                        Text(stringResource(R.string.filter_all_categories))
                            },
                    leadingIcon = if (allSelected) {
                        {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp))
                        }
                    } else null
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.chef_hat_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.filter_difficulty),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            var diffExpanded by remember { mutableStateOf(false) }
            val diffOptions = listOf(null) + Difficulty.entries

            ExposedDropdownMenuBox(
                expanded = diffExpanded,
                onExpandedChange = { diffExpanded = it }
            ) {
                OutlinedTextField(
                    value = localDifficulty?.displayName ?: stringResource(R.string.filter_all_levels),
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(diffExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = diffExpanded,
                    onDismissRequest = { diffExpanded = false }
                ) {
                    diffOptions.forEach { diff ->
                        DropdownMenuItem(
                            text = { Text(diff?.displayName ?: stringResource(R.string.filter_all_levels)) },
                            onClick = { localDifficulty = diff; diffExpanded = false }
                        )
                    }
                }
            }
        }

        SliderSection(
            titleRes = R.string.filter_cooking_time,
            iconRes = R.drawable.schedule_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
            value = localMaxTime,
            valueRange = 5f..240f,
            onValueChange = { localMaxTime = it },
            labelText = stringResource(R.string.filter_time_range, 5, localMaxTime.toInt())
        )

        SliderSection(
            titleRes = R.string.filter_calories,
            iconRes = R.drawable.local_fire_department_24dp_e3e3e3_fill0_wght400_grad0_opsz24,
            value = localMaxCal,
            valueRange = 0f..5000f,
            onValueChange = { localMaxCal = it },
            labelText = stringResource(R.string.filter_cal_range, 0, localMaxCal.toInt())
        )

        Row(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    localCategories = emptySet()
                    localDifficulty = null
                    localMaxTime = 240f
                    localMaxCal = 5000f
                    onReset()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_reset))
            }

            Button(
                onClick = {
                    onApply(
                        localCategories,
                        localDifficulty,
                        localMaxTime,
                        localMaxCal
                    )
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text(
                    stringResource(R.string.filter_apply),
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

/**
 * Reusable slider section used for numeric filter configuration.
 * Used for cooking time and calorie filters.
 *
 * @param titleRes String resource ID for the section title.
 * @param iconRes Drawable resource ID for the section icon.
 * @param value Current slider value.
 * @param valueRange Allowed slider value range.
 * @param onValueChange Callback triggered when slider value changes.
 * @param labelText Formatted text displaying the selected range.
 * @param modifier Modifier used for customizing the layout.
 */
@Composable
private fun SliderSection(
    titleRes: Int,
    iconRes: Int,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    labelText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = labelText.substringBefore("—").trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = labelText.substringAfter("—").trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}