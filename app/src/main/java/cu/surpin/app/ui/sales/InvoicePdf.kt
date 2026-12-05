package cu.surpin.app.ui.sales

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import cu.surpin.app.R
import cu.surpin.app.domain.model.Product
import cu.surpin.app.domain.model.Sale
import cu.surpin.app.domain.model.SaleItem
import cu.surpin.app.domain.model.Settings
import cu.surpin.app.ui.products.ProductViewModel
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object InvoicePdf {
    suspend fun share(context: Context, sale: Sale, items: List<SaleItem>, products: List<Product>, settings: Settings) {
        val file = withContext(Dispatchers.IO) { create(context, sale, items, products, settings) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.invoice_share_title)))
    }
    private fun create(context: Context, sale: Sale, items: List<SaleItem>, products: List<Product>, settings: Settings): File {
        val document = PdfDocument()
        try {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 36, 58); textSize = 12f }
            var pageNumber = 0; var page: PdfDocument.Page? = null; var canvas: Canvas? = null; var y = 0f
            fun newPage() {
                page?.let(document::finishPage); pageNumber++
                val next = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                page = next; canvas = next.canvas; y = 44f
            }
            fun line(text: String, bold: Boolean = false) {
                // Wrap text so long descriptions remain within the page margins.
                val chunks = text.chunked(70).ifEmpty { listOf("") }
                for (chunk in chunks) {
                    if (y > 800f) newPage()
                    paint.isFakeBoldText = bold; canvas?.drawText(chunk, 42f, y, paint); y += 20f
                }
            }
            newPage()
            val bitmap = settings.logoPath?.let(BitmapFactory::decodeFile) ?: BitmapFactory.decodeResource(context.resources, R.drawable.surpin_logo)
            if (bitmap != null) { canvas?.drawBitmap(bitmap, null, RectF(40f, y, 190f, y + 60f), paint); y += 75f; bitmap.recycle() }
            line(settings.companyName, true); if (settings.phone.isNotBlank()) line(settings.phone); if (settings.address.isNotBlank()) line(settings.address)
            y += 10f; line(context.getString(R.string.sale_number, sale.number), true); line(DateFormat.getDateTimeInstance().format(Date(sale.date)))
            sale.customerName?.let { line(context.getString(R.string.invoice_client, it)) }; line(context.getString(R.string.invoice_payment, sale.paymentMethod)); y += 10f
            items.forEach { item ->
                val title = products.firstOrNull { it.id == item.productId }?.description ?: context.getString(R.string.missing_product)
                line(title, true)
                val price = "${settings.currency} ${ProductViewModel.decimal(item.unitPrice, 2)}"
                val subtotal = "${settings.currency} ${ProductViewModel.decimal(item.subtotal, 2)}"
                line(context.getString(R.string.invoice_item, ProductViewModel.decimal(item.quantity, 3), price, subtotal))
            }
            y += 10f; line(context.getString(R.string.invoice_discount, "${settings.currency} ${ProductViewModel.decimal(sale.discount, 2)}")); line(context.getString(R.string.invoice_total, "${settings.currency} ${ProductViewModel.decimal(sale.total, 2)}"), true)
            if (sale.status == cu.surpin.app.domain.model.SaleStatus.CANCELLED) line(context.getString(R.string.sale_cancelled), true)
            page?.let(document::finishPage)
            val folder = File(context.cacheDir, "invoices").apply { mkdirs() }
            val file = File(folder, "${UUID.randomUUID()}.pdf")
            file.outputStream().use(document::writeTo)
            return file
        } finally { document.close() }
    }
}
