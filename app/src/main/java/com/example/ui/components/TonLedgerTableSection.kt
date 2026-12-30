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
import androidx.compose.material.icons.filled.Scale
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
import com.example.data.TonEntryEntity
import com.example.domain.TonWageCalculator
import com.example.domain.WageCalculator
import com.example.ui.FilterMode
import com.example.ui.FilterState
import com.example.ui.TonLedgerSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import com.example.ui.theme.LedgerCellMono
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

private object TonTableColumns {
    val DATE = 122.dp
    val DRIVER = 148.dp
    val VEHICLE = 140.dp
    val TONS = 92.dp
    val RATE_PER_TON = 116.dp
    val LOADING = 152.dp
    val SHOP = 152.dp
    val UNLOADING = 152.dp
    val TOTAL = 124.dp
    val PEOPLE = 82.dp
    val PER_PERSON = 132.dp
    val ACTIONS = 152.dp
}

@Composable
fun TonSummaryBanner(
    summary: TonLedgerSummary,
    filter: FilterState,
    onExportClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val secondary = MaterialTheme.colorScheme.secondary
    val onSecondary = MaterialTheme.colorScheme.onSecondary
    val headerBrush = Brush.linearGradient(colors = listOf(secondary, secondary.copy(alpha = 0.88f)))

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(onSecondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Scale,
                        contentDescription = null,
                        tint = onSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.tabTon,
                        style = MaterialTheme.typography.titleLarge,
                        color = onSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = s.subtitleTon,
                        style = MaterialTheme.typography.labelMedium,
                        color = onSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ton_export_csv_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = onSecondary, contentColor = secondary),
                ) {
                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = s.exportTonCsv, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onWhatsAppClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ton_whatsapp_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = s.shareWhatsApp, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TonSummaryStatCard(s.entries, summary.totalEntries.toString(), modifier = Modifier.weight(0.75f).testTag("ton_summary_entries_value"))
                TonSummaryStatCard(s.totalTons, TonWageCalculator.formatTons(summary.totalTons), modifier = Modifier.weight(1.05f).testTag("ton_summary_tons_value"))
                TonSummaryStatCard(s.aggregateTotal, WageCalculator.formatInr(summary.totalAmount), highlight = true, modifier = Modifier.weight(1.3f).testTag("ton_summary_amount_value"))
            }

            if (filter.mode != FilterMode.ALL) {
                Text(text = s.showingFilter(filter.label), style = MaterialTheme.typography.labelMedium, color = onSecondary.copy(alpha = 0.9f))
            }
        }
    }
}

@Composable
private fun TonSummaryStatCard(label: String, value: String, highlight: Boolean = false, modifier: Modifier = Modifier) {
    val onSecondary = MaterialTheme.colorScheme.onSecondary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) LedgerTheme.colors.sheetBackground else onSecondary.copy(alpha = 0.14f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) MaterialTheme.colorScheme.onSurfaceVariant else onSecondary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = if (highlight) LedgerNumberLarge else LedgerNumberMedium,
                color = if (highlight) MaterialTheme.colorScheme.primary else onSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TonLedgerTableSection(
    entries: List<TonEntryEntity>,
    summary: TonLedgerSummary,
    hasAnyEntriesAtAll: Boolean,
    onShareRow: (TonEntryEntity) -> Unit,
    onEditRow: (TonEntryEntity) -> Unit,
    onDeleteRequest: (TonEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entries.isEmpty()) {
            TonEmptyState(hasAnyEntriesAtAll = hasAnyEntriesAtAll)
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = s.scrollHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }

        val hScrollState = rememberScrollState()
        val colors = LedgerTheme.colors

        Surface(
            modifier = Modifier.fillMaxWidth().testTag("ton_excel_ledger_table"),
            shape = RoundedCornerShape(12.dp),
            color = colors.sheetBackground,
            border = BorderStroke(1.5.dp, colors.gridLine),
            shadowElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().horizontalScroll(hScrollState)) {
                TonHeaderRow()
                entries.forEachIndexed { index, entry ->
                    val rowBg = if (index % 2 == 0) colors.sheetBackground else colors.zebraRow
                    TonDataRow(
                        entry = entry,
                        backgroundColor = rowBg,
                        onShareClick = { onShareRow(entry) },
                        onEditClick = { onEditRow(entry) },
                        onDeleteClick = { onDeleteRequest(entry) },
                    )
                    HorizontalDivider(thickness = 1.dp, color = colors.gridLine)
                }
                TonTotalsRow(summary = summary)
            }
        }
    }
}

@Composable
private fun TonHeaderRow() {
    val s = LocalAppStrings.current
    val vl = vehicleLocationStringsFor(s.language)
    val onHeader = MaterialTheme.colorScheme.onSecondary
    val headerBg = MaterialTheme.colorScheme.secondary
    val headerStyle = MaterialTheme.typography.labelMedium.copy(color = onHeader, fontWeight = FontWeight.Bold)

    Row(modifier = Modifier.height(IntrinsicSize.Min).background(headerBg), verticalAlignment = Alignment.CenterVertically) {
        TonHeaderCell(s.colDate, TonTableColumns.DATE, headerStyle, TextAlign.Center)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colDriver, TonTableColumns.DRIVER, headerStyle, TextAlign.Start)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(vl.vehicleNoColumn, TonTableColumns.VEHICLE, headerStyle, TextAlign.Center)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colTons, TonTableColumns.TONS, headerStyle, TextAlign.End)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colRatePerTon, TonTableColumns.RATE_PER_TON, headerStyle, TextAlign.End)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colLoading, TonTableColumns.LOADING, headerStyle, TextAlign.Start)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colShop, TonTableColumns.SHOP, headerStyle, TextAlign.Start)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colUnloading, TonTableColumns.UNLOADING, headerStyle, TextAlign.Start)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colTotal, TonTableColumns.TOTAL, headerStyle, TextAlign.End)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colPeople, TonTableColumns.PEOPLE, headerStyle, TextAlign.Center)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colPerPerson, TonTableColumns.PER_PERSON, headerStyle, TextAlign.End)
        TonCellDivider(onHeader.copy(alpha = 0.28f))
        TonHeaderCell(s.colActions, TonTableColumns.ACTIONS, headerStyle, TextAlign.Center)
    }
}

