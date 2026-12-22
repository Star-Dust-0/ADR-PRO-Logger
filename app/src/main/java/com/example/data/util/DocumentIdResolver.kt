package com.example.data.util

/**
 * Picks the document a folder load must read.
 *
 * A date subfolder inside TESTS is handed over as a document URI built under the tree
 * (`content://.../tree/<TESTS>/document/<20_12_26>`). Its tree id is still the TESTS root, so the
 * document id is the one that points at the subfolder. A folder picked with OpenDocumentTree has no
 * document segment, and there the tree id is the folder itself.
 */
internal fun resolveTargetDocumentId(
    isDocumentUri: Boolean,
    documentId: () -> String,
    treeDocumentId: () -> String,
): String = if (isDocumentUri) documentId() else treeDocumentId()
