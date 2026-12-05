package cu.surpin.app.domain

import cu.surpin.app.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test fun fractionalQuantityRoundsHalfUp() { assertEquals(152L, Money.subtotal(101, 1500)) }
    @Test fun totalSubtractsDiscount() { assertEquals(250L, Money.total(listOf(150, 125), 25)) }
    @Test(expected = IllegalArgumentException::class) fun rejectsExcessDiscount() { Money.total(listOf(100), 101) }
    @Test(expected = ArithmeticException::class) fun rejectsOverflow() { Money.total(listOf(Long.MAX_VALUE, 1), 0) }
}
