package com.superpowercalculator.app.calculator

/**
 * Session-owned, main-thread-confined edit journal. Stores accepted drafts only:
 * no engine result, verification record, IME composition, or persistent data.
 * The two stacks together retain at most [MAX_RETAINED_DRAFTS] snapshots.
 */
internal class DraftEditJournal {
    private val past = ArrayDeque<ExpressionDraft>()
    private val future = ArrayDeque<ExpressionDraft>()

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    fun recordChange(previous: ExpressionDraft, next: ExpressionDraft) {
        if (previous.text == next.text) return
        future.clear()
        if (past.size == MAX_RETAINED_DRAFTS) past.removeFirst()
        past.addLast(previous)
    }

    fun undo(current: ExpressionDraft): ExpressionDraft? {
        if (past.isEmpty()) return null
        val target = past.removeLast()
        future.addLast(current)
        return target
    }

    fun redo(current: ExpressionDraft): ExpressionDraft? {
        if (future.isEmpty()) return null
        val target = future.removeLast()
        past.addLast(current)
        return target
    }

    fun clear() {
        past.clear()
        future.clear()
    }

    companion object {
        const val MAX_RETAINED_DRAFTS = 64
    }
}
