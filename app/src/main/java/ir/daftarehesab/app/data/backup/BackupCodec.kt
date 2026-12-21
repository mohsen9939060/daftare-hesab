package ir.daftarehesab.app.data.backup

import ir.daftarehesab.app.core.format.MoneyParser
import ir.daftarehesab.app.core.json.JsonException
import ir.daftarehesab.app.core.json.MiniJson

/**
 * Turns [BackupData] into the text of a backup file and back. [decode] checks EVERYTHING before the
 * database is touched: structure, value ranges, and that every link points to a row that exists.
 * A file that fails any check is refused as a whole, so a restore can never leave half-broken data.
 */
object BackupCodec {

    const val FORMAT = "daftare-hesab-backup"
    const val FORMAT_VERSION = 1
    /** Larger files are refused before reading (the logo is at most a few hundred KB). */
    const val MAX_FILE_BYTES = 40L * 1024 * 1024
    private const val MAX_LOGO_BASE64 = 3_000_000
    private const val MAX_SETTING_LENGTH = 2_000
    private const val MAX_NAME = 80
    private const val MAX_NOTE = 500
    private const val MAX_PHONE = 40
    private const val MAX_UNIT_PRICE = 999_999_999_999L
    private const val MAX_QUANTITY = 99_999L
    /** Far wider than the supported Jalali years 1300..1700, only to reject absurd numbers. */
    private val DAY_RANGE = -40_000L..200_000L
    private val TYPES = setOf("PURCHASE", "PAYMENT")
    private val METHODS = setOf("CASH", "CARD", "CHEQUE")

    // ---------------------------------------------------------------- encode

