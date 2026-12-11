package com.example.report

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.OutputStream

/**
 * Robolectric tidak punya mesin PDF native (PdfDocument asli langsung "closed"), jadi ini tiruan yang
 * meniru kontrak aslinya: hanya satu halaman terbuka, dan kanvas halaman yang sudah di-finishPage menjadi null.
 * Setiap halaman digambar di Bitmap sungguhan sehingga bisa dipakai untuk tangkapan layar.
 */
@Implements(PdfDocument::class)
class ShadowPdfDocumentFake {
    private var open: PdfDocument.Page? = null
    private var closed = false
    val bitmaps = mutableListOf<Bitmap>()

    @Implementation fun __constructor__() { all += this }

    @Implementation fun startPage(info: PdfDocument.PageInfo): PdfDocument.Page {
        check(!closed) { "document is closed!" }
        check(open == null) { "Current page not finished!" }
        val bmp = Bitmap.createBitmap(info.pageWidth * 2, info.pageHeight * 2, Bitmap.Config.ARGB_8888)
        bitmaps += bmp
        val canvas = Canvas(bmp).also { it.scale(2f, 2f); it.drawColor(android.graphics.Color.WHITE) }
        val ctor = PdfDocument.Page::class.java.declaredConstructors
            .first { c -> c.parameterTypes.contentEquals(arrayOf(Canvas::class.java, PdfDocument.PageInfo::class.java)) }
            .apply { isAccessible = true }
        val page = ctor.newInstance(canvas, info) as PdfDocument.Page
        open = page
        return page
    }

    @Implementation fun finishPage(page: PdfDocument.Page) {
        check(page === open) { "invalid page" }
        val f = PdfDocument.Page::class.java.declaredFields.first { it.type == Canvas::class.java }.apply { isAccessible = true }
        f.set(page, null) // seperti PdfDocument asli
        open = null
    }

    @Implementation fun writeTo(out: OutputStream) {
        check(open == null) { "Current page not finished!" }
        out.write("%PDF-FAKE\n".toByteArray())
        bitmaps.forEach { out.write("/Type /Page\n".toByteArray()) }
    }

    @Implementation fun close() { closed = true }

    companion object { val all = mutableListOf<ShadowPdfDocumentFake>() }
}
