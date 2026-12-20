/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.feature.loan.loanapplication

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kpt.core.base.designsystem.theme.KptTheme
import kpt.core.designsystem.fieldofficer.component.AppOutlinedTextField
import kpt.core.designsystem.icon.AppIcons
import kpt.core.designsystem.theme.AppTypography
import kpt.core.ui.components.AppPillSearch
import kpt.feature.loan.generated.resources.Res
import kpt.feature.loan.generated.resources.feature_loanapp_all_products
import kpt.feature.loan.generated.resources.feature_loanapp_current
import kpt.feature.loan.generated.resources.feature_loanapp_no_results
import kpt.feature.loan.generated.resources.feature_loanapp_product_landing_subtitle
import kpt.feature.loan.generated.resources.feature_loanapp_product_landing_title
import kpt.feature.loan.generated.resources.feature_loanapp_product_search
import kpt.feature.loan.generated.resources.feature_loanapp_results
import org.jetbrains.compose.resources.stringResource

/**
 * The product-picker LANDING — the first screen (design SoT: `mockups/loanApplication/stitch/product`).
 * A section heading + helper, a search field (the real catalogue runs to dozens of products), then a
 * single-select list of PRODUCT CARDS: a tonal icon circle, the product name, its terms line, and a
 * check when selected. Choosing a card selects it and warms its template; the sticky Continue bar
 * ([ContinueBar], rendered by the screen) advances.
 */
@Composable
internal fun ProductLandingPage(
    state: LoanApplicationState,
    products: List<LoanProductOption>,
    onAction: (LoanApplicationAction) -> Unit,
) {
    Column(Modifier.fillMaxSize().testTag(LoanApplicationTestTags.PRODUCT_LANDING)) {
        FieldGap()
        Text(
            text = stringResource(Res.string.feature_loanapp_product_landing_title),
            style = AppTypography.titleMedium,
            color = KptTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.feature_loanapp_product_landing_subtitle),
            style = AppTypography.bodyMedium,
            color = KptTheme.colorScheme.onSurfaceVariant,
        )
        FieldGap()
        ProductSearchList(
            query = state.productQuery,
            products = products,
            selectedId = state.selectionId(LoanField.PRODUCT),
            onQueryChange = { onAction(LoanApplicationAction.OnProductQueryChanged(it)) },
            onPick = { onAction(LoanApplicationAction.OnProductSelected(it)) },
            tag = LoanApplicationTestTags.PRODUCT_LIST,
        )
    }
}

/** A search field over a scrollable list of product CARDS — shared by the landing and change sheet. */
@Composable
internal fun ProductSearchList(
    query: String,
    products: List<LoanProductOption>,
    selectedId: Int?,
    onQueryChange: (String) -> Unit,
    onPick: (LoanProductOption) -> Unit,
    tag: String,
    maxListHeight: Int = 0,
) {
    val filtered = remember(query, products) {
        if (query.isBlank()) products else products.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        AppOutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = stringResource(Res.string.feature_loanapp_product_search),
            modifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.PRODUCT_SEARCH),
        )
        FieldGap()
        if (filtered.isEmpty()) {
            Text(
                text = stringResource(Res.string.feature_loanapp_no_results),
                style = AppTypography.bodyMedium,
                color = KptTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val listModifier = Modifier.fillMaxWidth().testTag(tag)
            LazyColumn(
                modifier = if (maxListHeight > 0) listModifier.heightIn(max = maxListHeight.dp) else listModifier,
                verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
            ) {
                items(filtered, key = { it.id }) { product ->
                    ProductCard(product = product, selected = product.id == selectedId, onPick = { onPick(product) })
                }
            }
        }
    }
}

/**
 * The change-product sheet list (design SoT: change-product frame): a pill search, then — once a query
 * is typed — a "Results" group of matches above the full "All products" group, with the current
 * product tagged. Blank query shows just the full list.
 */
@Composable
internal fun ChangeProductList(
    query: String,
    products: List<LoanProductOption>,
    selectedId: Int?,
    currentId: Int?,
    onQueryChange: (String) -> Unit,
    onPick: (LoanProductOption) -> Unit,
    maxListHeight: Int = 0,
) {
    val filtered = remember(query, products) {
        if (query.isBlank()) emptyList() else products.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    val current = stringResource(Res.string.feature_loanapp_current)
    Column(Modifier.fillMaxWidth()) {
        AppPillSearch(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(Res.string.feature_loanapp_product_search),
            modifier = Modifier.testTag(LoanApplicationTestTags.PRODUCT_SEARCH),
        )
        FieldGap()
        val listModifier = Modifier.fillMaxWidth().testTag(LoanApplicationTestTags.CHANGE_PRODUCT_LIST)
        LazyColumn(
            modifier = if (maxListHeight > 0) listModifier.heightIn(max = maxListHeight.dp) else listModifier,
            verticalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
        ) {
            if (query.isNotBlank()) {
                item { ProductSectionLabel(stringResource(Res.string.feature_loanapp_results)) }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.feature_loanapp_no_results),
                            style = AppTypography.bodyMedium,
                            color = KptTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(filtered, key = { "r-${it.id}" }) { p ->
                    ProductCard(p, p.id == selectedId, { onPick(p) }, badge = current.takeIf { p.id == currentId })
                }
                item { ProductSectionLabel(stringResource(Res.string.feature_loanapp_all_products)) }
            }
            items(products, key = { "a-${it.id}" }) { p ->
                ProductCard(p, p.id == selectedId, { onPick(p) }, badge = current.takeIf { p.id == currentId })
            }
        }
    }
}

