package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SlabEntryEntity
import com.example.domain.SlabWageCalculator
import com.example.domain.WageCalculator
import com.example.ui.FilterMode
import com.example.ui.FilterState
import com.example.ui.SlabLedgerSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import com.example.ui.theme.LedgerCellMono
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

private object SlabTableColumns {
    val DATE = 122.dp
    val DRIVER = 144.dp
    val VEHICLE = 140.dp
    val MATERIAL = 152.dp
    val DIMENSIONS = 128.dp
    val SLABS = 74.dp
    val TOTAL_SQFT = 108.dp
    val RATE_MODE = 132.dp
    val LOADING = 148.dp
    val SHOP = 148.dp
    val UNLOADING = 148.dp
    val TOTAL = 124.dp
    val PEOPLE = 82.dp
    val PER_PERSON = 132.dp
    val ACTIONS = 152.dp
}

@Composable
fun SlabSummaryBanner(
    summary: SlabLedgerSummary,
    filter: FilterState,
    onExportClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onTertiary = MaterialTheme.colorScheme.onTertiary
    val headerBrush = Brush.linearGradient(colors = listOf(tertiary, tertiary.copy(alpha = 0.88f)))

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(headerBrush).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(onTertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = Icons.Default.Layers, contentDescription = null, tint = onTertiary, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.tabSlab,
                        style = MaterialTheme.typography.titleLarge,
                        color = onTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = s.subtitleSlab, style = MaterialTheme.typography.labelMedium, color = onTertiary.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportClick,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("slab_export_csv_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = onTertiary, contentColor = tertiary),
                ) {
                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = s.exportSlabCsv, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onWhatsAppClick,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("slab_whatsapp_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = s.shareWhatsApp, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlabSummaryStatCard(s.entries, summary.totalEntries.toString(), modifier = Modifier.weight(1f).testTag("slab_summary_entries_value"))
                    SlabSummaryStatCard(s.totalSlabs, summary.totalSlabs.toString(), modifier = Modifier.weight(1f).testTag("slab_summary_slabs_value"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlabSummaryStatCard(s.totalSqft, WageCalculator.formatIndianNumber(summary.totalSqft), modifier = Modifier.weight(1f).testTag("slab_summary_sqft_value"))
                    SlabSummaryStatCard(s.aggregateTotal, WageCalculator.formatInr(summary.totalAmount), highlight = true, modifier = Modifier.weight(1f).testTag("slab_summary_amount_value"))
                }
            }

            if (filter.mode != FilterMode.ALL) {
                Text(text = s.showingFilter(filter.label), style = MaterialTheme.typography.labelMedium, color = onTertiary.copy(alpha = 0.92f))
            }
        }
    }
}

@Composable
private fun SlabSummaryStatCard(label: String, value: String, highlight: Boolean = false, modifier: Modifier = Modifier) {
    val onTertiary = MaterialTheme.colorScheme.onTertiary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) LedgerTheme.colors.sheetBackground else onTertiary.copy(alpha = 0.14f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = if (highlight) MaterialTheme.colorScheme.onSurfaceVariant else onTertiary.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = if (highlight) LedgerNumberLarge else LedgerNumberMedium, color = if (highlight) MaterialTheme.colorScheme.primary else onTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SlabLedgerTableSection(
    entries: List<SlabEntryEntity>,
    summary: SlabLedgerSummary,
    hasAnyEntriesAtAll: Boolean,
    onShareRow: (SlabEntryEntity) -> Unit,
    onEditRow: (SlabEntryEntity) -> Unit,
    onDeleteRequest: (SlabEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entries.isEmpty()) {
            SlabEmptyState(hasAnyEntriesAtAll = hasAnyEntriesAtAll)
            return@Column
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(text = s.scrollHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }

        val hScrollState = rememberScrollState()
        val colors = LedgerTheme.colors

        Surface(
            modifier = Modifier.fillMaxWidth().testTag("slab_excel_ledger_table"),
            shape = RoundedCornerShape(12.dp),
            color = colors.sheetBackground,
            border = BorderStroke(1.5.dp, colors.gridLine),
            shadowElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().horizontalScroll(hScrollState)) {
                SlabHeaderRow()
                entries.forEachIndexed { index, entry ->
                    val rowBg = if (index % 2 == 0) colors.sheetBackground else colors.zebraRow
                    SlabDataRow(
                        entry = entry,
                        backgroundColor = rowBg,
                        onShareClick = { onShareRow(entry) },
                        onEditClick = { onEditRow(entry) },
                        onDeleteClick = { onDeleteRequest(entry) },
                    )
                    HorizontalDivider(thickness = 1.dp, color = colors.gridLine)
                }
                SlabTotalsRow(summary = summary)
            }
        }
    }
}

@Composable
private fun SlabHeaderRow() {
    val s = LocalAppStrings.current
    val vl = vehicleLocationStringsFor(s.language)
    val onHeader = MaterialTheme.colorScheme.onTertiary
    val headerBg = MaterialTheme.colorScheme.tertiary
    val headerStyle = MaterialTheme.typography.labelMedium.copy(color = onHeader, fontWeight = FontWeight.Bold)

    Row(modifier = Modifier.height(IntrinsicSize.Min).background(headerBg), verticalAlignment = Alignment.CenterVertically) {
        SlabHeaderCell(s.colDate, SlabTableColumns.DATE, headerStyle, TextAlign.Center)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colDriver, SlabTableColumns.DRIVER, headerStyle, TextAlign.Start)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(vl.vehicleNoColumn, SlabTableColumns.VEHICLE, headerStyle, TextAlign.Center)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colMaterial, SlabTableColumns.MATERIAL, headerStyle, TextAlign.Start)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colDimensions, SlabTableColumns.DIMENSIONS, headerStyle, TextAlign.Center)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colSlabs, SlabTableColumns.SLABS, headerStyle, TextAlign.Center)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.totalSqft, SlabTableColumns.TOTAL_SQFT, headerStyle, TextAlign.End)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colRateMode, SlabTableColumns.RATE_MODE, headerStyle, TextAlign.End)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colLoading, SlabTableColumns.LOADING, headerStyle, TextAlign.Start)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colShop, SlabTableColumns.SHOP, headerStyle, TextAlign.Start)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colUnloading, SlabTableColumns.UNLOADING, headerStyle, TextAlign.Start)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colTotal, SlabTableColumns.TOTAL, headerStyle, TextAlign.End)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colPeople, SlabTableColumns.PEOPLE, headerStyle, TextAlign.Center)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colPerPerson, SlabTableColumns.PER_PERSON, headerStyle, TextAlign.End)
        SlabCellDivider(onHeader.copy(alpha = 0.28f))
        SlabHeaderCell(s.colActions, SlabTableColumns.ACTIONS, headerStyle, TextAlign.Center)
    }
}

