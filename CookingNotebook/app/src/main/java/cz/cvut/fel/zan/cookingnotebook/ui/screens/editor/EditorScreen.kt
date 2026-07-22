package cz.cvut.fel.zan.cookingnotebook.ui.screens.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import cz.cvut.fel.zan.cookingnotebook.CookingNotebookApplication
import cz.cvut.fel.zan.cookingnotebook.R
import cz.cvut.fel.zan.cookingnotebook.domain.model.Difficulty
import cz.cvut.fel.zan.cookingnotebook.domain.model.RecipeCategory
import cz.cvut.fel.zan.cookingnotebook.ui.components.SegmentedTabControl
import cz.cvut.fel.zan.cookingnotebook.ui.shared.SharedRecipeViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screen used for creating and editing recipes.
 * Supports image selection, ingredient management,
 * preparation steps, validation, and recipe persistence.
 *
 * If [recipeId] is null, a new recipe is created.
 * Otherwise, the existing recipe is loaded and edited.
 *
 * @param recipeId Optional recipe identifier for edit mode.
 * @param sharedVm Shared ViewModel used for recipe synchronization.
 * @param onNavigateUp Callback triggered when the screen should close.
 * @param modifier Modifier used for layout customization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    recipeId: Long?,
    sharedVm: SharedRecipeViewModel,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as CookingNotebookApplication
    val viewModel: EditorViewModel = viewModel(
        factory = EditorViewModel.factory(
            recipeId = recipeId,
            repository = app.container.recipeRepository,
            imageManager = app.container.recipeImageManager
        )
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.onImageSelected(uri)
    }

    LaunchedEffect(recipeId) {
        if (recipeId != null) {
            sharedVm.getFullRecipeFlow(recipeId)
                .filterNotNull()
                .first()
                .let { viewModel.prefill(it) }
        }
    }

    val suggestions by viewModel.ingredientSuggestions.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = if (recipeId == null) stringResource(R.string.editor_create_title)
            else stringResource(R.string.editor_edit_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        PhotoPickerSection(
            selectedUri = viewModel.selectedImageUri,
            existingImagePath = viewModel.existingImagePath,
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )

        EditorSectionCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField(label = stringResource(R.string.editor_title_label)) {
                    OutlinedTextField(
                        value = viewModel.title,
                        onValueChange = viewModel::onTitleChange,
                        placeholder = { Text(stringResource(R.string.editor_title_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,

                        isError = viewModel.titleError,
                        supportingText = if (viewModel.titleError) {
                            {
                                Text(
                                    text = "Title is required",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else null
                    )
                }
                LabeledField(label = stringResource(R.string.editor_description_label)) {
                    OutlinedTextField(
                        value = viewModel.description,
                        onValueChange = viewModel::onDescriptionChange,
                        placeholder = { Text(stringResource(R.string.editor_description_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        maxLines = 5,
                        isError = viewModel.descriptionError,
                        supportingText = if (viewModel.descriptionError) {
                            {
                                Text(
                                    text = stringResource(R.string.error_description_required),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else null
                    )
                }
            }
        }

        EditorSectionCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DropdownField(
                        label = stringResource(R.string.editor_category_label),
                        selectedOption = viewModel.selectedCategory?.displayName ?: "",
                        options = RecipeCategory.entries.map { it.displayName },
                        onOptionSelected = { name ->
                            viewModel.onCategoryChange(
                                RecipeCategory.entries.find { it.displayName == name }
                            )
                        },
                        isError = viewModel.categoryError,
                        modifier = Modifier.weight(1f)
                    )
                    DropdownField(
                        label = stringResource(R.string.editor_level_label),
                        selectedOption = viewModel.selectedDifficulty?.displayName ?: "",
                        options = Difficulty.entries.map { it.displayName },
                        onOptionSelected = { name ->
                            viewModel.onDifficultyChange(
                                Difficulty.entries.find { it.displayName == name }
                            )
                        },
                        isError = viewModel.difficultyError,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumericField(
                        label = stringResource(R.string.editor_calories_label),
                        value = viewModel.calories,
                        onValueChange = viewModel::onCaloriesChange,
                        isError = viewModel.caloriesError,
                        modifier = Modifier.weight(1f)
                    )
                    NumericField(
                        label = stringResource(R.string.editor_servings_label),
                        value = viewModel.servings,
                        onValueChange = viewModel::onServingsChange,
                        isError = viewModel.servingsError,
                        modifier = Modifier.weight(1f)
                    )
                }

                NumericField(
                    label = stringResource(R.string.editor_time_label),
                    value = viewModel.timeMinutes,
                    onValueChange = viewModel::onTimeChange,
                    isError = viewModel.timeError,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SegmentedTabControl(
            selectedIndex = viewModel.selectedTab,
            onTabSelected = viewModel::onTabChange,
            tabLabels = listOf(
                stringResource(R.string.detail_ingredients),
                stringResource(R.string.detail_instructions)
            )
        )

        when (viewModel.selectedTab) {
            0 -> IngredientsSection(viewModel = viewModel, suggestions = suggestions)
            1 -> StepsSection(viewModel = viewModel)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateUp,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.editor_cancel))
            }
            Button(
                onClick = {
                    coroutineScope.launch {
                      val saved = viewModel.onSaveClicked()
                        if (saved != null) {
                            if (recipeId == null) {
                                sharedVm.addRecipe(saved)
                            } else {
                                sharedVm.updateRecipe(saved)
                            }
                            onNavigateUp()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.editor_save))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Reusable container card used for grouping editor sections.
 * Supports optional error highlighting.
 *
 * @param modifier Modifier used for layout customization.
 * @param isError Whether the section should display an error border.
 * @param content Section UI content.
 */
@Composable
private fun EditorSectionCard(
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    content: @Composable () -> Unit
) {
    val borderColor = if (isError) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isError) 1.5.dp else 0.5.dp,
                color = borderColor,
                shape = MaterialTheme.shapes.medium
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier.padding(16.dp)
        ) { content() }
    }
}

/**
 * Section responsible for displaying and selecting
 * a recipe image using the system photo picker.
 *
 * Displays either the selected image,
 * an existing stored image, or a placeholder state.
 *
 * @param selectedUri Currently selected image URI.
 * @param existingImagePath Existing stored image path.
 * @param onPickPhoto Callback triggered when image selection starts.
 * @param modifier Modifier used for layout customization.
 */
@Composable
private fun PhotoPickerSection(
    selectedUri: Uri?,
    existingImagePath: String?,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorSectionCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.editor_photo_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onPickPhoto() },
                contentAlignment = Alignment.Center
            ) {
                val imageModel: Any? = when {
                    selectedUri != null -> selectedUri
                    existingImagePath != null -> existingImagePath
                    else -> null
                }

                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = stringResource(R.string.editor_photo_label),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = painterResource(R.drawable.image_24dp_e3e3e3_fill0_wght400_grad0_opsz24)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = stringResource(R.string.editor_change_photo),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.image_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.editor_add_photo),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Small reusable wrapper displaying a field label
 * above arbitrary form content.
 *
 * @param label Label text displayed above the field.
 * @param modifier Modifier used for layout customization.
 * @param content Field composable content.
 */
@Composable
private fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

/**
 * Dropdown selection field based on Material3 exposed dropdown menu.
 *
 * Used for selecting predefined values such as
 * recipe category or difficulty level.
 *
 * @param label Field label text.
 * @param selectedOption Currently selected option text.
 * @param options List of available options.
 * @param onOptionSelected Callback triggered when an option is selected.
 * @param modifier Modifier used for layout customization.
 * @param isError Whether the field is currently in an error state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = if (isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = selectedOption.ifEmpty { stringResource(R.string.editor_select) },
                onValueChange = {},
                readOnly = true,
                isError = isError,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                supportingText = if (isError) {
                    {
                        Text(
                            text = stringResource(R.string.error_field_required),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else null
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Numeric input field with validation support.
 *
 * Used for entering numeric recipe data such as
 * calories, servings, or cooking time.
 *
 * @param label Field label text.
 * @param value Current field value.
 * @param onValueChange Callback triggered when the value changes.
 * @param modifier Modifier used for layout customization.
 * @param isError Whether the field is currently in an error state.
 */
@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = if (isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            supportingText = if (isError) {
                {
                    Text(
                        text = stringResource(R.string.error_field_required),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else null
        )
    }
}

/**
 * Section responsible for displaying and editing recipe ingredients.
 * Supports ingredient creation, deletion,
 * validation, and autocomplete suggestions.
 *
 * @param viewModel Editor ViewModel containing ingredient state.
 * @param suggestions Suggested ingredient names.
 * @param modifier Modifier used for layout customization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientsSection(
    viewModel: EditorViewModel,
    suggestions: List<String>,
    modifier: Modifier = Modifier
) {
    val sectionHasError = viewModel.ingredientsListError ||
            viewModel.ingredients.any { it.nameError || it.amountError }


    EditorSectionCard(
        modifier = modifier,
        isError = sectionHasError
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.detail_ingredients),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (sectionHasError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = viewModel::addIngredient) {
                    Text(stringResource(R.string.editor_add_ingredient))
                }
            }

            if (viewModel.ingredients.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (viewModel.ingredientsListError) {
                        Text(
                            text = stringResource(R.string.error_ingredients_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.editor_no_ingredients),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                viewModel.ingredients.forEachIndexed { index, entry ->
                    IngredientRow(
                        index = index + 1,
                        entry = entry,
                        suggestions = suggestions,
                        onNameChange = { viewModel.updateIngredientName(entry.id, it) },
                        onAmountChange = { viewModel.updateIngredientAmount(entry.id, it) },
                        onDelete = { viewModel.removeIngredient(entry.id) }
                    )
                }
            }
        }
    }
}

/**
 * Single editable ingredient row.
 *
 * Allows editing ingredient name and amount, displaying validation errors,
 * and selecting autocomplete suggestions.
 *
 * @param index Display index of the ingredient.
 * @param entry Ingredient form state entry.
 * @param suggestions Suggested ingredient names.
 * @param onNameChange Callback triggered when ingredient name changes.
 * @param onAmountChange Callback triggered when ingredient amount changes.
 * @param onDelete Callback triggered when ingredient is removed.
 * @param modifier Modifier used for layout customization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientRow(
    index: Int,
    entry: IngredientEntry,
    suggestions: List<String>,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDropdown by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$index.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 14.dp)
        )

        ExposedDropdownMenuBox(
            expanded = showDropdown,
            onExpandedChange = { showDropdown = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = entry.name,
                onValueChange = {
                    onNameChange(it)
                    showDropdown = it.isNotBlank()
                },
                placeholder = { Text(stringResource(R.string.editor_ingredient_name_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryEditable),
                singleLine = true,
                isError = entry.nameError,
                supportingText = if (entry.nameError) {
                    {
                        Text(
                            text = stringResource(R.string.error_ingredient_name),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else null
            )

            if (showDropdown && (suggestions.isNotEmpty() || entry.name.isNotBlank())) {
                ExposedDropdownMenu(
                    expanded = showDropdown,
                    onDismissRequest = { showDropdown = false }
                ) {
                    suggestions.forEach { suggestion ->
                        DropdownMenuItem(
                            text = { Text(suggestion) },
                            onClick = {
                                onNameChange(suggestion)
                                showDropdown = false
                            }
                        )
                    }
                    if (entry.name.isNotBlank() &&
                        suggestions.none { it.equals(entry.name, ignoreCase = true) }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.editor_add_new_ingredient, entry.name),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showDropdown = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = entry.amount,
            onValueChange = onAmountChange,
            placeholder = { Text(stringResource(R.string.editor_ingredient_amount_hint)) },
            modifier = Modifier.width(110.dp),
            singleLine = true,
            isError = entry.amountError,
            supportingText = if (entry.amountError) {
                {
                    Text(
                        text = stringResource(R.string.error_ingredient_amount),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else null
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .padding(top = if (entry.nameError || entry.amountError) 0.dp else 4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.close_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                contentDescription = stringResource(R.string.editor_delete_item),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Section responsible for displaying and editing recipe preparation steps.
 * Supports step creation, deletion, and validation.
 *
 * @param viewModel Editor ViewModel containing step state.
 * @param modifier Modifier used for layout customization.
 */
@Composable
private fun StepsSection(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier
) {
    val sectionHasError = viewModel.stepsListError ||
            viewModel.steps.any { it.textError }

    EditorSectionCard(
        modifier = modifier,
        isError = sectionHasError
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.editor_preparation_steps),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (sectionHasError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = viewModel::addStep) {
                    Text(stringResource(R.string.editor_add_step))
                }
            }

            if (viewModel.steps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (viewModel.stepsListError) {
                        Text(
                            text = stringResource(R.string.error_steps_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.editor_no_steps),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                viewModel.steps.forEachIndexed { index, entry ->
                    StepRow(
                        index = index + 1,
                        entry = entry,
                        onTextChange = { viewModel.updateStep(entry.id, it) },
                        onDelete = { viewModel.removeStep(entry.id) }
                    )
                }
            }
        }
    }
}

/**
 * Single editable recipe preparation step row.
 * Displays step numbering, editable text content, validation state, and delete action.
 *
 * @param index Display index of the step.
 * @param entry Step form state entry.
 * @param onTextChange Callback triggered when step text changes.
 * @param onDelete Callback triggered when the step is removed.
 * @param modifier Modifier used for layout customization.
 */
@Composable
private fun StepRow(
    index: Int,
    entry: StepEntry,
    onTextChange: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$index.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 14.dp)
        )
        OutlinedTextField(
            value = entry.text,
            onValueChange = onTextChange,
            placeholder = { Text(stringResource(R.string.editor_step_hint, index)) },
            minLines = 2,
            modifier = Modifier.weight(1f),
            isError = entry.textError,
            supportingText = if (entry.textError) {
                {
                    Text(
                        text = stringResource(R.string.error_step_text),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else null
        )
        IconButton(onClick = onDelete) {
            Icon(
                painter = painterResource(R.drawable.close_24dp_e3e3e3_fill0_wght400_grad0_opsz24),
                contentDescription = stringResource(R.string.editor_delete_item),
                tint  = MaterialTheme.colorScheme.error
            )
        }
    }
}