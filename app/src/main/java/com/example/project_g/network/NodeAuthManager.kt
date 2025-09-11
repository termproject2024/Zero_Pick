package com.example.project_g.network

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NodeAuthManager(private val context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("node_auth_prefs", Context.MODE_PRIVATE)
    private val nodeApiService = NodeNetworkModule.nodeApiService
    private val firebaseAuth = FirebaseAuth.getInstance()
    
    companion object {
        private const val KEY_NODE_USER_ID = "node_user_id"
        private const val KEY_NODE_USERNAME = "node_username"
        private const val KEY_NODE_ROLE = "node_role"
        private const val KEY_FIREBASE_UID = "firebase_uid"
    }
    
    // 현재 Node 서버 사용자 정보
    private var currentNodeUser: NodeUser? = null
    
    // Firebase UID로 Node 서버 사용자 정보 가져오기
    suspend fun getNodeUserByFirebaseUid(firebaseUid: String): Result<NodeUser> {
        return withContext(Dispatchers.IO) {
            try {
                // Firebase UID를 user_id_string으로 사용하여 Node 서버에서 사용자 조회
                val response = nodeApiService.login(
                    NodeLoginRequest(
                        user_id_string = firebaseUid,
                        password = "firebase_auth" // 임시 비밀번호 (실제로는 사용하지 않음)
                    )
                )
                
                if (response.isSuccessful) {
                    val user = response.body()!!.user
                    currentNodeUser = user
                    saveNodeUserData(user)
                    Result.success(user)
                } else {
                    // 사용자가 없으면 새로 생성
                    createNodeUserFromFirebase(firebaseUid)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    // Firebase 사용자 정보로 Node 서버에 새 사용자 생성
    private suspend fun createNodeUserFromFirebase(firebaseUid: String): Result<NodeUser> {
        return withContext(Dispatchers.IO) {
            try {
                val firebaseUser = firebaseAuth.currentUser
                if (firebaseUser == null) {
                    return@withContext Result.failure(Exception("Firebase 사용자 정보가 없습니다"))
                }
                
                val registerRequest = NodeRegisterRequest(
                    user_id_string = firebaseUid,
                    password = "firebase_auth", // 임시 비밀번호
                    username = firebaseUser.displayName ?: "사용자",
                    email = firebaseUser.email ?: "",
                    phone_number = "",
                    apartment_number = ""
                )
                
                val response = nodeApiService.register(registerRequest)
                if (response.isSuccessful) {
                    // 등록 후 로그인하여 사용자 정보 가져오기
                    val loginResponse = nodeApiService.login(
                        NodeLoginRequest(firebaseUid, "firebase_auth")
                    )
                    
                    if (loginResponse.isSuccessful) {
                        val user = loginResponse.body()!!.user
                        currentNodeUser = user
                        saveNodeUserData(user)
                        Result.success(user)
                    } else {
                        Result.failure(Exception("사용자 생성 후 로그인 실패"))
                    }
                } else {
                    Result.failure(Exception("사용자 생성 실패: ${response.message()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    // Node 서버 사용자 정보 저장
    private fun saveNodeUserData(user: NodeUser) {
        prefs.edit().apply {
            putInt(KEY_NODE_USER_ID, user.user_id)
            putString(KEY_NODE_USERNAME, user.username)
            putString(KEY_NODE_ROLE, user.role)
            putString(KEY_FIREBASE_UID, user.user_id_string)
            apply()
        }
    }
    
    // 저장된 Node 서버 사용자 정보 가져오기
    fun getStoredNodeUser(): NodeUser? {
        val userId = prefs.getInt(KEY_NODE_USER_ID, -1)
        val username = prefs.getString(KEY_NODE_USERNAME, null)
        val role = prefs.getString(KEY_NODE_ROLE, null)
        val firebaseUid = prefs.getString(KEY_FIREBASE_UID, null)
        
        return if (userId != -1 && username != null && role != null && firebaseUid != null) {
            NodeUser(userId, firebaseUid, username, role)
        } else {
            null
        }
    }
    
    // Node 서버 사용자 정보 삭제
    fun clearNodeUserData() {
        prefs.edit().clear().apply()
        currentNodeUser = null
    }
    
    // 현재 Node 서버 사용자 정보
    fun getCurrentNodeUser(): NodeUser? = currentNodeUser ?: getStoredNodeUser()
    
    // Node 서버 연결 상태 확인
    suspend fun checkNodeServerStatus(): Result<AiServerStatusResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = nodeApiService.getAiServerStatus()
                if (response.isSuccessful) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("Node 서버 상태 확인 실패: ${response.message()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}

