package cu.surpin.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

object Money {
    fun subtotal(unitPrice: Long, quantity: Long): Long {
        require(unitPrice >= 0 && quantity > 0)
        return BigDecimal.valueOf(unitPrice).multiply(BigDecimal.valueOf(quantity))
            .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP).longValueExact()
    }
    fun total(subtotals: List<Long>, discount: Long): Long {
        require(subtotals.all { it >= 0 } && discount >= 0)
        val sum = subtotals.fold(0L, Math::addExact)
        require(discount <= sum) { "El descuento supera el subtotal" }
        return sum - discount
    }
}
