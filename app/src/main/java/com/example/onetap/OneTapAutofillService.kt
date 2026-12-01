package com.example.onetap

import android.app.assist.AssistStructure
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews

/**
 * Minimal AutofillService demo showing how Android fills fields across apps
 * without AccessibilityService or Restricted Settings.
 */
class OneTapAutofillService : AutofillService() {

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess(null)
            return
        }

        val fields = mutableListOf<Pair<AutofillId, String>>()
        for (i in 0 until structure.windowNodeCount) {
            collectAutofillableFields(structure.getWindowNodeAt(i).rootViewNode, fields)
        }

        if (fields.isEmpty()) {
            callback.onSuccess(null)
            return
        }

        val datasetBuilder = Dataset.Builder()
        var hasField = false
        for ((id, hint) in fields) {
            val sampleValue = if (hint.contains("email", ignoreCase = true)) {
                "demo@onetap.local"
            } else {
                "OneTap Demo"
            }
            val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
                setTextViewText(android.R.id.text1, "OneTap Autofill: $sampleValue")
            }
            @Suppress("DEPRECATION")
            datasetBuilder.setValue(id, AutofillValue.forText(sampleValue), presentation)
            hasField = true
        }

        if (!hasField) {
            callback.onSuccess(null)
            return
        }

        val response = FillResponse.Builder()
            .addDataset(datasetBuilder.build())
            .build()
        callback.onSuccess(response)
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onSuccess()
    }

    private fun collectAutofillableFields(
        node: AssistStructure.ViewNode,
        out: MutableList<Pair<AutofillId, String>>
    ) {
        val id = node.autofillId
        if (id != null && node.autofillType == View.AUTOFILL_TYPE_TEXT && node.isEnabled) {
            val hints = node.autofillHints?.joinToString(",") ?: (node.hint ?: "")
            out.add(id to hints)
        }
        for (i in 0 until node.childCount) {
            collectAutofillableFields(node.getChildAt(i), out)
        }
    }
}
