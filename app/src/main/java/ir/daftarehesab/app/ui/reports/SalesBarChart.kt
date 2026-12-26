package ir.daftarehesab.app.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.domain.ChartMath
import ir.daftarehesab.app.domain.MonthPoint
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * A simple bar chart of monthly sales: one column per month, oldest first (so in right-to-left
 * languages time flows from right to left). Tapping a column shows its month and amount; the chosen
 * column is highlighted. Built from plain boxes, so it needs no chart library.
 */
@Composable
fun SalesBarChart(
    points: List<MonthPoint>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    digitStyle: DigitStyle,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val months = stringArrayResource(R.array.jalali_months)
    val fractions = ChartMath.barFractions(points.map { it.total })
    val selected = points.getOrNull(selectedIndex)
    // A size in dp turned into sp stays the same whatever the system font scale is.
    val axisFontSize = with(LocalDensity.current) { 12.dp.toSp() }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = spacedBy(8.dp)) {
        if (selected != null) {
            Text(
                text = stringResource(
                    R.string.report_chart_selected,
                    months[selected.month - 1],
                    DigitMapper.localize(selected.year.toString(), digitStyle),
                    stringResource(R.string.money_with_unit, MoneyFormatter.format(selected.total, digitStyle)),
                ),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            horizontalArrangement = spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            points.forEachIndexed { index, point ->
                val description = months[point.month - 1] + " " + DigitMapper.localize(point.year.toString(), digitStyle) + ": " +
                    stringResource(R.string.money_with_unit, MoneyFormatter.format(point.total, digitStyle))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = index == selectedIndex, role = Role.Button) { onSelect(index) }
                        .semantics { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .fillMaxHeight(fractions[index])
                                .background(
                                    if (index == selectedIndex) colors.primary else colors.primary.copy(alpha = 0.45f),
                                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                                ),
                        )
                    }
                    Text(
                        text = DigitMapper.localize(point.month.toString(), digitStyle),
                        // Twelve narrow columns: the axis number must not grow past its column.
                        // The full month and amount are read aloud and shown above the chart.
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = axisFontSize),
                        color = if (index == selectedIndex) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}
