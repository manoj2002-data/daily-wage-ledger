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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.WorkEntryEntity
import com.example.domain.WageCalculator
import com.example.ui.LedgerSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.vehicleLocationStringsFor
import com.example.ui.theme.LedgerCellMono
import com.example.ui.theme.LedgerTheme

private object TableColumns {
    val DATE = 122.dp
    val DRIVER = 148.dp
    val VEHICLE = 140.dp
    val SQFT = 96.dp
    val LOADING = 152.dp
    val SHOP = 152.dp
    val UNLOADING = 152.dp
    val RATE = 78.dp
    val TOTAL = 124.dp
    val PEOPLE = 82.dp
    val PER_PERSON = 132.dp
    val ACTIONS = 152.dp
}

@Composable
fun LedgerTableSection(
    entries: List<WorkEntryEntity>,
    summary: LedgerSummary,
    hasAnyEntriesAtAll: Boolean,
    onShareRow: (WorkEntryEntity) -> Unit,
    onEditRow: (WorkEntryEntity) -> Unit,
    onDeleteRequest: (WorkEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (entries.isEmpty()) {
            LedgerEmptyState(hasAnyEntriesAtAll = hasAnyEntriesAtAll)
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = s.scrollHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }

        val hScrollState = rememberScrollState()
        val colors = LedgerTheme.colors

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("excel_ledger_table"),
            shape = RoundedCornerShape(12.dp),
            color = colors.sheetBackground,
            border = BorderStroke(1.5.dp, colors.gridLine),
            shadowElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScrollState),
            ) {
                LedgerHeaderRow()

                entries.forEachIndexed { index, entry ->
                    val rowBg = if (index % 2 == 0) colors.sheetBackground else colors.zebraRow
                    LedgerDataRow(
                        entry = entry,
                        backgroundColor = rowBg,
                        onShareClick = { onShareRow(entry) },
                        onEditClick = { onEditRow(entry) },
                        onDeleteClick = { onDeleteRequest(entry) },
                    )
                    HorizontalDivider(thickness = 1.dp, color = colors.gridLine)
                }

                LedgerTotalsRow(summary = summary)
            }
        }
    }
}

@Composable
private fun LedgerHeaderRow() {
    val s = LocalAppStrings.current
    val vl = vehicleLocationStringsFor(s.language)
    val colors = LedgerTheme.colors
    val headerStyle = MaterialTheme.typography.labelMedium.copy(
        color = colors.onHeader,
        fontWeight = FontWeight.Bold,
    )

    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(colors.headerBackground),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderCell(s.colDate, TableColumns.DATE, headerStyle, TextAlign.Center)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colDriver, TableColumns.DRIVER, headerStyle, TextAlign.Start)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(vl.vehicleNoColumn, TableColumns.VEHICLE, headerStyle, TextAlign.Center)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colSqft, TableColumns.SQFT, headerStyle, TextAlign.End)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colLoading, TableColumns.LOADING, headerStyle, TextAlign.Start)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colShop, TableColumns.SHOP, headerStyle, TextAlign.Start)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colUnloading, TableColumns.UNLOADING, headerStyle, TextAlign.Start)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colRate, TableColumns.RATE, headerStyle, TextAlign.Center)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colTotal, TableColumns.TOTAL, headerStyle, TextAlign.End)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colPeople, TableColumns.PEOPLE, headerStyle, TextAlign.Center)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colPerPerson, TableColumns.PER_PERSON, headerStyle, TextAlign.End)
        CellDivider(colors.onHeader.copy(alpha = 0.28f))
        HeaderCell(s.colActions, TableColumns.ACTIONS, headerStyle, TextAlign.Center)
    }
}

