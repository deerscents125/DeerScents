package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.CartItem

object WhatsAppHelper {
    const val OFFICIAL_CATALOG_URL = "https://wa.me/c/923153858444"
    private const val OFFICIAL_CHAT_BASE = "https://wa.me/923153858444"

    fun openOfficialCatalog(context: Context) {
        launchUri(context, Uri.parse(OFFICIAL_CATALOG_URL))
    }

    fun openProductInquiry(
        context: Context,
        productName: String,
        bottleSize: String,
        pricePkr: Long?
    ) {
        val priceInfo = if (pricePkr != null && pricePkr > 0L) {
            "Listed Price: PKR $pricePkr"
        } else {
            "Please share current PKR price and availability"
        }
        val msg = "Assalam-o-Alaikum DEER SCENTS! I would like to inquire/order:\n" +
            "• Fragrance: $productName ($bottleSize)\n" +
            "• $priceInfo"
        val uri = Uri.parse("$OFFICIAL_CHAT_BASE?text=${Uri.encode(msg)}")
        launchUri(context, uri)
    }

    fun openOrderAssistance(
        context: Context,
        items: List<CartItem>,
        totalPkr: Long,
        customerName: String,
        shippingAddress: String
    ) {
        val listText = items.joinToString("\n") {
            "- ${it.productName} (${it.bottleSize}) x${it.quantity} = PKR ${it.pricePkr * it.quantity}"
        }
        val msg = "Assalam-o-Alaikum DEER SCENTS! I need WhatsApp order assistance:\n" +
            "$listText\nTotal: PKR $totalPkr\n" +
            (if (customerName.isNotBlank()) "Name: $customerName\n" else "") +
            (if (shippingAddress.isNotBlank()) "Address: $shippingAddress" else "")
        val uri = Uri.parse("$OFFICIAL_CHAT_BASE?text=${Uri.encode(msg)}")
        launchUri(context, uri)
    }

    fun openSupport(context: Context) {
        val msg = "Assalam-o-Alaikum DEER SCENTS Support! I need assistance with my account / order."
        val uri = Uri.parse("$OFFICIAL_CHAT_BASE?text=${Uri.encode(msg)}")
        launchUri(context, uri)
    }

    private fun launchUri(context: Context, uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Unable to open WhatsApp link. Visit wa.me/c/923153858444",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
