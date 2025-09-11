package com.example.project_g.auth.viewmodel // 실제 파일 위치에 맞게 수정하세요

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project_g.data.model.AuthResult // AuthResult.kt의 패키지 경로 확인
import com.example.project_g.data.repository.AuthRepository // AuthRepository.kt의 패키지 경로 확인
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    // 실제 앱에서는 Hilt나 Koin과 같은 의존성 주입 라이브러리를 사용하는 것이 좋습니다.
    private val authRepository = AuthRepository()

    private val _loginResult = MutableLiveData<AuthResult>()
    val loginResult: LiveData<AuthResult> = _loginResult

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    fun loginUser(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginResult.value = AuthResult(success = false, message = "아이디와 비밀번호를 모두 입력해주세요.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _loginResult.value = AuthResult(success = false, message = "올바른 이메일 형식이 아닙니다.")
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            val result = authRepository.loginUser(email, password)
            _loginResult.value = result // UI 스레드에서 LiveData 값 변경
            _isLoading.value = false
        }
    }
}
