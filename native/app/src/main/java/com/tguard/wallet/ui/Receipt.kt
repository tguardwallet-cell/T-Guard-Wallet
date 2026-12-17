package com.tguard.wallet.ui

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.tguard.wallet.R
import com.tguard.wallet.core.Tron
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Renders a transaction as a branded receipt image and opens the Android share sheet. Shows only this transaction, never balances. */
object Receipt {
    private const val W = 1080
    private const val PAD = 64f          // outer margin
    private const val IN = 56f           // inner card padding

    private val BG1 = Color.parseColor("#070B14"); private val BG2 = Color.parseColor("#0B1A2E")
    private val CARD = Color.parseColor("#0F172A"); private val EMERALD = Color.parseColor("#10B981")
    private val EMERALD_SOFT = Color.parseColor("#6EE7B7"); private val GOLD = Color.parseColor("#FBBF24")
    private val TEXT = Color.parseColor("#F1F5F9"); private val MUTED = Color.parseColor("#94A3B8"); private val DANGER = Color.parseColor("#F87171")

    fun share(ctx: Context, x: Tron.Tx) {
        val bmp = render(ctx, x)
        val dir = File(ctx.cacheDir, "receipts").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val f = File(dir, "T-Guard-receipt-${x.id.take(8)}.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".receipts", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, t("rc_share")))
    }

    private fun paint(size: Float, color: Int, bold: Boolean = false, mono: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color
        typeface = if (mono) Typeface.MONOSPACE else Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun layout(text: String, p: TextPaint, width: Int, align: Layout.Alignment, dir: TextDirectionHeuristic = TextDirectionHeuristics.FIRSTSTRONG_LTR): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, p, width).setAlignment(align).setTextDirection(dir).setLineSpacing(0f, 1.15f).setIncludePad(false).build()

    fun render(ctx: Context, x: Tron.Tx): Bitmap {
        val rtl = I18n.rtl
        val cardW = (W - 2 * PAD).toInt(); val textW = (cardW - 2 * IN).toInt()
        val center = Layout.Alignment.ALIGN_CENTER
        val labelDir = if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
        // values (addresses, numbers) are LTR text placed on the reading-start side
        val valueAlign = if (rtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL

        val ok = x.ok
        val title = layout("T-Guard Wallet", paint(54f, TEXT, bold = true), textW, center)
        val sub = layout(t("rc_title"), paint(34f, EMERALD_SOFT), textW, center)
        val dirText = layout((if (x.incoming) t("received") else t("sent")) + " " + x.token, paint(40f, MUTED, bold = true), textW, center)
        val amount = layout((if (x.incoming) "+" else "−") + x.amount.stripTrailingZeros().toPlainString() + " " + x.token,
            paint(92f, if (!ok) DANGER else if (x.incoming) EMERALD else TEXT, bold = true), textW, center, TextDirectionHeuristics.LTR)
        val status = (if (ok) "✓  " + t("success") else "✕  " + t("failed"))
        val statusP = paint(36f, if (ok) EMERALD_SOFT else DANGER, bold = true)

        val rows = ArrayList<Pair<StaticLayout, StaticLayout>>()
        fun row(label: String, value: String, mono: Boolean = false, color: Int = TEXT) {
            rows += layout(label, paint(32f, MUTED), textW, Layout.Alignment.ALIGN_NORMAL, labelDir) to
                    layout(value, paint(if (mono) 34f else 40f, color, bold = !mono, mono = mono), textW, valueAlign, TextDirectionHeuristics.LTR)
        }
        row(t("date"), SimpleDateFormat("yyyy-MM-dd  HH:mm", Locale.US).format(Date(x.ts)))
        row(t("network"), if (x.token == "TRX") "TRON" else "TRON (TRC20)")
        row(t("from"), x.from, mono = true)
        row(t("to"), x.to, mono = true)
        x.feeTrx?.takeIf { it.signum() > 0 }?.let { row(t("network_fee"), it.stripTrailingZeros().toPlainString() + " TRX") }
        row(t("res_txid"), x.id, mono = true, color = EMERALD_SOFT)
        val verify = layout(t("rc_verify"), paint(30f, MUTED), textW, center)
        val footer = layout(t("rc_footer"), paint(30f, GOLD, bold = true), textW, center)

        val logo = 150f; val qr = 260f; val gap = 34f
        var h = IN + logo + 26f + title.height + 8f + sub.height + gap + 70f + gap + dirText.height + 6f + amount.height + gap + 4f + gap
        rows.forEach { (l, v) -> h += l.height + 8f + v.height + 30f }
        h += gap + qr + 16f + verify.height + IN
        val total = (PAD + h + 24f + footer.height + PAD).toInt()

        val bmp = Bitmap.createBitmap(W, total, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // background: deep navy with emerald and gold glows
        c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, W.toFloat(), total.toFloat(), BG1, BG2, Shader.TileMode.CLAMP) })
        c.drawCircle(0f, 0f, 700f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(0f, 0f, 700f, Color.argb(70, 16, 185, 129), Color.TRANSPARENT, Shader.TileMode.CLAMP) })
        c.drawCircle(W.toFloat(), total.toFloat(), 800f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(W.toFloat(), total.toFloat(), 800f, Color.argb(60, 251, 191, 36), Color.TRANSPARENT, Shader.TileMode.CLAMP) })

        // card with a gold-to-emerald border
        val card = RectF(PAD, PAD, W - PAD, PAD + h)
        c.drawRoundRect(card, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CARD; alpha = 235 })
        c.drawRoundRect(card, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f
            shader = LinearGradient(card.left, card.top, card.right, card.bottom, Color.argb(200, 251, 191, 36), Color.argb(200, 16, 185, 129), Shader.TileMode.CLAMP)
        })

        var y = PAD + IN
        val tx = PAD + IN
        // logo (launcher artwork)
        val lr = RectF(W / 2f - logo / 2, y, W / 2f + logo / 2, y + logo)
        c.save()
        c.clipPath(Path().apply { addRoundRect(lr, logo / 4.2f, logo / 4.2f, Path.Direction.CW) })
        BitmapFactory.decodeResource(ctx.resources, R.mipmap.ic_launcher_background)?.let { c.drawBitmap(it, null, lr, Paint(Paint.FILTER_BITMAP_FLAG)); it.recycle() }
        BitmapFactory.decodeResource(ctx.resources, R.mipmap.ic_launcher_foreground)?.let {
            val s = logo * 1.45f; c.drawBitmap(it, null, RectF(W / 2f - s / 2, lr.centerY() - s / 2, W / 2f + s / 2, lr.centerY() + s / 2), Paint(Paint.FILTER_BITMAP_FLAG)); it.recycle()
        }
        c.restore()
        y += logo + 26f
        fun draw(l: StaticLayout) { c.save(); c.translate(tx, y); l.draw(c); c.restore(); y += l.height }
        draw(title); y += 8f; draw(sub); y += gap

        // status pill
        val sw = statusP.measureText(status) + 72f
        val pill = RectF(W / 2f - sw / 2, y, W / 2f + sw / 2, y + 70f)
        c.drawRoundRect(pill, 35f, 35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (ok) EMERALD else DANGER; alpha = 40 })
        c.drawRoundRect(pill, 35f, 35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = if (ok) EMERALD else DANGER })
        statusP.textAlign = Paint.Align.CENTER
        c.drawText(status, W / 2f, pill.centerY() - (statusP.descent() + statusP.ascent()) / 2, statusP)
        y += 70f + gap

        draw(dirText); y += 6f; draw(amount); y += gap
        // gold divider
        c.drawRect(tx, y, W - tx, y + 4f, Paint().apply { shader = LinearGradient(tx, 0f, W - tx, 0f, intArrayOf(Color.TRANSPARENT, GOLD, Color.TRANSPARENT), null, Shader.TileMode.CLAMP) })
        y += 4f + gap

        rows.forEach { (l, v) -> draw(l); y += 8f; draw(v); y += 30f }
        y += gap

        // QR to verify on Tronscan
        val q = QRCodeWriter().encode("https://tronscan.org/#/transaction/${x.id}", BarcodeFormat.QR_CODE, 220, 220, mapOf(EncodeHintType.MARGIN to 0))
        val qrBox = RectF(W / 2f - qr / 2, y, W / 2f + qr / 2, y + qr)
        c.drawRoundRect(qrBox, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val cell = 220f / q.width; val off = (qr - 220f) / 2
        val dark = Paint().apply { color = BG1 }
        for (ix in 0 until q.width) for (iy in 0 until q.height) if (q[ix, iy])
            c.drawRect(qrBox.left + off + ix * cell, qrBox.top + off + iy * cell, qrBox.left + off + (ix + 1) * cell, qrBox.top + off + (iy + 1) * cell, dark)
        y += qr + 16f
        draw(verify)

        y = PAD + h + 24f
        draw(footer)
        return bmp
    }
}
