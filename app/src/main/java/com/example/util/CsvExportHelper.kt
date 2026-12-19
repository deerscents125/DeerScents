package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer

object CsvExportHelper {

    private fun esc(value: String?): String {
        val clean = (value ?: "").replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$clean\""
    }

    fun buildTransfersAndLedgerCsv(
        transfers: List<CoinTransfer>,
        purchases: List<CoinPurchaseRequest>,
        transactions: List<CoinTransaction>
    ): String = buildString {
        appendLine("record_type,id,date,from_or_user,to_or_title,amount_gross,fee,amount_net,coin_type,status,reference_or_note")
        transfers.forEach { t ->
            appendLine(
                listOf(
                    "TRANSFER",
                    t.id,
                    formatTimestamp(t.createdAt),
                    "${t.senderName} (${t.senderDeerId.ifBlank { t.senderUid }})",
                    "${t.recipientName} (${t.recipientDeerId.ifBlank { t.recipientUid }})",
                    t.amount.toString(),
                    t.feeAmount.toString(),
                    (if (t.netReceivedAmount > 0L) t.netReceivedAmount else t.amount).toString(),
                    t.coinType,
                    t.status,
                    t.note
                ).joinToString(",") { esc(it) }
            )
        }
        purchases.forEach { p ->
            appendLine(
                listOf(
                    "PURCHASE",
                    p.id,
                    formatTimestamp(p.createdAt),
                    p.userName,
                    "${p.packageTitle} (${p.provider} PKR ${p.amountPkr})",
                    p.coinsRequested.toString(),
                    "0",
                    p.coinsRequested.toString(),
                    "PURCHASED",
                    p.status,
                    p.providerReference ?: p.verificationNote
                ).joinToString(",") { esc(it) }
            )
        }
        transactions.forEach { tx ->
            appendLine(
                listOf(
                    "LEDGER",
                    tx.id,
                    formatTimestamp(tx.createdAt),
                    tx.source,
                    tx.title,
                    tx.amount.toString(),
                    "0",
                    tx.amount.toString(),
                    tx.coinType,
                    tx.txType,
                    tx.referenceId ?: ""
                ).joinToString(",") { esc(it) }
            )
        }
    }

    fun shareTextReport(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, subject))
        }
    }
}
