package ir.daftarehesab.app.ui.invoice

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.image.LogoStore
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.export.InvoiceDocument
import ir.daftarehesab.app.export.InvoiceDocumentBuilder
import ir.daftarehesab.app.export.InvoiceExporter
import ir.daftarehesab.app.export.InvoiceRenderer
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

private class LoadedInvoice(val number: Int, val document: InvoiceDocument, val preview: Bitmap)

/**
 * Shows the invoice exactly as it will be sent (an A5 page) and shares it as an image or a PDF
 * through the system share sheet (WhatsApp, Telegram, messages, ...).
 */
@Composable
fun InvoicePreviewScreen(
    invoices: InvoiceRepository,
    ledger: LedgerRepository,
    customerId: Long,
    invoiceId: Long,
    businessName: String,
    businessPhone: String,
    language: AppLanguage,
    showBadge: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf<LoadedInvoice?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var shareFailed by remember { mutableStateOf(false) }

    LaunchedEffect(invoiceId, businessName, businessPhone, language) {
        failed = false
        try {
            val data = invoices.getInvoice(invoiceId)
            if (data == null) {
                failed = true
                return@LaunchedEffect
            }
            val customerName = ledger.getCustomer(customerId)?.name.orEmpty()
            loaded = withContext(Dispatchers.Default) {
                val logo = LogoStore.load(context)
                val document = InvoiceDocumentBuilder.build(context, data, customerName, businessName, businessPhone, logo, language, showBadge)
                LoadedInvoice(data.invoice.number, document, InvoiceRenderer(context, document).renderPng(PREVIEW_SCALE))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        } catch (e: OutOfMemoryError) {
            failed = true
        }
    }

    fun share(kind: InvoiceExporter.Kind) {
        val current = loaded ?: return
        if (busy) return
        busy = true
        shareFailed = false
        val title = context.getString(R.string.invoice_share_title)
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { InvoiceExporter.export(context, current.document, kind, current.number) }
                shareFailed = file == null || !InvoiceExporter.share(context, file, kind, title)
            } finally {
                busy = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(16.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.invoice_preview_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            val current = loaded
            when {
                failed -> Text(stringResource(R.string.invoice_render_failed), style = MaterialTheme.typography.bodyLarge, color = DaftarTheme.extra.debt)
                current == null -> Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.invoice_rendering), style = MaterialTheme.typography.bodyLarge)
                }
                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = androidx.compose.ui.graphics.Color.White,
                        border = BorderStroke(1.dp, DaftarTheme.extra.divider),
                        shadowElevation = 2.dp,
                    ) {
                        Image(
                            bitmap = current.preview.asImageBitmap(),
                            contentDescription = stringResource(R.string.invoice_preview_cd),
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.FillWidth,
                        )
                    }
                    Button(
                        onClick = { share(InvoiceExporter.Kind.PNG) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    ) { Text(stringResource(R.string.action_share_image), style = MaterialTheme.typography.labelLarge) }
                    Button(
                        onClick = { share(InvoiceExporter.Kind.PDF) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    ) { Text(stringResource(R.string.action_share_pdf), style = MaterialTheme.typography.labelLarge) }
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.action_back), style = MaterialTheme.typography.labelLarge) }
                    if (shareFailed) {
                        Text(stringResource(R.string.invoice_share_failed), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt)
                    }
                }
            }
        }
    }
}

/** The on-screen preview is drawn smaller than the exported image (which uses scale 3) to save memory. */
private const val PREVIEW_SCALE = 2f
