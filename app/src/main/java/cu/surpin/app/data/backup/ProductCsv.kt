package cu.surpin.app.data.backup

import cu.surpin.app.domain.model.Category
import cu.surpin.app.domain.model.Product
import cu.surpin.app.domain.model.UnitOfMeasure
import java.math.BigDecimal

object ProductCsv {
    fun export(products: List<Product>, categories: List<Category>, units: List<UnitOfMeasure>): String {
        fun cell(value: String): String {
            // Prevent spreadsheet formula interpretation, including after whitespace.
            val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
            return "\"${safe.replace("\"", "\"\"")}\""
        }
        fun quantity(value: Long) = BigDecimal.valueOf(value, 3).stripTrailingZeros().toPlainString().replace('.', ',')
        val header = listOf("Código", "Descripción", "Categoría", "Unidad", "Existencia", "Existencia mínima")
        val rows = products.map { p -> listOf(p.barcode, p.description, categories.firstOrNull { it.id == p.categoryId }?.name.orEmpty(), units.firstOrNull { it.id == p.unitId }?.abbreviation.orEmpty(), quantity(p.stock), quantity(p.minStock)) }
        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n", postfix = "\r\n") { row -> row.joinToString(";") { cell(it) } }
    }
}