    fun encode(data: BackupData): String {
        val root = linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "formatVersion" to FORMAT_VERSION,
            "createdAt" to data.createdAtMillis,
            "appVersion" to data.appVersion,
            "customers" to data.customers.map {
                mapOf("id" to it.id, "name" to it.name, "phone" to it.phone, "note" to it.note,
                    "createdAt" to it.createdAt, "promiseDay" to it.promiseDateEpochDay)
            },
            "transactions" to data.transactions.map {
                mapOf("id" to it.id, "customerId" to it.customerId, "type" to it.type, "amount" to it.amount,
                    "day" to it.dateEpochDay, "method" to it.paymentMethod, "note" to it.note, "createdAt" to it.createdAt)
            },
            "invoices" to data.invoices.map {
                mapOf("id" to it.id, "customerId" to it.customerId, "number" to it.number, "day" to it.dateEpochDay,
                    "discount" to it.discount, "note" to it.note, "transactionId" to it.transactionId, "createdAt" to it.createdAt)
            },
            "invoiceItems" to data.invoiceItems.map {
                mapOf("id" to it.id, "invoiceId" to it.invoiceId, "position" to it.position, "name" to it.name,
                    "quantity" to it.quantity, "unitPrice" to it.unitPrice)
            },
            "savedItems" to data.savedItems.map { mapOf("id" to it.id, "name" to it.name, "unitPrice" to it.unitPrice) },
            "settings" to data.settings,
            "logoPng" to data.logoPngBase64,
        )
        return MiniJson.write(root)
    }

    // ---------------------------------------------------------------- decode

    fun decode(text: String): BackupData {
        val root = try {
            MiniJson.parse(text)
        } catch (e: JsonException) {
            throw BackupException(BackupProblem.NOT_A_BACKUP, e.message ?: "not JSON")
        }
        val obj = root as? Map<*, *> ?: throw BackupException(BackupProblem.NOT_A_BACKUP, "root is not an object")
        if (obj["format"] != FORMAT) throw BackupException(BackupProblem.NOT_A_BACKUP, "format marker missing")
        val version = (obj["formatVersion"] as? Long) ?: throw bad("formatVersion")
        if (version > FORMAT_VERSION) throw BackupException(BackupProblem.TOO_NEW, "format $version")
        if (version < 1) throw bad("formatVersion")

        val customers = rows(obj, "customers").map { r ->
            BackupCustomer(
                id = id(r, "id"),
                name = text(r, "name", MAX_NAME, required = true)!!,
                phone = text(r, "phone", MAX_PHONE),
                note = text(r, "note", MAX_NOTE),
                createdAt = long(r, "createdAt", 0L..Long.MAX_VALUE),
                promiseDateEpochDay = optLong(r, "promiseDay", DAY_RANGE),
            )
        }
        val customerIds = unique(customers.map { it.id }, "customers")

        val transactions = rows(obj, "transactions").map { r ->
            BackupTransaction(
                id = id(r, "id"),
                customerId = id(r, "customerId"),
                type = oneOf(r, "type", TYPES),
                amount = long(r, "amount", 1L..MoneyParser.MAX_AMOUNT),
                dateEpochDay = long(r, "day", DAY_RANGE),
                paymentMethod = optOneOf(r, "method", METHODS),
                note = text(r, "note", MAX_NOTE),
                createdAt = long(r, "createdAt", 0L..Long.MAX_VALUE),
            )
        }
        val transactionIds = unique(transactions.map { it.id }, "transactions")
        if (transactions.any { it.customerId !in customerIds }) throw bad("a transaction points to a missing customer")

        val invoices = rows(obj, "invoices").map { r ->
            BackupInvoice(
                id = id(r, "id"),
                customerId = id(r, "customerId"),
                number = long(r, "number", 1L..Int.MAX_VALUE.toLong()).toInt(),
                dateEpochDay = long(r, "day", DAY_RANGE),
                discount = long(r, "discount", 0L..MoneyParser.MAX_AMOUNT),
                note = text(r, "note", MAX_NOTE),
                transactionId = optLong(r, "transactionId", 1L..Long.MAX_VALUE),
                createdAt = long(r, "createdAt", 0L..Long.MAX_VALUE),
            )
        }
        val invoiceIds = unique(invoices.map { it.id }, "invoices")
        unique(invoices.map { it.number.toLong() }, "invoice numbers")
        if (invoices.any { it.customerId !in customerIds }) throw bad("an invoice points to a missing customer")
        if (invoices.any { it.transactionId != null && it.transactionId !in transactionIds }) {
            throw bad("an invoice points to a missing purchase")
        }

        val items = rows(obj, "invoiceItems").map { r ->
            BackupInvoiceItem(
                id = id(r, "id"),
                invoiceId = id(r, "invoiceId"),
                position = long(r, "position", 0L..Int.MAX_VALUE.toLong()).toInt(),
                name = text(r, "name", MAX_NAME, required = true)!!,
                quantity = long(r, "quantity", 1L..MAX_QUANTITY),
                unitPrice = long(r, "unitPrice", 0L..MAX_UNIT_PRICE),
            )
        }
        unique(items.map { it.id }, "invoice items")
        if (items.any { it.invoiceId !in invoiceIds }) throw bad("an invoice item points to a missing invoice")

        val saved = rows(obj, "savedItems").map { r ->
            BackupSavedItem(
                id = id(r, "id"),
                name = text(r, "name", MAX_NAME, required = true)!!,
                unitPrice = long(r, "unitPrice", 0L..MAX_UNIT_PRICE),
            )
        }
        unique(saved.map { it.id }, "saved items")
        if (saved.map { it.name }.toSet().size != saved.size) throw bad("two saved items share a name")

        val settings = linkedMapOf<String, String>()
        (obj["settings"] as? Map<*, *>)?.forEach { (k, v) ->
            if (k is String && v is String && v.length <= MAX_SETTING_LENGTH) settings[k] = v
        }
        val logo = obj["logoPng"] as? String
        if (logo != null && logo.length > MAX_LOGO_BASE64) throw BackupException(BackupProblem.TOO_BIG, "logo")

        return BackupData(
            createdAtMillis = (obj["createdAt"] as? Long) ?: 0L,
            appVersion = (obj["appVersion"] as? String).orEmpty().take(30),
            customers = customers, transactions = transactions, invoices = invoices,
            invoiceItems = items, savedItems = saved, settings = settings, logoPngBase64 = logo,
        )
    }

    // ---------------------------------------------------------------- helpers

    private fun bad(what: String) = BackupException(BackupProblem.DAMAGED, what)

    private fun rows(obj: Map<*, *>, key: String): List<Map<*, *>> {
        val list = obj[key] as? List<*> ?: throw bad("missing list '$key'")
        return list.map { it as? Map<*, *> ?: throw bad("a row of '$key' is not an object") }
    }

    private fun long(r: Map<*, *>, key: String, range: LongRange): Long {
        val v = r[key] as? Long ?: throw bad("'$key' is not a whole number")
        if (v !in range) throw bad("'$key' is out of range")
        return v
    }

    private fun optLong(r: Map<*, *>, key: String, range: LongRange): Long? =
        if (r[key] == null) null else long(r, key, range)

    private fun id(r: Map<*, *>, key: String): Long = long(r, key, 1L..Long.MAX_VALUE)

    private fun text(r: Map<*, *>, key: String, max: Int, required: Boolean = false): String? {
        val v = r[key]
        if (v == null) {
            if (required) throw bad("'$key' is missing")
            return null
        }
        if (v !is String) throw bad("'$key' is not text")
        if (v.length > max) throw bad("'$key' is too long")
        if (required && v.isBlank()) throw bad("'$key' is empty")
        return v
    }

    private fun oneOf(r: Map<*, *>, key: String, allowed: Set<String>): String {
        val v = r[key] as? String ?: throw bad("'$key' is missing")
        if (v !in allowed) throw bad("'$key' has an unknown value")
        return v
    }

    private fun optOneOf(r: Map<*, *>, key: String, allowed: Set<String>): String? =
        if (r[key] == null) null else oneOf(r, key, allowed)

    private fun unique(values: List<Long>, what: String): Set<Long> {
        val set = values.toSet()
        if (set.size != values.size) throw bad("duplicate in $what")
        return set
    }
}