@Composable
private fun SlabDataRow(
    entry: SlabEntryEntity,
    backgroundColor: Color,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    val monoStyle = LedgerCellMono.copy(color = MaterialTheme.colorScheme.onSurface)

    Row(modifier = Modifier.height(IntrinsicSize.Min).background(backgroundColor).testTag("slab_ledger_row_${entry.id}"), verticalAlignment = Alignment.CenterVertically) {
        SlabDataCell(entry.date, SlabTableColumns.DATE, monoStyle, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.driverName.ifEmpty { "—" }, SlabTableColumns.DRIVER, textStyle, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.vehicleNumber.ifEmpty { "—" }, SlabTableColumns.VEHICLE, monoStyle, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.materialName.ifEmpty { "—" }, SlabTableColumns.MATERIAL, textStyle, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(SlabWageCalculator.formatDimensionLabel(entry.width, entry.height, entry.dimensionUnit), SlabTableColumns.DIMENSIONS, monoStyle, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.slabCount.toString(), SlabTableColumns.SLABS, monoStyle.copy(fontWeight = FontWeight.Bold), TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(WageCalculator.formatIndianNumber(entry.totalSqft), SlabTableColumns.TOTAL_SQFT, monoStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary), TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(SlabWageCalculator.formatRateModeLabel(entry.manualRate, entry.rateMode), SlabTableColumns.RATE_MODE, monoStyle, TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.loadingPlace.ifEmpty { "—" }, SlabTableColumns.LOADING, textStyle, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.shopName.ifEmpty { "—" }, SlabTableColumns.SHOP, textStyle, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.unloadingPlace.ifEmpty { "—" }, SlabTableColumns.UNLOADING, textStyle, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(WageCalculator.formatInr(entry.totalAmount), SlabTableColumns.TOTAL, LedgerCellMono.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold), TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(entry.numberOfPeople.toString(), SlabTableColumns.PEOPLE, monoStyle, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(WageCalculator.formatInr(entry.perPersonWage), SlabTableColumns.PER_PERSON, LedgerCellMono.copy(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold), TextAlign.End)
        SlabCellDivider(colors.gridLine)
        Row(
            modifier = Modifier.width(SlabTableColumns.ACTIONS).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onShareClick, modifier = Modifier.testTag("slab_share_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.Share, contentDescription = s.actionShare, tint = WhatsAppGreen, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onEditClick, modifier = Modifier.testTag("slab_edit_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = s.actionEdit, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.testTag("slab_delete_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = s.actionDelete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun SlabTotalsRow(summary: SlabLedgerSummary) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val boldLabel = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    val boldMono = LedgerCellMono.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

    Row(
        modifier = Modifier.height(IntrinsicSize.Min).background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)).testTag("slab_ledger_totals_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlabDataCell(s.totalRowLabel, SlabTableColumns.DATE, boldLabel, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(s.rowsBadge(summary.totalEntries), SlabTableColumns.DRIVER, boldLabel, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.VEHICLE, boldLabel, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.MATERIAL, boldLabel, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.DIMENSIONS, boldLabel, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(summary.totalSlabs.toString(), SlabTableColumns.SLABS, boldMono.copy(color = MaterialTheme.colorScheme.onSurface), TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(WageCalculator.formatIndianNumber(summary.totalSqft), SlabTableColumns.TOTAL_SQFT, boldMono.copy(color = MaterialTheme.colorScheme.tertiary), TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.RATE_MODE, boldLabel, TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.LOADING, boldLabel, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.SHOP, boldLabel, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.UNLOADING, boldLabel, TextAlign.Start)
        SlabCellDivider(colors.gridLine)
        SlabDataCell(WageCalculator.formatInr(summary.totalAmount), SlabTableColumns.TOTAL, boldMono, TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.PEOPLE, boldLabel, TextAlign.Center)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.PER_PERSON, boldLabel, TextAlign.End)
        SlabCellDivider(colors.gridLine)
        SlabDataCell("", SlabTableColumns.ACTIONS, boldLabel, TextAlign.Center)
    }
}

@Composable
private fun SlabHeaderCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(text = text, style = style, textAlign = textAlign, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(width).padding(horizontal = 10.dp, vertical = 14.dp))
}

@Composable
private fun SlabDataCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(text = text, style = style, textAlign = textAlign, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(width).padding(horizontal = 10.dp, vertical = 12.dp))
}

@Composable
private fun SlabCellDivider(color: Color) {
    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(color))
}

@Composable
private fun SlabEmptyState(hasAnyEntriesAtAll: Boolean) {
    val s = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("slab_ledger_empty_state"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasAnyEntriesAtAll) Icons.Default.FilterAltOff else Icons.Default.TableChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = if (hasAnyEntriesAtAll) s.emptyFilterTitle else s.emptySlabTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(text = if (hasAnyEntriesAtAll) s.emptyFilterSub else s.emptySlabSub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SlabDeleteConfirmDialog(
    entry: SlabEntryEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp)) },
        title = { Text(text = s.deleteTitle, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = s.deleteConfirmSlab(entry.date, SlabWageCalculator.formatDimensionLabel(entry.width, entry.height, entry.dimensionUnit), WageCalculator.formatInr(entry.totalAmount)), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                modifier = Modifier.heightIn(min = 48.dp).testTag("slab_confirm_delete_button"),
            ) {
                Text(text = s.actionDelete, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp).testTag("slab_cancel_delete_button")) {
                Text(s.cancel)
            }
        },
    )
}
