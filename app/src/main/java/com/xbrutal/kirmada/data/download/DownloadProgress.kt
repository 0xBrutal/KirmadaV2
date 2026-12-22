package com.xbrutal.kirmada.data.download

import com.xbrutal.core.Download.DownloadState
import com.xbrutal.kirmada.data.db.DownloadChapterEntity

data class QueueProgress(
    val sessionId: Long?,
    val chapters: List<DownloadChapterEntity>,
    val overall: Float,
    val completedCount: Int,
    val activeCount: Int,
    val queuedCount: Int,
    val pausedCount: Int,
    val failedCount: Int,
    val totalPages: Int,
    val donePages: Int,
    val activeChapter: DownloadChapterEntity?
) {
    val totalChapters: Int get() = chapters.size
    val hasRunnable: Boolean get() = activeCount > 0 || queuedCount > 0
    val isEmpty: Boolean get() = chapters.isEmpty()
}

object DownloadProgress {
    private val runnableStates = setOf(
        DownloadState.QUEUED.name,
        DownloadState.RESOLVING.name,
        DownloadState.DOWNLOADING.name
    )

    fun isRunnable(state: String): Boolean = state in runnableStates

    fun currentSession(chapters: List<DownloadChapterEntity>): Long? {
        val activeSession = chapters
            .filter { it.state in runnableStates || it.state == DownloadState.PAUSED.name }
            .maxOfOrNull { it.sessionId }
        if (activeSession != null && activeSession > 0L) return activeSession

        // With nothing running or paused, show the latest batch. Older failed
        // batches do not replace a newer completed one; they can be retried
        // from the manga's details page.
        return chapters.maxOfOrNull { it.sessionId }?.takeIf { it > 0L }
    }

    fun compute(chapters: List<DownloadChapterEntity>, sessionId: Long? = currentSession(chapters)): QueueProgress {
        val session = if (sessionId == null) emptyList() else chapters.filter { it.sessionId == sessionId }
        if (session.isEmpty()) {
            return QueueProgress(sessionId, emptyList(), 0f, 0, 0, 0, 0, 0, 0, 0, null)
        }

        var work = 0f
        var completed = 0
        var active = 0
        var queued = 0
        var paused = 0
        var failed = 0
        var totalPages = 0
        var donePages = 0
        var activeChapter: DownloadChapterEntity? = null

        for (chapter in session) {
            totalPages += chapter.pagesTotal
            donePages += chapter.pagesDone
            when (chapter.state) {
                DownloadState.COMPLETED.name -> {
                    completed++
                    work += 1f
                }
                DownloadState.RESOLVING.name, DownloadState.DOWNLOADING.name -> {
                    active++
                    if (activeChapter == null) activeChapter = chapter
                    work += pageFraction(chapter)
                }
                DownloadState.PAUSED.name -> {
                    paused++
                    work += pageFraction(chapter)
                }
                DownloadState.QUEUED.name -> {
                    queued++
                    // A retried chapter keeps its already-committed pages, so
                    // preserve its page contribution to keep overall progress
                    // from jumping backwards while it waits in the queue.
                    work += pageFraction(chapter)
                }
                DownloadState.FAILED.name, DownloadState.NEEDS_VERIFICATION.name -> {
                    failed++
                    work += pageFraction(chapter)
                }
            }
        }

        return QueueProgress(
            sessionId = sessionId,
            chapters = session,
            overall = (work / session.size).coerceIn(0f, 1f),
            completedCount = completed,
            activeCount = active,
            queuedCount = queued,
            pausedCount = paused,
            failedCount = failed,
            totalPages = totalPages,
            donePages = donePages,
            activeChapter = activeChapter
        )
    }

    private fun pageFraction(chapter: DownloadChapterEntity): Float {
        if (chapter.pagesTotal <= 0) return 0f
        return (chapter.pagesDone.toFloat() / chapter.pagesTotal.toFloat()).coerceIn(0f, 1f)
    }
}