@Composable
private fun TonDataRow(
    entry: TonEntryEntity,
    backgroundColor: Color,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    val monoStyle = LedgerCellMono.copy(color = MaterialTheme.colorScheme.onSurface)

    Row(
        modifier = Modifier.height(IntrinsicSize.Min).background(backgroundColor).testTag("ton_ledger_row_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TonDataCell(entry.date, TonTableColumns.DATE, monoStyle, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.driverName.ifEmpty { "—" }, TonTableColumns.DRIVER, textStyle, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.vehicleNumber.ifEmpty { "—" }, TonTableColumns.VEHICLE, monoStyle, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell(TonWageCalculator.formatTons(entry.weightTons), TonTableColumns.TONS, monoStyle.copy(fontWeight = FontWeight.Bold), TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell(WageCalculator.formatInr(entry.ratePerTon), TonTableColumns.RATE_PER_TON, monoStyle, TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.loadingPlace.ifEmpty { "—" }, TonTableColumns.LOADING, textStyle, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.shopName.ifEmpty { "—" }, TonTableColumns.SHOP, textStyle, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.unloadingPlace.ifEmpty { "—" }, TonTableColumns.UNLOADING, textStyle, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell(WageCalculator.formatInr(entry.totalAmount), TonTableColumns.TOTAL, LedgerCellMono.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold), TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell(entry.numberOfPeople.toString(), TonTableColumns.PEOPLE, monoStyle, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell(WageCalculator.formatInr(entry.perPersonWage), TonTableColumns.PER_PERSON, LedgerCellMono.copy(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold), TextAlign.End)
        TonCellDivider(colors.gridLine)
        Row(
            modifier = Modifier.width(TonTableColumns.ACTIONS).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onShareClick, modifier = Modifier.testTag("ton_share_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.Share, contentDescription = s.actionShare, tint = WhatsAppGreen, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onEditClick, modifier = Modifier.testTag("ton_edit_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = s.actionEdit, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.testTag("ton_delete_entry_${entry.id}")) {
                Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = s.actionDelete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun TonTotalsRow(summary: TonLedgerSummary) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val boldLabel = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    val boldMono = LedgerCellMono.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
            .testTag("ton_ledger_totals_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TonDataCell(s.totalRowLabel, TonTableColumns.DATE, boldLabel, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell(s.rowsBadge(summary.totalEntries), TonTableColumns.DRIVER, boldLabel, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.VEHICLE, boldLabel, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell(TonWageCalculator.formatTons(summary.totalTons), TonTableColumns.TONS, boldMono, TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.RATE_PER_TON, boldLabel, TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.LOADING, boldLabel, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.SHOP, boldLabel, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.UNLOADING, boldLabel, TextAlign.Start)
        TonCellDivider(colors.gridLine)
        TonDataCell(WageCalculator.formatInr(summary.totalAmount), TonTableColumns.TOTAL, boldMono, TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.PEOPLE, boldLabel, TextAlign.Center)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.PER_PERSON, boldLabel, TextAlign.End)
        TonCellDivider(colors.gridLine)
        TonDataCell("", TonTableColumns.ACTIONS, boldLabel, TextAlign.Center)
    }
}

@Composable
private fun TonHeaderCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(text = text, style = style, textAlign = textAlign, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(width).padding(horizontal = 10.dp, vertical = 14.dp))
}

@Composable
private fun TonDataCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(text = text, style = style, textAlign = textAlign, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(width).padding(horizontal = 10.dp, vertical = 12.dp))
}

@Composable
private fun TonCellDivider(color: Color) {
    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(color))
}

@Composable
private fun TonEmptyState(hasAnyEntriesAtAll: Boolean) {
    val s = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("ton_ledger_empty_state"),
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
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasAnyEntriesAtAll) Icons.Default.FilterAltOff else Icons.Default.TableChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = if (hasAnyEntriesAtAll) s.emptyFilterTitle else s.emptyTonTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(text = if (hasAnyEntriesAtAll) s.emptyFilterSub else s.emptyTonSub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun TonDeleteConfirmDialog(
    entry: TonEntryEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp)) },
        title = { Text(text = s.deleteTitle, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = s.deleteConfirmTon(entry.date, TonWageCalculator.formatTons(entry.weightTons), WageCalculator.formatInr(entry.totalAmount)), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                modifier = Modifier.heightIn(min = 48.dp).testTag("ton_confirm_delete_button"),
            ) {
                Text(text = s.actionDelete, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp).testTag("ton_cancel_delete_button")) {
                Text(s.cancel)
            }
        },
    )
}
