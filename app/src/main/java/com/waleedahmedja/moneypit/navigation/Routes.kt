package com.waleedahmedja.moneypit.navigation

/** Routes outside the bottom bar. Full-screen screens hide the bottom bar. */
object Routes {
    const val TRANSACTION_FORM = "transaction_form"
    const val ARG_TRANSACTION_ID = "transactionId"
    const val TRANSACTION_FORM_PATTERN = "$TRANSACTION_FORM?$ARG_TRANSACTION_ID={$ARG_TRANSACTION_ID}"

    const val CATEGORIES = "categories"
    const val CHARITY = "charity"
    const val ABOUT = "about"

    const val ARG_DOCUMENT = "document"
    const val LEGAL_PATTERN = "legal/{$ARG_DOCUMENT}"
    fun legal(documentId: String): String = "legal/$documentId"

    /** No id = new transaction; with an id = edit that transaction. */
    fun transactionForm(id: String? = null): String =
        if (id == null) TRANSACTION_FORM else "$TRANSACTION_FORM?$ARG_TRANSACTION_ID=$id"
}
