package ir.daftarehesab.app.ui.customers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.result.contract.ActivityResultContract

/** A name and phone number chosen from the phone's contacts. */
data class PickedContact(val name: String, val phone: String)

/**
 * Opens the system contact picker showing one row per phone number. The system hands our app
 * temporary read access to the single row the person taps, so the app never needs the
 * READ_CONTACTS permission (it cannot read the rest of the address book).
 */
class PickPhoneContact : ActivityResultContract<Unit, Uri?>() {

    override fun createIntent(context: Context, input: Unit): Intent =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

object ContactReader {

    /** Reads name and number of the picked row, or returns null if it cannot be read. */
    fun read(context: Context, uri: Uri): PickedContact? {
        val columns = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        return try {
            context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getString(0)?.trim().orEmpty()
                val phone = cursor.getString(1)?.trim().orEmpty()
                if (name.isEmpty() && phone.isEmpty()) null else PickedContact(name, phone)
            }
        } catch (e: SecurityException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
