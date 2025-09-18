package com.nicolapalmeri.nfc_np

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.tech.Ndef
import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nicolapalmeri.nfc_np.ui.theme.NFCNPTheme
import java.nio.charset.Charset
import java.util.Arrays

class MainActivity : ComponentActivity() {

    private var nfcAdapter: NfcAdapter? = null
    private val nfcContent = mutableStateOf("Avvicina un tag NFC")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        if (nfcAdapter == null) {
            nfcContent.value = "NFC non disponibile su questo dispositivo."
        }

        setContent {
            NFCNPTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NfcScreen(nfcContent.value)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (nfcAdapter != null) {
            nfcAdapter?.enableReaderMode(
                this,
                { tag ->
                    Log.d("NfcDebug", "Tag discovered: ${tag.id.toHexString()}")

                    val ndef = Ndef.get(tag)
                    if (ndef != null) {
                        try {
                            ndef.connect()
                            val ndefMessage = ndef.cachedNdefMessage
                            if (ndefMessage != null) {
                                runOnUiThread {
                                    nfcContent.value = readNdefMessage(ndefMessage)
                                }
                                Log.d("NfcDebug", "Text updated: ${nfcContent.value}")
                            } else {
                                Log.w("NfcDebug", "NDEF message is null.")
                                runOnUiThread {
                                    nfcContent.value = "Tag NFC letto, ma messaggio vuoto."
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("NfcDebug", "Error reading NDEF message", e)
                            runOnUiThread {
                                nfcContent.value = "Errore durante la lettura del tag."
                            }
                        } finally {
                            ndef.close()
                        }
                    } else {
                        Log.w("NfcDebug", "NDEF technology not supported by this tag.")
                        runOnUiThread {
                            nfcContent.value = "Tag non di tipo NDEF."
                        }
                    }
                },
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B,
                null
            )
        }
    }

    override fun onPause() {
        super.onPause()
        if (nfcAdapter != null) {
            nfcAdapter?.disableReaderMode(this)
        }
    }

    // Funzione helper per convertire l'ID del tag in una stringa esadecimale (utile per il debug)
    private fun ByteArray.toHexString() = joinToString("") { "%02x".format(it) }

    private fun readNdefMessage(msg: NdefMessage): String {
        val records = msg.records
        if (records.isNotEmpty()) {
            val record = records[0]
            if (record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                Arrays.equals(record.type, NdefRecord.RTD_TEXT)) {

                val payload = record.payload
                val textEncoding = if ((payload[0].toInt() and 0x80) == 0) "UTF-8" else "UTF-16"
                val languageCodeLength = payload[0].toInt() and 0x3F
                val nfcText = String(payload, languageCodeLength + 1, payload.size - languageCodeLength - 1, Charset.forName(textEncoding))

                return "Il contenuto dell'NFC è il seguente: \n$nfcText"
            }
        }
        return "Contenuto non supportato"
    }
}

@Composable
fun NfcScreen(name: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logoappnfc),
            contentDescription = "Logo App",
            modifier = Modifier.size(500.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.headlineLarge
        )


    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    NFCNPTheme {
        NfcScreen("Avvicina un tag NFC")
    }
}