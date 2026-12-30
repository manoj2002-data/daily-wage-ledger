package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.example.domain.CategorySummary
import com.example.domain.DailySummaryRow
import com.example.domain.DateUtils
import com.example.domain.MonthlyBreakdownRow
import com.example.domain.MonthlySummaryCalculator
import com.example.domain.PeriodSummaryReport
import com.example.domain.SummaryCategory
import com.example.domain.SummaryPeriodMode
import com.example.domain.TonWageCalculator
import com.example.domain.WageCalculator
import com.example.domain.WhatsAppSharer
import com.example.ui.components.WhatsAppGreen
import com.example.ui.components.YearMonthPickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.SummaryStrings
import com.example.ui.i18n.summaryStringsFor
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerTheme

@Composable
fun MonthlySummaryScreen(
    sqftEntries: List<WorkEntryEntity>,
    tonEntries: List<TonEntryEntity>,
    slabEntries: List<SlabEntryEntity>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val ss = remember(s.language) { summaryStringsFor(s.language) }

    val currentMonthIso = remember { DateUtils.currentMonthIso() }
    val currentYear = remember(currentMonthIso) { DateUtils.parseYearMonth(currentMonthIso).first }

    var mode by rememberSaveable { mutableStateOf(SummaryPeriodMode.MONTH) }
    var selectedMonth by rememberSaveable { mutableStateOf(currentMonthIso) }
    var selectedYear by rememberSaveable { mutableIntStateOf(currentYear) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearPicker by remember { mutableStateOf(false) }

    val report = remember(sqftEntries, tonEntries, slabEntries, mode, selectedMonth, selectedYear, currentYear) {
        MonthlySummaryCalculator.calculate(
            sqftEntries = sqftEntries,
            tonEntries = tonEntries,
            slabEntries = slabEntries,
            mode = mode,
            selectedMonth = selectedMonth,
            selectedYear = selectedYear,
            currentYear = currentYear,
        )
    }

    val periodLabel = remember(mode, selectedMonth, selectedYear) {
        if (mode == SummaryPeriodMode.MONTH) DateUtils.formatMonthDisplay(selectedMonth)
        else selectedYear.toString()
    }

    val isCurrentPeriod = if (mode == SummaryPeriodMode.MONTH) {
        selectedMonth == currentMonthIso
    } else {
        selectedYear == currentYear
    }

    val shortMonths = remember { DateUtils.shortMonthNames() }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val onShareClick: () -> Unit = {
        val message = WhatsAppSharer.formatPeriodSummary(report, periodLabel, s)
        WhatsAppSharer.openWhatsApp(context, message)
    }

    val onShiftPeriod: (Int) -> Unit = { delta ->
        if (mode == SummaryPeriodMode.MONTH) {
            val nextMonth = DateUtils.shiftIsoMonth(selectedMonth, delta)
            selectedMonth = nextMonth
            selectedYear = DateUtils.parseYearMonth(nextMonth).first
        } else {
            selectedYear = (selectedYear + delta).coerceIn(2000, 2100)
        }
    }

    val onResetToCurrent: () -> Unit = {
        if (mode == SummaryPeriodMode.MONTH) {
            selectedMonth = currentMonthIso
            selectedYear = currentYear
        } else {
            selectedYear = currentYear
        }
    }

    val onSelectMonthFromYear: (String) -> Unit = { isoMonth ->
        selectedMonth = isoMonth
        selectedYear = DateUtils.parseYearMonth(isoMonth).first
        mode = SummaryPeriodMode.MONTH
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = navBottomPadding + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "filter") {
                        PeriodFilterCard(
                            ss = ss,
                            mode = mode,
                            periodLabel = periodLabel,
                            isCurrentPeriod = isCurrentPeriod,
                            onModeChange = { nextMode ->
                                if (nextMode == SummaryPeriodMode.YEAR && mode == SummaryPeriodMode.MONTH) {
                                    selectedYear = DateUtils.parseYearMonth(selectedMonth).first
                                }
                                mode = nextMode
                            },
                            onShift = onShiftPeriod,
                            onOpenPicker = {
                                if (mode == SummaryPeriodMode.MONTH) showMonthPicker = true
                                else showYearPicker = true
                            },
                            onResetToCurrent = onResetToCurrent,
                        )
                    }
                    item(key = "hero") {
                        HeroTotalSummaryCard(
                            ss = ss,
                            report = report,
                            periodLabel = periodLabel,
                            onShareClick = onShareClick,
                        )
                    }
                    item(key = "categories") {
                        WorkTypeBreakdownCard(ss = ss, report = report)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = navBottomPadding + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (report.totalEntries == 0) {
                        item(key = "empty") {
                            SummaryEmptyStateCard(ss = ss)
                        }
                    } else if (mode == SummaryPeriodMode.MONTH) {
                        item(key = "daily_header") {
                            BreakdownSectionHeader(
                                title = ss.dailyBreakdownTitle,
                                subtitle = "${report.activeDays} ${ss.activeDaysLabel}",
                            )
                        }
                        items(report.dailyBreakdown, key = { it.date }) { row ->
                            DailySummaryCard(row = row, ss = ss)
                        }
                    } else {
                        item(key = "monthly_breakdown") {
                            YearlyMonthlyBreakdownCard(
                                ss = ss,
                                rows = report.monthlyBreakdown,
                                shortMonths = shortMonths,
                                onMonthTap = onSelectMonthFromYear,
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 4.dp,
                    bottom = navBottomPadding + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filter") {
                    PeriodFilterCard(
                        ss = ss,
                        mode = mode,
                        periodLabel = periodLabel,
                        isCurrentPeriod = isCurrentPeriod,
                        onModeChange = { nextMode ->
                            if (nextMode == SummaryPeriodMode.YEAR && mode == SummaryPeriodMode.MONTH) {
                                selectedYear = DateUtils.parseYearMonth(selectedMonth).first
                            }
                            mode = nextMode
                        },
                        onShift = onShiftPeriod,
                        onOpenPicker = {
                            if (mode == SummaryPeriodMode.MONTH) showMonthPicker = true
                            else showYearPicker = true
                        },
                        onResetToCurrent = onResetToCurrent,
                    )
                }

                item(key = "hero") {
                    HeroTotalSummaryCard(
                        ss = ss,
                        report = report,
                        periodLabel = periodLabel,
                        onShareClick = onShareClick,
                    )
                }

                if (report.totalEntries == 0) {
                    item(key = "empty") {
                        SummaryEmptyStateCard(ss = ss)
                    }
                } else {
                    item(key = "categories") {
                        WorkTypeBreakdownCard(ss = ss, report = report)
                    }

                    if (mode == SummaryPeriodMode.MONTH) {
                        item(key = "daily_header") {
                            BreakdownSectionHeader(
                                title = ss.dailyBreakdownTitle,
                                subtitle = "${report.activeDays} ${ss.activeDaysLabel}",
                            )
                        }
                        items(report.dailyBreakdown, key = { it.date }) { row ->
                            DailySummaryCard(row = row, ss = ss)
                        }
                    } else {
                        item(key = "monthly_breakdown") {
                            YearlyMonthlyBreakdownCard(
                                ss = ss,
                                rows = report.monthlyBreakdown,
                                shortMonths = shortMonths,
                                onMonthTap = onSelectMonthFromYear,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        YearMonthPickerDialog(
            initialIsoMonth = selectedMonth,
            onMonthSelected = { isoMonth ->
                selectedMonth = isoMonth
                selectedYear = DateUtils.parseYearMonth(isoMonth).first
            },
            onDismiss = { showMonthPicker = false },
        )
    }

    if (showYearPicker) {
        SummaryYearPickerDialog(
            title = ss.selectYearTitle,
            selectedYear = selectedYear,
            availableYears = report.availableYears,
            onYearSelected = { year ->
                selectedYear = year
                showYearPicker = false
            },
            onDismiss = { showYearPicker = false },
        )
    }
}

@Composable
private fun PeriodFilterCard(
    ss: SummaryStrings,
    mode: SummaryPeriodMode,
    periodLabel: String,
    isCurrentPeriod: Boolean,
    onModeChange: (SummaryPeriodMode) -> Unit,
    onShift: (Int) -> Unit,
    onOpenPicker: () -> Unit,
    onResetToCurrent: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PeriodModeSegment(
                            label = ss.modeMonth,
                            selected = mode == SummaryPeriodMode.MONTH,
                            onClick = { onModeChange(SummaryPeriodMode.MONTH) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("summary_mode_month"),
                        )
                        PeriodModeSegment(
                            label = ss.modeYear,
                            selected = mode == SummaryPeriodMode.YEAR,
                            onClick = { onModeChange(SummaryPeriodMode.YEAR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("summary_mode_year"),
                        )
                    }
                }

                if (!isCurrentPeriod) {
                    TextButton(
                        onClick = onResetToCurrent,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("summary_jump_current_button"),
                    ) {
                        Text(
                            text = if (mode == SummaryPeriodMode.MONTH) ss.thisMonth else ss.thisYear,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onShift(-1) },
                    modifier = Modifier.testTag("summary_prev_period_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous period",
                    )
                }

                TextButton(
                    onClick = onOpenPicker,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("summary_period_picker_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { onShift(1) },
                    modifier = Modifier.testTag("summary_next_period_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next period",
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroTotalSummaryCard(
    ss: SummaryStrings,
    report: PeriodSummaryReport,
    periodLabel: String,
    onShareClick: () -> Unit,
) {
    val brush = Brush.linearGradient(
        colors = listOf(
            LedgerTheme.colors.headerBackground,
            MaterialTheme.colorScheme.secondary,
        )
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LedgerTheme.colors.onHeader.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = null,
                        tint = LedgerTheme.colors.onHeader,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ss.totalEarnings,
                        style = MaterialTheme.typography.labelLarge,
                        color = LedgerTheme.colors.onHeader.copy(alpha = 0.85f),
                    )
                    Text(
                        text = WageCalculator.formatInr(report.totalEarnings),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = LedgerTheme.colors.onHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("summary_total_earnings_value"),
                    )
                }
            }

            // Compact secondary stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroMiniPill(
                    label = ss.entriesLabel,
                    value = report.totalEntries.toString(),
                    modifier = Modifier.weight(1f),
                )
                HeroMiniPill(
                    label = ss.activeDaysLabel,
                    value = report.activeDays.toString(),
                    modifier = Modifier.weight(1f),
                )
                HeroMiniPill(
                    label = ss.avgPerDayLabel,
                    value = WageCalculator.formatInr(report.avgPerActiveDay),
                    modifier = Modifier.weight(1.35f),
                )
            }

            // Primary quantity KPI tiles: Total Tonnage & Total Sq.ft (combined)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroQuantityTile(
                    icon = Icons.Default.Scale,
                    label = ss.totalTonnage,
                    value = "${TonWageCalculator.formatTons(report.totalTons)} ${ss.tonsUnit}",
                    subtext = null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("summary_total_tonnage_value"),
                )
                HeroQuantityTile(
                    icon = Icons.Default.Straighten,
                    label = ss.totalSqftCombined,
                    value = "${WageCalculator.formatIndianNumber(report.totalSqft)} ${ss.sqftUnit}",
                    subtext = if (report.slabTabSqft > 0.0 || report.totalSlabs > 0) {
                        "${ss.sqftTabLabel}: ${WageCalculator.formatIndianNumber(report.sqftTabSqft)} + ${ss.slabTabLabel}: ${WageCalculator.formatIndianNumber(report.slabTabSqft)} (${report.totalSlabs} ${ss.slabsUnit})"
                    } else null,
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("summary_total_sqft_value"),
                )
            }

            Button(
                onClick = onShareClick,
                enabled = report.totalEntries > 0,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = Color.White,
                    disabledContainerColor = LedgerTheme.colors.onHeader.copy(alpha = 0.22f),
                    disabledContentColor = LedgerTheme.colors.onHeader.copy(alpha = 0.65f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("summary_share_whatsapp_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${ss.shareSummaryBtn} ($periodLabel)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeroMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = LedgerTheme.colors.onHeader.copy(alpha = 0.14f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LedgerTheme.colors.onHeader.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = LedgerNumberMedium,
                color = LedgerTheme.colors.onHeader,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroQuantityTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtext: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = LedgerTheme.colors.sheetBackground,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = LedgerNumberLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtext != null) {
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WorkTypeBreakdownCard(
    ss: SummaryStrings,
    report: PeriodSummaryReport,
) {
    val s = LocalAppStrings.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = ss.workTypeBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Proportional stacked share bar in exact tab colors
            if (report.totalEarnings > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    report.categories.forEach { cat ->
                        if (cat.shareFraction > 0.005f) {
                            val animatedWeight by animateFloatAsState(
                                targetValue = cat.shareFraction,
                                animationSpec = tween(durationMillis = 450),
                                label = "share_${cat.category.name}",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(animatedWeight.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(categoryColor(cat.category))
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                report.categories.forEachIndexed { index, cat ->
                    if (index > 0) {
                        HorizontalDivider(color = LedgerTheme.colors.gridLine.copy(alpha = 0.7f))
                    }
                    CategoryBreakdownRow(cat = cat, ss = ss, tabTitle = when (cat.category) {
                        SummaryCategory.SQFT -> s.tabSqft
                        SummaryCategory.TON -> s.tabTon
                        SummaryCategory.SLAB -> s.tabSlab
                    })
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    cat: CategorySummary,
    ss: SummaryStrings,
    tabTitle: String,
) {
    val accent = categoryColor(cat.category)
    val icon = when (cat.category) {
        SummaryCategory.SQFT -> Icons.Default.Straighten
        SummaryCategory.TON -> Icons.Default.Scale
        SummaryCategory.SLAB -> Icons.Default.Layers
    }
    val metricLine = when (cat.category) {
        SummaryCategory.SQFT -> "${cat.entryCount} ${ss.entriesLabel} • ${WageCalculator.formatIndianNumber(cat.totalSqft)} ${ss.sqftUnit}"
        SummaryCategory.TON -> "${cat.entryCount} ${ss.entriesLabel} • ${TonWageCalculator.formatTons(cat.totalTons)} ${ss.tonsUnit}"
        SummaryCategory.SLAB -> "${cat.entryCount} ${ss.entriesLabel} • ${cat.totalSlabs} ${ss.slabsUnit} (${WageCalculator.formatIndianNumber(cat.totalSqft)} ${ss.sqftUnit})"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = tabTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = metricLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = WageCalculator.formatInr(cat.earnings),
                style = LedgerNumberMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = "${cat.sharePercent}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@Composable
private fun BreakdownSectionHeader(
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DailySummaryCard(
    row: DailySummaryRow,
    ss: SummaryStrings,
) {
    val qtyParts = buildList {
        if (row.totalTons > 0.0) add("${TonWageCalculator.formatTons(row.totalTons)} ${ss.tonsUnit}")
        if (row.totalSqft > 0.0) add("${WageCalculator.formatIndianNumber(row.totalSqft)} ${ss.sqftUnit}")
        if (row.totalSlabs > 0) add("${row.totalSlabs} ${ss.slabsUnit}")
    }.joinToString(" • ")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.date,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = buildString {
                        append("${row.entryCount} ${ss.entriesLabel}")
                        if (qtyParts.isNotEmpty()) append(" • $qtyParts")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = WageCalculator.formatInr(row.totalEarnings),
                style = LedgerNumberMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun YearlyMonthlyBreakdownCard(
    ss: SummaryStrings,
    rows: List<MonthlyBreakdownRow>,
    shortMonths: List<String>,
    onMonthTap: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = ss.monthlyBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = ss.tapMonthHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))

            rows.forEach { row ->
                val monthName = shortMonths.getOrElse(row.monthOneBased - 1) { row.isoMonth }
                val animatedBar by animateFloatAsState(
                    targetValue = row.barFraction,
                    animationSpec = tween(durationMillis = 400),
                    label = "month_bar_${row.monthOneBased}",
                )
                val barColor = if (row.isMax) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.78f)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (row.entryCount > 0) {
                        LedgerTheme.colors.zebraRow
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onMonthTap(row.isoMonth) }
                        .testTag("summary_month_row_${row.monthOneBased}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = monthName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(40.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (animatedBar > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedBar.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(barColor),
                                    )
                                }
                            }
                            if (row.entryCount > 0) {
                                Text(
                                    text = buildString {
                                        append("${row.entryCount} ${ss.entriesLabel}")
                                        if (row.totalTons > 0.0) {
                                            append(" • ${TonWageCalculator.formatTons(row.totalTons)}t")
                                        }
                                        if (row.totalSqft > 0.0) {
                                            append(" • ${WageCalculator.formatIndianNumber(row.totalSqft)} sq.ft")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text(
                                    text = ss.noEntriesShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }
                        }
                        Text(
                            text = if (row.entryCount > 0) WageCalculator.formatInr(row.totalEarnings) else "—",
                            style = LedgerNumberMedium,
                            color = if (row.isMax) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryEmptyStateCard(ss: SummaryStrings) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.gridLine),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("summary_empty_state"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Assessment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = ss.emptyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = ss.emptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryYearPickerDialog(
    title: String,
    selectedYear: Int,
    availableYears: List<Int>,
    onYearSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val years = remember(selectedYear, availableYears) {
        val set = LinkedHashSet<Int>()
        set.addAll(availableYears)
        for (y in (selectedYear + 1) downTo (selectedYear - 4)) {
            if (y in 2000..2100) set.add(y)
        }
        set.sortedDescending()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                years.chunked(3).forEach { rowYears ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowYears.forEach { year ->
                            val isSelected = year == selectedYear
                            Surface(
                                onClick = { onYearSelected(year) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) null
                                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("year_picker_$year"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = year.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        repeat(3 - rowYears.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

@Composable
private fun categoryColor(category: SummaryCategory): Color = when (category) {
    SummaryCategory.SQFT -> MaterialTheme.colorScheme.primary
    SummaryCategory.TON -> MaterialTheme.colorScheme.secondary
    SummaryCategory.SLAB -> MaterialTheme.colorScheme.tertiary
}
