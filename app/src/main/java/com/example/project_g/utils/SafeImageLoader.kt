package com.example.project_g.utils

import android.content.Context
import android.net.Uri
import android.widget.ImageView
import java.io.File

object SafeImageLoader {
    
    /**
     * 안전하게 이미지를 로드합니다.
     * Photo Picker URI 권한 문제를 방지하고, 실패 시 기본 이미지를 설정합니다.
     */
    fun loadImageSafely(
        imageView: ImageView,
        imageUri: String?,
        defaultImageRes: Int = android.R.drawable.ic_menu_gallery
    ) {
        try {
            if (imageUri.isNullOrBlank()) {
                imageView.setImageResource(defaultImageRes)
                return
            }
            
            val uri = parseUriSafely(imageUri)
            if (uri != null) {
                // 안전한 이미지 로딩
                runCatching { 
                    imageView.setImageURI(uri)
                    android.util.Log.d("SafeImageLoader", "이미지 로딩 성공: $imageUri")
                }.onFailure { e ->
                    android.util.Log.w("SafeImageLoader", "이미지 로딩 실패: $imageUri", e)
                    imageView.setImageResource(defaultImageRes)
                }
            } else {
                android.util.Log.w("SafeImageLoader", "URI 파싱 실패: $imageUri")
                imageView.setImageResource(defaultImageRes)
            }
        } catch (e: Exception) {
            android.util.Log.e("SafeImageLoader", "이미지 처리 중 오류: $imageUri", e)
            imageView.setImageResource(defaultImageRes)
        }
    }
    
    /**
     * URI를 안전하게 파싱합니다.
     * Photo Picker URI의 경우 권한 문제가 있을 수 있으므로 예외 처리를 합니다.
     */
    private fun parseUriSafely(uriString: String): Uri? {
        return try {
            when {
                uriString.startsWith("content://") -> {
                    // Photo Picker URI의 경우 권한 문제가 있을 수 있으므로 안전하게 처리
                    try {
                        Uri.parse(uriString)
                    } catch (e: SecurityException) {
                        android.util.Log.w("SafeImageLoader", "Photo Picker URI 권한 오류: $uriString", e)
                        null
                    } catch (e: Exception) {
                        android.util.Log.w("SafeImageLoader", "Photo Picker URI 파싱 실패: $uriString", e)
                        null
                    }
                }
                uriString.startsWith("file://") -> {
                    try {
                        Uri.parse(uriString)
                    } catch (e: Exception) {
                        android.util.Log.w("SafeImageLoader", "File URI 파싱 실패: $uriString", e)
                        null
                    }
                }
                else -> {
                    try {
                        Uri.fromFile(File(uriString))
                    } catch (e: Exception) {
                        android.util.Log.w("SafeImageLoader", "File URI 생성 실패: $uriString", e)
                        null
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SafeImageLoader", "URI 파싱 중 예외 발생: $uriString", e)
            null
        }
    }
    
    /**
     * Photo Picker URI인지 확인합니다.
     */
    fun isPhotoPickerUri(uriString: String): Boolean {
        return uriString.startsWith("content://media/picker_get_content/")
    }
    
    /**
     * URI가 유효한지 확인합니다.
     */
    fun isValidUri(uriString: String): Boolean {
        return try {
            val uri = Uri.parse(uriString)
            uri != null && uri.scheme != null
        } catch (e: Exception) {
            false
        }
    }
}



