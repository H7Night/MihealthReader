package com.jhon.mihealthreader.ui

sealed interface ExtractionState {
    data object Idle : ExtractionState
    data class Running(val step: String) : ExtractionState
    data class Success(val newRecords: Int) : ExtractionState
    data class Error(val message: String) : ExtractionState
}
