package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.StoreRepository
import com.example.data.StoreSettings
import com.example.data.toEnglishDigits
import java.io.FileOutputStream

object AndroidActions {

    // Hold active print WebView strongly until replaced so Android's async PrintManager finishes rendering.
    private var activePrintWebView: WebView? = null

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun copyText(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        StoreRepository.showToast("تم النسخ")
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val clean = phone.filter { it.isDigit() }
        val url = if (clean.isNotBlank()) {
            "https://wa.me/$clean?text=${Uri.encode(message)}"
        } else {
            "https://wa.me/?text=${Uri.encode(message)}"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            shareText(context, "إرسال عبر واتساب", message)
        }
    }

    fun openUrl(context: Context, url: String) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
        }.onFailure {
            StoreRepository.showToast("تعذر فتح الرابط")
        }
    }

    /**
     * Exact HTML/CSS printing via Android WebView + PrintManager.
     * Supports full RTL Arabic layout, merged table headers, colors, dotted borders, and page breaks.
     */
    fun printHtml(
        context: Context,
        jobName: String,
        html: String,
        printSettings: StoreSettings = StoreRepository.store.value.settings
    ) {
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (pm == null) {
                StoreRepository.showToast("خدمة الطباعة غير متوفرة على هذا الجهاز")
                return@post
            }
            runCatching {
                activePrintWebView?.destroy()
                val webView = WebView(context).apply {
                    settings.javaScriptEnabled = false
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.defaultTextEncodingName = "utf-8"
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val wv = view ?: return
                            runCatching {
                                val adapter = wv.createPrintDocumentAdapter(jobName)
                                val attrs = buildPrintAttributes(printSettings)
                                pm.print(jobName, adapter, attrs)
                            }.onFailure {
                                StoreRepository.showToast("تعذر بدء الطباعة")
                            }
                        }
                    }
                }
                activePrintWebView = webView
                webView.loadDataWithBaseURL(null, html.toEnglishDigits(), "text/html", "UTF-8", null)
            }.onFailure {
                StoreRepository.showToast("تعذر تجهيز مستند الطباعة")
            }
        }
    }

    private fun buildPrintAttributes(settings: StoreSettings): PrintAttributes {
        val isLandscape = settings.printPaper == "A4" && settings.printOrientation == "landscape"
        val mediaSize = when (settings.printPaper) {
            "A5" -> PrintAttributes.MediaSize.ISO_A5
            "80mm" -> PrintAttributes.MediaSize("ROLL_80MM", "80mm", 3150, 11811)
            "58mm" -> PrintAttributes.MediaSize("ROLL_58MM", "58mm", 2283, 11811)
            else -> if (isLandscape) PrintAttributes.MediaSize.ISO_A4.asLandscape() else PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        return PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
    }

    /**
     * Native Android PDF printing via PrintManager & PdfDocument (fallback for plain text reports).
     */
    fun printPlainReport(context: Context, title: String, lines: List<String>) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (pm == null) {
            shareText(context, title, (listOf(title) + lines).joinToString("\n"))
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            private var pdf: PdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$title.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                pdf = doc
                val pageWidth = 595
                val pageHeight = 842
                val margin = 40f
                val titlePaint = Paint().apply {
                    isAntiAlias = true
                    textSize = 18f
                    isFakeBoldText = true
                    textAlign = Paint.Align.RIGHT
                }
                val bodyPaint = Paint().apply {
                    isAntiAlias = true
                    textSize = 12f
                    textAlign = Paint.Align.RIGHT
                }
                val lineHeight = 20f
                var pageNum = 1
                var y = margin + 24f
                var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                var canvas = page.canvas
                canvas.drawText(title.toEnglishDigits(), pageWidth - margin, y, titlePaint)
                y += 30f
                for (line in lines) {
                    if (y > pageHeight - margin) {
                        doc.finishPage(page)
                        pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                        canvas = page.canvas
                        y = margin + 20f
                    }
                    canvas.drawText(line.toEnglishDigits().take(95), pageWidth - margin, y, bodyPaint)
                    y += lineHeight
                }
                doc.finishPage(page)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                    pdf = null
                }
            }
        }
        runCatching {
            pm.print(title, adapter, null)
        }.onFailure {
            shareText(context, title, (listOf(title) + lines).joinToString("\n"))
        }
    }
}
