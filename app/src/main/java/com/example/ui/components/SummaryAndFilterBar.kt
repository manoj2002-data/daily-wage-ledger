package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.WageCalculator
import com.example.ui.FilterMode
import com.example.ui.FilterState
import com.example.ui.LedgerSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

val WhatsAppGreen = Color(0xFF16A34A)

@Composable
fun LedgerSummaryBanner(
    summary: LedgerSummary,
    filter: FilterState,
    onExportClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val headerBrush = Brush.linearGradient(
        colors = listOf(
            LedgerTheme.colors.headerBackground,
            LedgerTheme.colors.headerBackground.copy(alpha = 0.90f),
        )
    )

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
                        .background(LedgerTheme.colors.onHeader.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = null,
                        tint = LedgerTheme.colors.onHeader,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.tabSqft,
                        style = MaterialTheme.typography.titleLarge,
                        color = LedgerTheme.colors.onHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = s.subtitleSqft,
                        style = MaterialTheme.typography.labelMedium,
                        color = LedgerTheme.colors.onHeader.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Export CSV + Share on WhatsApp Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_csv_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.onHeader,
                        contentColor = LedgerTheme.colors.headerBackground,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.exportCsv,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onWhatsAppClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sqft_whatsapp_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.shareWhatsApp,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Three High-Contrast Summary KPI Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryStatCard(
                    label = s.entries,
                    value = summary.totalEntries.toString(),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("summary_entries_value"),
                )
                SummaryStatCard(
                    label = s.totalSqft,
                    value = WageCalculator.formatIndianNumber(summary.totalSqft),
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("summary_sqft_value"),
                )
                SummaryStatCard(
                    label = s.totalAmount,
                    value = WageCalculator.formatInr(summary.totalAmount),
                    highlight = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("summary_amount_value"),
                )
            }

            if (filter.mode != FilterMode.ALL) {
                Text(
                    text = s.showingFilter(filter.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = LedgerTheme.colors.onHeader.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) {
            LedgerTheme.colors.sheetBackground
        } else {
            LedgerTheme.colors.onHeader.copy(alpha = 0.14f)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    LedgerTheme.colors.onHeader.copy(alpha = 0.85f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = if (highlight) LedgerNumberLarge else LedgerNumberMedium,
                color = if (highlight) {
                    MaterialTheme.colorScheme.primary
                } else {
                    LedgerTheme.colors.onHeader
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FilterControlBar(
    filter: FilterState,
    filteredCount: Int,
    onSelectAll: () -> Unit,
    onSelectMonth: () -> Unit,
    onSelectDate: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onShiftDate: (Int) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = filter.mode == FilterMode.ALL,
                        onClick = onSelectAll,
                        label = { Text(s.filterAll) },
                        colors = ledgerChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_all_chip"),
                    )
                    FilterChip(
                        selected = filter.mode == FilterMode.MONTH,
                        onClick = onSelectMonth,
                        label = { Text(s.filterMonth) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        colors = ledgerChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_month_chip"),
                    )
                    FilterChip(
                        selected = filter.mode == FilterMode.DATE,
                        onClick = onSelectDate,
                        label = { Text(s.filterDate) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        colors = ledgerChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_date_chip"),
                    )
                }

                Text(
                    text = s.rowsBadge(filteredCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            if (filter.mode == FilterMode.MONTH || filter.mode == FilterMode.DATE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (filter.mode == FilterMode.MONTH) onShiftMonth(-1) else onShiftDate(-1)
                        },
                        modifier = Modifier.testTag("filter_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous",
                        )
                    }

                    TextButton(
                        onClick = {
                            if (filter.mode == FilterMode.MONTH) onOpenMonthPicker() else onOpenDatePicker()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("filter_period_picker_button"),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (filter.mode == FilterMode.MONTH) onShiftMonth(1) else onShiftDate(1)
                            },
                            modifier = Modifier.testTag("filter_next_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next",
                            )
                        }
                        IconButton(
                            onClick = onClearFilter,
                            modifier = Modifier.testTag("filter_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = s.clearBtn,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ledgerChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
)
