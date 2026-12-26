package ir.daftarehesab.app.ui.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.MethodTotal
import ir.daftarehesab.app.data.db.PeriodTotals
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.PeriodKind
import ir.daftarehesab.app.domain.ReportMath
import ir.daftarehesab.app.domain.ReportPeriods
import ir.daftarehesab.app.ui.pro.UpgradeCard
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.ChoiceChip
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.transactions.labelRes
import kotlin.math.abs
import ir.daftarehesab.app.ui.components.isLargeFont
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

private const val CHART_MONTHS = 12
private const val TOP_DEBTORS = 10

/**
 * Reports: what customers owe in total, sales and receipts of a day / week / month (with payment
 * methods), a bar chart of the last 12 months of sales, and the 10 biggest debtors.
 * Everything updates live when transactions change.
 */
@Composable
fun ReportsScreen(
    repository: LedgerRepository,
    digitStyle: DigitStyle,
    fullReports: Boolean,
    onUpgrade: () -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val resources = LocalContext.current.resources
    val today = remember { JalaliDate.today() }

    var kindChoice by rememberSaveable { mutableStateOf(PeriodKind.DAY) }
    // Free version: today's report only (even if a pro choice was saved before a license ended).
    val kind = if (fullReports) kindChoice else PeriodKind.DAY
    var anchorDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var selectedBar by rememberSaveable { mutableStateOf(CHART_MONTHS - 1) }

    val anchor = remember(anchorDay) { runCatching { JalaliDate.fromEpochDay(anchorDay) }.getOrDefault(today) }
    val range = remember(kind, anchor) { ReportPeriods.range(kind, anchor) }
    val todayRange = remember(kind) { ReportPeriods.range(kind, today) }
    val chartRange = remember { ReportPeriods.chartRange(today, CHART_MONTHS) }

    val customers by remember { repository.observeCustomers() }.collectAsState(initial = null)
    val totals by remember(range) { repository.observePeriodTotals(range.from, range.to) }.collectAsState(initial = null)
    val methods by remember(range) { repository.observePaymentsByMethod(range.from, range.to) }.collectAsState(initial = emptyList())
    val daySums by remember { repository.observePurchaseDaySums(chartRange.from, chartRange.to) }.collectAsState(initial = emptyList())

    val receivables = remember(customers) { customers?.let { ReportMath.receivables(it) } }
    val topDebtors = remember(customers) { customers?.let { ReportMath.topDebtors(it, TOP_DEBTORS) } }
    val series = remember(daySums) { ReportMath.monthlySeries(daySums, today, CHART_MONTHS) }

    fun money(amount: Long) = resources.getString(R.string.money_with_unit, MoneyFormatter.format(amount, digitStyle))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(20.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.reports_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            // ---- total receivables ----
            ReportCard(containerColor = DaftarTheme.extra.debtContainer) {
                Text(stringResource(R.string.report_receivable_title), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt)
                Text(
                    text = receivables?.let { money(it.totalOwed) } ?: stringResource(R.string.customers_loading),
                    style = MaterialTheme.typography.headlineMedium,
                    color = DaftarTheme.extra.debt,
                )
                if (receivables != null) {
                    Text(
                        stringResource(R.string.report_debtor_count, DigitMapper.localize(receivables.debtorCount.toString(), digitStyle)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = DaftarTheme.extra.debt,
                    )
                    if (receivables.totalCredit > 0) {
                        Text(
                            stringResource(R.string.report_credit_total, money(receivables.totalCredit)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ---- period report ----
            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(title = stringResource(R.string.report_section_period))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                    horizontalArrangement = spacedBy(8.dp),
                ) {
                    val lockMark = if (fullReports) "" else " " + stringResource(R.string.symbol_lock)
                    ChoiceChip(stringResource(R.string.report_period_day), kind == PeriodKind.DAY, { kindChoice = PeriodKind.DAY })
                    ChoiceChip(
                        stringResource(R.string.report_period_week) + lockMark, kind == PeriodKind.WEEK,
                        { if (fullReports) kindChoice = PeriodKind.WEEK else onUpgrade() },
                    )
                    ChoiceChip(
                        stringResource(R.string.report_period_month) + lockMark, kind == PeriodKind.MONTH,
                        { if (fullReports) kindChoice = PeriodKind.MONTH else onUpgrade() },
                    )
                }

                val months = stringArrayResource(R.array.jalali_months)
                val label = when (kind) {
                    PeriodKind.DAY -> DateText.long(resources, anchor, digitStyle, withWeekday = true)
                    PeriodKind.WEEK -> stringResource(
                        R.string.report_range_week,
                        DateText.numeric(JalaliDate.fromEpochDay(range.from), digitStyle),
                        DateText.numeric(JalaliDate.fromEpochDay(range.to), digitStyle),
                    )
                    PeriodKind.MONTH -> stringResource(
                        R.string.report_month_label,
                        months[anchor.month - 1],
                        DigitMapper.localize(anchor.year.toString(), digitStyle),
                    )
                }
                Row(horizontalArrangement = spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { anchorDay = ReportPeriods.shift(kind, anchor, -1).toEpochDay() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.report_prev), style = MaterialTheme.typography.labelLarge) }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { anchorDay = ReportPeriods.shift(kind, anchor, 1).toEpochDay() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.report_next), style = MaterialTheme.typography.labelLarge) }
                }
                if (range != todayRange) {
                    OutlinedButton(
                        onClick = { anchorDay = today.toEpochDay() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.date_today), style = MaterialTheme.typography.labelLarge) }
                }

                PeriodCards(totals, if (fullReports) methods else emptyList(), digitStyle, ::money)
            }

            // ---- chart ----
            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(title = stringResource(R.string.report_chart_title))
                if (!fullReports) {
                    UpgradeCard(message = stringResource(R.string.report_locked), onUpgrade = onUpgrade)
                } else if (series.all { it.total == 0L }) {
                    Text(stringResource(R.string.report_chart_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ReportCard(containerColor = MaterialTheme.colorScheme.surface, bordered = true) {
                        SalesBarChart(series, selectedBar.coerceIn(0, series.lastIndex), { selectedBar = it }, digitStyle)
                    }
                }
            }

            // ---- top debtors ----
            Column(verticalArrangement = spacedBy(10.dp)) {
                SectionTitle(title = stringResource(R.string.report_top_title))
                val top = topDebtors
                if (top != null && top.isEmpty()) {
                    Text(stringResource(R.string.report_top_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                top?.forEachIndexed { index, customer ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenCustomer(customer.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, DaftarTheme.extra.divider),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = spacedBy(12.dp),
                        ) {
                            Text(
                                DigitMapper.localize((index + 1).toString(), digitStyle),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val large = isLargeFont()
                            val debt: @Composable () -> Unit = {
                                Text(money(abs(customer.balance)), style = MaterialTheme.typography.titleMedium, color = DaftarTheme.extra.debt)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(customer.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                                if (large) debt()
                            }
                            if (!large) debt()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportCard(
    containerColor: androidx.compose.ui.graphics.Color,
    bordered: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = if (bordered) BorderStroke(1.dp, DaftarTheme.extra.divider) else null,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = spacedBy(4.dp)) { content() }
    }
}

@Composable
private fun PeriodCards(
    totals: PeriodTotals?,
    methods: List<MethodTotal>,
    digitStyle: DigitStyle,
    money: (Long) -> String,
) {
    val colors = MaterialTheme.colorScheme
    if (totals == null) {
        Text(stringResource(R.string.customers_loading), style = MaterialTheme.typography.bodyMedium)
        return
    }
    if (totals.purchases == 0L && totals.payments == 0L) {
        Text(stringResource(R.string.report_empty_period), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
        return
    }
    ReportCard(containerColor = colors.primaryContainer) {
        Text(stringResource(R.string.report_sales), style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
        Text(money(totals.purchases), style = MaterialTheme.typography.headlineMedium, color = colors.onPrimaryContainer)
        Text(
            stringResource(R.string.report_count, DigitMapper.localize(totals.purchaseCount.toString(), digitStyle)),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onPrimaryContainer,
        )
    }
    ReportCard(containerColor = DaftarTheme.extra.creditContainer) {
        Text(stringResource(R.string.report_received), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.credit)
        Text(money(totals.payments), style = MaterialTheme.typography.headlineMedium, color = DaftarTheme.extra.credit)
        Text(
            stringResource(R.string.report_count, DigitMapper.localize(totals.paymentCount.toString(), digitStyle)),
            style = MaterialTheme.typography.bodyMedium,
            color = DaftarTheme.extra.credit,
        )
        val byMethod = methods.filter { it.total > 0 }
        if (byMethod.isNotEmpty()) {
            Text(
                stringResource(R.string.report_by_method),
                style = MaterialTheme.typography.labelMedium,
                color = DaftarTheme.extra.credit,
                modifier = Modifier.padding(top = 8.dp),
            )
            PaymentMethod.entries.forEach { method ->
                val amount = byMethod.firstOrNull { it.method == method }?.total ?: 0L
                if (amount > 0) {
                    Text(
                        stringResource(method.labelRes()) + ": " + money(amount),
                        style = MaterialTheme.typography.bodyLarge,
                        color = DaftarTheme.extra.credit,
                    )
                }
            }
            val other = byMethod.filter { it.method == null }.sumOf { it.total }
            if (other > 0) {
                Text(stringResource(R.string.report_method_other) + ": " + money(other), style = MaterialTheme.typography.bodyLarge, color = DaftarTheme.extra.credit)
            }
        }
    }
    val net = totals.purchases - totals.payments
    Text(
        text = when {
            net > 0 -> stringResource(R.string.report_net_up, money(net))
            net < 0 -> stringResource(R.string.report_net_down, money(-net))
            else -> stringResource(R.string.report_net_same)
        },
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSurfaceVariant,
    )
}