@Composable
private fun LedgerDataRow(
    entry: WorkEntryEntity,
    backgroundColor: Color,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val textStyle = MaterialTheme.typography.bodyMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Medium,
    )
    val monoStyle = LedgerCellMono.copy(color = MaterialTheme.colorScheme.onSurface)
    val isBothRate = entry.ratePerSqft >= 2.0

    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(backgroundColor)
            .testTag("ledger_row_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DataCell(entry.date, TableColumns.DATE, monoStyle, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(entry.driverName.ifEmpty { "—" }, TableColumns.DRIVER, textStyle, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell(entry.vehicleNumber.ifEmpty { "—" }, TableColumns.VEHICLE, monoStyle, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(WageCalculator.formatIndianNumber(entry.sqftLoad), TableColumns.SQFT, monoStyle, TextAlign.End)
        CellDivider(colors.gridLine)
        DataCell(entry.loadingPlace.ifEmpty { "—" }, TableColumns.LOADING, textStyle, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell(entry.shopName.ifEmpty { "—" }, TableColumns.SHOP, textStyle, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell(entry.unloadingPlace.ifEmpty { "—" }, TableColumns.UNLOADING, textStyle, TextAlign.Start)
        CellDivider(colors.gridLine)

        Box(
            modifier = Modifier
                .width(TableColumns.RATE)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isBothRate) colors.bothRateContainer else colors.singleRateContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = WageCalculator.formatInr(entry.ratePerSqft),
                    style = LedgerCellMono.copy(fontWeight = FontWeight.Bold),
                    color = if (isBothRate) colors.onBothRateContainer else colors.onSingleRateContainer,
                )
            }
        }
        CellDivider(colors.gridLine)

        DataCell(
            text = WageCalculator.formatInr(entry.totalAmount),
            width = TableColumns.TOTAL,
            style = LedgerCellMono.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.End,
        )
        CellDivider(colors.gridLine)
        DataCell(entry.numberOfPeople.toString(), TableColumns.PEOPLE, monoStyle, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(
            text = WageCalculator.formatInr(entry.perPersonWage),
            width = TableColumns.PER_PERSON,
            style = LedgerCellMono.copy(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.End,
        )
        CellDivider(colors.gridLine)

        // Row Actions: WhatsApp Share + Edit + Delete (all 48dp touch targets)
        Row(
            modifier = Modifier
                .width(TableColumns.ACTIONS)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onShareClick,
                modifier = Modifier.testTag("share_entry_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = s.actionShare,
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("edit_entry_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = s.actionEdit,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_entry_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = s.actionDelete,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LedgerTotalsRow(summary: LedgerSummary) {
    val s = LocalAppStrings.current
    val colors = LedgerTheme.colors
    val boldLabel = MaterialTheme.typography.labelLarge.copy(
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
    )
    val boldMono = LedgerCellMono.copy(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )

    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(colors.footerRow)
            .testTag("ledger_totals_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DataCell(s.totalRowLabel, TableColumns.DATE, boldLabel, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(s.rowsBadge(summary.totalEntries), TableColumns.DRIVER, boldLabel, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.VEHICLE, boldLabel, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(WageCalculator.formatIndianNumber(summary.totalSqft), TableColumns.SQFT, boldMono, TextAlign.End)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.LOADING, boldLabel, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.SHOP, boldLabel, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.UNLOADING, boldLabel, TextAlign.Start)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.RATE, boldLabel, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell(WageCalculator.formatInr(summary.totalAmount), TableColumns.TOTAL, boldMono, TextAlign.End)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.PEOPLE, boldLabel, TextAlign.Center)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.PER_PERSON, boldLabel, TextAlign.End)
        CellDivider(colors.gridLine)
        DataCell("", TableColumns.ACTIONS, boldLabel, TextAlign.Center)
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(
        text = text,
        style = style,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 10.dp, vertical = 14.dp),
    )
}

@Composable
private fun DataCell(text: String, width: Dp, style: TextStyle, textAlign: TextAlign) {
    Text(
        text = text,
        style = style,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    )
}

@Composable
private fun CellDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(color),
    )
}

@Composable
private fun LedgerEmptyState(hasAnyEntriesAtAll: Boolean) {
    val s = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_empty_state"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasAnyEntriesAtAll) Icons.Default.FilterAltOff else Icons.Default.TableChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (hasAnyEntriesAtAll) s.emptyFilterTitle else s.emptySqftTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (hasAnyEntriesAtAll) s.emptyFilterSub else s.emptySqftSub,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
