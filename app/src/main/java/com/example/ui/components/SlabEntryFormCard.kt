package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DimensionUnit
import com.example.domain.SlabRateMode
import com.example.domain.WageCalculator
import com.example.ui.FormSuggestions
import com.example.ui.SlabFormState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

@Composable
fun SlabEntryFormCard(
    form: SlabFormState,
    suggestions: FormSuggestions,
    onToggleExpanded: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onDriverNameChange: (String) -> Unit,
    onVehicleNumberChange: (String) -> Unit,
    onMaterialNameChange: (String) -> Unit,
    onUnitChange: (DimensionUnit) -> Unit,
    onWidthChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onSlabsChange: (String) -> Unit,
    onIncrementSlabs: () -> Unit,
    onDecrementSlabs: () -> Unit,
    onRateModeChange: (SlabRateMode) -> Unit,
    onManualRateChange: (String) -> Unit,
    onLoadingPlaceChange: (String) -> Unit,
    onShopNameChange: (String) -> Unit,
    onUnloadingPlaceChange: (String) -> Unit,
    onPeopleChange: (String) -> Unit,
    onIncrementPeople: () -> Unit,
    onDecrementPeople: () -> Unit,
    onClear: () -> Unit,
    onCancelEdit: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val vl = vehicleLocationStringsFor(s.language)
    val accent = MaterialTheme.colorScheme.tertiary
    val onAccent = MaterialTheme.colorScheme.onTertiary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (form.isEditing) 2.dp else 1.5.dp,
            color = if (form.isEditing) accent else LedgerTheme.colors.gridLine,
        ),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .clickable(onClick = onToggleExpanded)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("slab_form_header_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = if (form.isEditing) Icons.Default.Edit else Icons.Default.Add,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (form.isEditing) s.editEntryTitle else s.addWorkSlab,
                        style = MaterialTheme.typography.titleMedium,
                        color = onAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (form.isExpanded) s.hideForm else s.showForm,
                        style = MaterialTheme.typography.labelMedium,
                        color = onAccent.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (form.isExpanded) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = onAccent,
                    )
                }
            }

            AnimatedVisibility(
                visible = form.isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (form.isEditing) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = s.editingBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    // Date Picker Field
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            onClick = onOpenDatePicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("slab_form_date_field"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = s.tapToChange,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = form.date,
                                        style = LedgerNumberMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = s.tapToChange,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    AutoCompleteTextField(
                        value = form.driverName,
                        onValueChange = onDriverNameChange,
                        suggestions = suggestions.drivers,
                        label = { Text(s.driverName, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.driverHint) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        modifier = Modifier.testTag("slab_form_driver_input"),
                    )

                    AutoCompleteTextField(
                        value = form.vehicleNumber,
                        onValueChange = onVehicleNumberChange,
                        suggestions = suggestions.vehicleNumbers,
                        label = { Text(vl.vehicleNoLabel, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(vl.vehicleNoPlaceholder) },
                        leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        modifier = Modifier.testTag("slab_form_vehicle_input"),
                    )

                    AutoCompleteTextField(
                        value = form.materialName,
                        onValueChange = onMaterialNameChange,
                        suggestions = suggestions.materials,
                        label = { Text(s.materialLabel, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.materialHint) },
                        leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        modifier = Modifier.testTag("slab_form_material_input"),
                    )

                    // Unit Toggle: Feet / Inches
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.unitLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ToggleSegmentButton(
                                label = s.unitFeet,
                                selected = form.unit == DimensionUnit.FEET,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onUnitChange(DimensionUnit.FEET) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slab_unit_ft"),
                            )
                            ToggleSegmentButton(
                                label = s.unitInches,
                                selected = form.unit == DimensionUnit.INCHES,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onUnitChange(DimensionUnit.INCHES) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slab_unit_in"),
                            )
                        }
                        if (form.unit == DimensionUnit.INCHES) {
                            Text(
                                text = s.inchesHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = form.widthInput,
                            onValueChange = onWidthChange,
                            label = { Text(s.widthLabel, style = MaterialTheme.typography.bodyLarge) },
                            suffix = {
                                Text(
                                    form.unit.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            isError = form.errors.width,
                            supportingText = if (form.errors.width) {
                                { Text(s.errWidth) }
                            } else {
                                null
                            },
                            singleLine = true,
                            textStyle = LedgerNumberMedium,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = slabFieldColors(accent),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("slab_form_width_input"),
                        )

                        OutlinedTextField(
                            value = form.heightInput,
                            onValueChange = onHeightChange,
                            label = { Text(s.heightLabel, style = MaterialTheme.typography.bodyLarge) },
                            suffix = {
                                Text(
                                    form.unit.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            isError = form.errors.height,
                            supportingText = if (form.errors.height) {
                                { Text(s.errHeight) }
                            } else {
                                null
                            },
                            singleLine = true,
                            textStyle = LedgerNumberMedium,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = slabFieldColors(accent),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("slab_form_height_input"),
                        )
                    }

                    StepperInputField(
                        label = s.slabsCount,
                        value = form.slabsInput,
                        onValueChange = onSlabsChange,
                        onDecrement = onDecrementSlabs,
                        onIncrement = onIncrementSlabs,
                        isError = form.errors.slabs,
                        errorText = s.errSlabs,
                        decContentDescription = "Decrease slabs",
                        incContentDescription = "Increase slabs",
                        accent = accent,
                        accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        onAccentContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                        tagPrefix = "slab_count",
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.rateModeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ToggleSegmentButton(
                                label = s.ratePerSqft,
                                selected = form.rateMode == SlabRateMode.PER_SQFT,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onRateModeChange(SlabRateMode.PER_SQFT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slab_rate_mode_sqft"),
                            )
                            ToggleSegmentButton(
                                label = s.ratePerSlab,
                                selected = form.rateMode == SlabRateMode.PER_SLAB,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onRateModeChange(SlabRateMode.PER_SLAB) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slab_rate_mode_slab"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.manualRateInput,
                        onValueChange = onManualRateChange,
                        label = { Text(s.manualRateLabel, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.manualRateHint) },
                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                        suffix = {
                            Text(
                                form.rateMode.suffix,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        isError = form.errors.rate,
                        supportingText = if (form.errors.rate) {
                            { Text(s.errManualRate) }
                        } else {
                            null
                        },
                        singleLine = true,
                        textStyle = LedgerNumberMedium,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = slabFieldColors(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("slab_form_rate_input"),
                    )

                    LocationPlaceField(
                        value = form.loadingPlace,
                        onValueChange = onLoadingPlaceChange,
                        suggestions = suggestions.loadingPlaces,
                        label = { Text(s.loadingOptional, style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        accentColor = accent,
                        inputTestTag = "slab_form_loading_input",
                        fetchButtonTestTag = "slab_form_loading_fetch_location",
                    )

                    AutoCompleteTextField(
                        value = form.shopName,
                        onValueChange = onShopNameChange,
                        suggestions = suggestions.shopNames,
                        label = { Text(s.shopOptional, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.shopHint) },
                        leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        modifier = Modifier.testTag("slab_form_shop_input"),
                    )

                    LocationPlaceField(
                        value = form.unloadingPlace,
                        onValueChange = onUnloadingPlaceChange,
                        suggestions = suggestions.unloadingPlaces,
                        label = { Text(s.unloadingOptional, style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = slabFieldColors(accent),
                        accentColor = accent,
                        inputTestTag = "slab_form_unloading_input",
                        fetchButtonTestTag = "slab_form_unloading_fetch_location",
                    )

                    StepperInputField(
                        label = s.numPeople,
                        value = form.peopleInput,
                        onValueChange = onPeopleChange,
                        onDecrement = onDecrementPeople,
                        onIncrement = onIncrementPeople,
                        isError = form.errors.people,
                        errorText = s.errPeople,
                        decContentDescription = "Decrease people",
                        incContentDescription = "Increase people",
                        accent = accent,
                        accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        onAccentContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                        tagPrefix = "slab_people",
                    )

                    SlabLiveCalculationPreview(form = form)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = if (form.isEditing) onCancelEdit else onClear,
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("slab_clear_form_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = if (form.isEditing) s.cancelEditBtn else s.clearBtn,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Button(
                            onClick = onSave,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("slab_save_entry_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent,
                            ),
                        ) {
                            Icon(
                                imageVector = if (form.isEditing) Icons.Default.Edit else Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (form.isEditing) s.updateEntryBtn else s.saveEntryBtn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSegmentButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = if (selected) 0.dp else 1.5.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) onAccent else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StepperInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    isError: Boolean,
    errorText: String,
    decContentDescription: String,
    incContentDescription: String,
    accent: Color,
    accentContainer: Color,
    onAccentContainer: Color,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onDecrement,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("${tagPrefix}_decrement_button"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = decContentDescription,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                isError = isError,
                textStyle = LedgerNumberLarge.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(10.dp),
                colors = slabFieldColors(accent),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_input"),
            )

            Surface(
                onClick = onIncrement,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("${tagPrefix}_increment_button"),
                shape = RoundedCornerShape(10.dp),
                color = accentContainer,
                border = BorderStroke(1.5.dp, accent),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = incContentDescription,
                        tint = onAccentContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        if (isError) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SlabLiveCalculationPreview(form: SlabFormState) {
    val s = LocalAppStrings.current
    val calc = form.calculation
    val hasArea = calc.areaPerSlabSqft > 0.0
    val ledgerColors = LedgerTheme.colors

    val badgeBg = if (hasArea) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val badgeFg = if (hasArea) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val badgeText = if (hasArea) {
        s.slabAreaBadge(WageCalculator.formatIndianNumber(calc.areaPerSlabSqft))
    } else {
        s.slabAreaEmpty
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("slab_live_calc_panel"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = s.liveAreaWageCalc,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasArea) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ledgerColors.gridLine),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = s.totalSqft,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = "${WageCalculator.formatIndianNumber(calc.totalSqft)} sq.ft",
                        style = LedgerNumberMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("slab_live_total_sqft"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledgerColors.gridLine),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = s.totalAggregateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = WageCalculator.formatInr(calc.totalAmount),
                            style = LedgerNumberLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("slab_live_total_amount"),
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ledgerColors.gridLine),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = s.perPersonWageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = WageCalculator.formatInr(calc.perPersonWage),
                            style = LedgerNumberLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("slab_live_per_person_wage"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun slabFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
)
