package com.example.project_g.data.model // 또는 com.example.project_g.auth.model

data class AuthResult(val success: Boolean,
                      val message: String? = null,
                      val userId: String? = null // 성공 시 사용자 ID를 전달할 수 있음
)
