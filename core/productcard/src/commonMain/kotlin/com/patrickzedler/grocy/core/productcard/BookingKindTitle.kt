package com.patrickzedler.grocy.core.productcard

import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_fact_check
import com.patrickzedler.grocy.core.resources.ic_rounded_restaurant
import com.patrickzedler.grocy.core.resources.ic_rounded_shopping_basket
import com.patrickzedler.grocy.core.resources.ic_rounded_swap_horiz
import com.patrickzedler.grocy.core.resources.stock_consume
import com.patrickzedler.grocy.core.resources.stock_inventory
import com.patrickzedler.grocy.core.resources.stock_purchase
import com.patrickzedler.grocy.core.resources.stock_transfer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** The title of the page of [this] kind, like Grocy's. */
val BookingKind.title: StringResource
    get() = when (this) {
        BookingKind.PURCHASE -> Res.string.stock_purchase
        BookingKind.CONSUME -> Res.string.stock_consume
        BookingKind.TRANSFER -> Res.string.stock_transfer
        BookingKind.INVENTORY -> Res.string.stock_inventory
    }

/** The icon of the page of [this] kind, the same as on the start screen's buttons. */
val BookingKind.icon: DrawableResource
    get() = when (this) {
        BookingKind.PURCHASE -> Res.drawable.ic_rounded_shopping_basket
        BookingKind.CONSUME -> Res.drawable.ic_rounded_restaurant
        BookingKind.TRANSFER -> Res.drawable.ic_rounded_swap_horiz
        BookingKind.INVENTORY -> Res.drawable.ic_rounded_fact_check
    }
