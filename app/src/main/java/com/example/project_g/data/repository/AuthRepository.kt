package com.example.project_g.data.repository // 실제 파일 위치에 맞게 수정하세요

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.example.project_g.data.model.AuthResult // AuthResult.kt의 패키지 경로 확인
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class AuthRepository {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    suspend fun loginUser(email: String, password: String): AuthResult {
        return withContext(Dispatchers.IO) {
            try {
                val authResultFirebase = firebaseAuth.signInWithEmailAndPassword(email, password).await()
                val user: FirebaseUser? = authResultFirebase.user
                if (user != null) {
                    AuthResult(success = true, userId = user.uid)
                } else {
                    AuthResult(success = false, message = "로그인 실패: 사용자 정보를 가져올 수 없습니다.")
                }
            } catch (e: Exception) {
                // 실제 앱에서는 좀 더 구체적인 예외 처리가 필요할 수 있습니다.
                // (예: FirebaseAuthInvalidUserException, FirebaseAuthInvalidCredentialsException)
                AuthResult(success = false, message = "아이디 또는 비밀번호가 일치하지 않습니다.")
            }
        }
    }

    fun getCurrentUser(): FirebaseUser? {
        return firebaseAuth.currentUser
    }

    fun logoutUser() {
        firebaseAuth.signOut()
    }

    // suspend fun signupUser(email: String, password: String): AuthResult { ... } // 회원가입 함수도 유사하게 구현 가능
}
