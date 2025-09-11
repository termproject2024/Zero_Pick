package com.example.project_g.application.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.project_g.network.AiAnalysisResult

class WasteApplicationViewModel : ViewModel() {
    
    private val _analysisResult = MutableLiveData<AiAnalysisResult?>()
    val analysisResult: LiveData<AiAnalysisResult?> = _analysisResult
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage
    
    fun setAnalysisResult(result: AiAnalysisResult?) {
        _analysisResult.value = result
    }
    
    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }
    
    fun setError(error: String?) {
        _errorMessage.value = error
    }
    
    fun clearAnalysisResult() {
        _analysisResult.value = null
        _errorMessage.value = null
    }
}