package ir.daftarehesab.app.ui.invoice

import androidx.compose.runtime.saveable.listSaver
import ir.daftarehesab.app.domain.LineDraft

/** Lets the typed invoice rows survive screen rotation and language changes. */
val LineDraftListSaver = listSaver<List<LineDraft>, String>(
    save = { drafts -> drafts.flatMap { listOf(it.key.toString(), it.name, it.quantity, it.unitPrice) } },
    restore = { flat -> flat.chunked(4).map { LineDraft(it[0].toLong(), it[1], it[2], it[3]) } },
)
