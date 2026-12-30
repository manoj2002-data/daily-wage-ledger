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
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Scale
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
import com.example.domain.TonWageCalculator
import com.example.domain.WageCalculator
import com.example.ui.FormSuggestions
import com.example.ui.TonFormState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

@Composable
fun TonEntryFormCard(
    form: TonFormState,
    suggestions: FormSuggestions,
    onToggleExpanded: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onDriverNameChange: (String) -> Unit,
    onVehicleNumberChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onRateChange: (String) -> Unit,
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
    val accentColor = if (form.isEditing) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val onAccentColor = if (form.isEditing) {
        MaterialTheme.colorScheme.onTertiary
    } else {
        MaterialTheme.colorScheme.onSecondary
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (form.isEditing) 2.dp else 1.5.dp,
            color = if (form.isEditing) MaterialTheme.colorScheme.tertiary else LedgerTheme.colors.gridLine,
        ),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor)
                    .clickable(onClick = onToggleExpanded)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("ton_form_header_toggle"),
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
                        tint = onAccentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (form.isEditing) s.editEntryTitle else s.addWorkTon,
                        style = MaterialTheme.typography.titleMedium,
                        color = onAccentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (form.isExpanded) s.hideForm else s.showForm,
                        style = MaterialTheme.typography.labelMedium,
                        color = onAccentColor.copy(alpha = 0.9f),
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
                        tint = onAccentColor,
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
                                .testTag("ton_form_date_field"),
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
                                        tint = accentColor,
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
                                    color = accentColor,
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
                        colors = tonFieldColors(accentColor),
                        modifier = Modifier.testTag("ton_form_driver_input"),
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
                        colors = tonFieldColors(accentColor),
                        modifier = Modifier.testTag("ton_form_vehicle_input"),
                    )

                    OutlinedTextField(
                        value = form.weightInput,
                        onValueChange = onWeightChange,
                        label = { Text(s.weightTons, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.weightHint) },
                        leadingIcon = { Icon(Icons.Default.Scale, contentDescription = null) },
                        suffix = {
                            Text(
                                "tons",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        isError = form.errors.weight,
                        supportingText = if (form.errors.weight) {
                            { Text(s.errWeight) }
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
                        colors = tonFieldColors(accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ton_form_weight_input"),
                    )

                    OutlinedTextField(
                        value = form.rateInput,
                        onValueChange = onRateChange,
                        label = { Text(s.ratePerTon, style = MaterialTheme.typography.bodyLarge) },
                        placeholder = { Text(s.ratePerTonHint) },
                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                        suffix = {
                            Text(
                                "/ton",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        isError = form.errors.rate,
                        supportingText = if (form.errors.rate) {
                            { Text(s.errRate) }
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
                        colors = tonFieldColors(accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ton_form_rate_input"),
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
                        colors = tonFieldColors(accentColor),
                        accentColor = accentColor,
                        inputTestTag = "ton_form_loading_input",
                        fetchButtonTestTag = "ton_form_loading_fetch_location",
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
                        colors = tonFieldColors(accentColor),
                        modifier = Modifier.testTag("ton_form_shop_input"),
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
                        colors = tonFieldColors(accentColor),
                        accentColor = accentColor,
                        inputTestTag = "ton_form_unloading_input",
                        fetchButtonTestTag = "ton_form_unloading_fetch_location",
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.numPeople,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = onDecrementPeople,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("ton_people_decrement_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Decrease people",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = form.peopleInput,
                                onValueChange = onPeopleChange,
                                singleLine = true,
                                isError = form.errors.people,
                                textStyle = LedgerNumberLarge.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                colors = tonFieldColors(accentColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ton_form_people_input"),
                            )

                            Surface(
                                onClick = onIncrementPeople,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("ton_people_increment_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Increase people",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                        if (form.errors.people) {
                            Text(
                                text = s.errPeople,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    TonLiveCalculationPreview(form = form)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = if (form.isEditing) onCancelEdit else onClear,
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("ton_clear_form_button"),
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
                                .testTag("ton_save_entry_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = onAccentColor,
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
private fun TonLiveCalculationPreview(form: TonFormState) {
    val s = LocalAppStrings.current
    val calc = form.calculation
    val hasValues = calc.weightTons > 0.0 && calc.ratePerTon > 0.0
    val ledgerColors = LedgerTheme.colors

    val badgeBg = if (hasValues) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val badgeFg = if (hasValues) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val badgeText = if (hasValues) {
        s.tonFormula(TonWageCalculator.formatTons(calc.weightTons), WageCalculator.formatInr(calc.ratePerTon))
    } else {
        s.tonFormulaEmpty
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ton_live_calc_panel"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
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
                    text = s.liveAggCalc,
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
                        if (hasValues) {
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
                            modifier = Modifier.testTag("ton_live_total_amount"),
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
                            modifier = Modifier.testTag("ton_live_per_person_wage"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun tonFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
)
