package com.alirahimi.flashcard.core.domain.datasource

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.model.ReviewLog

interface ReviewLogLocalDataSource {
    suspend fun insertReviewLog(log: ReviewLog): EmptyResult<DataError.Local>
    suspend fun getAllReviewLogs(): Result<List<ReviewLog>, DataError.Local>
    suspend fun getReviewLogsSince(sinceEpochMs: Long): Result<List<ReviewLog>, DataError.Local>
}