@Composable
private fun ProductSectionLabel(text: String) {
    Text(
        text = text,
        style = AppTypography.labelMedium,
        color = KptTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = KptTheme.spacing.xs, top = KptTheme.spacing.xs),
    )
}

/**
 * One product as a single-select CARD (design SoT): a tonal icon circle, the title-cased name, a
 * terms line (principal range · rate · frequency), and a trailing check when selected. Selected =
 * a 2dp primary outline on the lowest surface; unselected = no outline on the low container.
 */
@Composable
private fun ProductCard(
    product: LoanProductOption,
    selected: Boolean,
    onPick: () -> Unit,
    badge: String? = null,
) {
    val scheme = KptTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CARD_RADIUS.dp))
            .background(if (selected) scheme.surfaceContainerLowest else scheme.surfaceContainerLow)
            .border(
                BorderStroke(2.dp, if (selected) scheme.primary else Color.Transparent),
                RoundedCornerShape(CARD_RADIUS.dp),
            )
            .clickable(onClick = onPick)
            .testTag(LoanApplicationTestTags.productRow(product.id)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(KptTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.md),
        ) {
            Box(
                modifier = Modifier.size(ICON_CIRCLE.dp).clip(CircleShape).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.RequestQuote,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(ICON_GLYPH.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KptTheme.spacing.sm),
                ) {
                    Text(
                        text = product.name.toDisplayCase(),
                        style = AppTypography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(scheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badge,
                                style = AppTypography.labelSmall,
                                color = scheme.onPrimaryContainer,
                                maxLines = 1,
                            )
                        }
                    }
                }
                product.termsLine()?.let { line ->
                    Text(text = line, style = AppTypography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2)
                }
            }
            if (selected) {
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * The product's terms, as a compact one-line summary built from the catalogue values. Separators and
 * the currency code / server frequency label are data, not translatable copy — no hardcoded prose.
 */
private fun LoanProductOption.termsLine(): String? {
    val code = (currencySymbol ?: currencyCode)?.takeIf { it.isNotBlank() }
    val parts = buildList {
        val min = minPrincipal
        val max = maxPrincipal
        when {
            min != null && max != null && min != max ->
                add(listOfNotNull(code, "${min.grouped()} to ${max.grouped()}").joinToString(" "))
            max != null -> add(listOfNotNull(code, max.grouped()).joinToString(" "))
            min != null -> add(listOfNotNull(code, min.grouped()).joinToString(" "))
        }
        interestRatePerPeriod?.let { r ->
            add("${r.rate()}%" + (interestFrequency?.periodWord()?.let { " $it" }.orEmpty()))
        }
        maxRepayments?.takeIf { it > 0 }?.let { add("up to $it months") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** The server frequency label as a compact adverb: "Per month" -> "monthly", "Per year" -> "yearly". */
private fun String.periodWord(): String? = takeIf { it.isNotBlank() }?.let {
    val l = it.lowercase()
    when {
        "month" in l -> "monthly"
        "year" in l || "annum" in l -> "yearly"
        "fortnight" in l -> "fortnightly"
        "week" in l -> "weekly"
        "day" in l || "daily" in l -> "daily"
        else -> l
    }
}

/** Thousands-grouped whole number, KMP-safe (no platform NumberFormat): 50000 -> "50,000". */
private fun Double.grouped(): String =
    toLong().toString().reversed().chunked(3).joinToString(",").reversed()

/** The rate without a redundant ".0": 2.0 -> "2", 2.5 -> "2.5". */
private fun Double.rate(): String = if (this == toLong().toDouble()) toLong().toString() else toString()

/**
 * Fineract product names arrive ALL-CAPS ("CREDITO SOLIDARIO"); title-case each word for display
 * (the id is what the payload sends, so this is display-only and never reaches the wire).
 */
internal fun String.toDisplayCase(): String =
    lowercase().split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
    }

private const val CARD_RADIUS = 16
private const val ICON_CIRCLE = 44
private const val ICON_GLYPH = 22
