package com.example.project_g.common

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.project_g.R

open class SlideActivity : AppCompatActivity() {

    // 필요하면 화면별로 다른 애니메이션 쓰도록 override 가능
    open val forwardEnterAnim = R.anim.slide_in_right
    open val forwardExitAnim  = R.anim.slide_out_left
    open val backEnterAnim    = R.anim.slide_in_left
    open val backExitAnim     = R.anim.slide_out_right

    override fun startActivity(intent: Intent?) {
        super.startActivity(intent)
        overridePendingTransition(forwardEnterAnim, forwardExitAnim)
    }

    override fun startActivity(intent: Intent?, options: Bundle?) {
        super.startActivity(intent, options)
        overridePendingTransition(forwardEnterAnim, forwardExitAnim)
    }

    @Suppress("DEPRECATION")
    override fun startActivityForResult(intent: Intent, requestCode: Int) {
        super.startActivityForResult(intent, requestCode)
        overridePendingTransition(forwardEnterAnim, forwardExitAnim)
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(backEnterAnim, backExitAnim)
    }
}
