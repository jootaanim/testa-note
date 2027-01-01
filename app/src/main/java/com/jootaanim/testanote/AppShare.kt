package com.jootaanim.testanote

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * 문의하기 / 앱 정보 화면 맨 위의 '앱 공유하기' · '개발자의 다른 앱 보기' 동작 (가이드 14번).
 *
 * - 앱 공유하기: 앱 이름·간단 소개·Play 스토어 링크를 담은 ACTION_SEND(text/plain) 를
 *   시스템 공유 시트(Intent.createChooser)로 연다.
 * - 개발자의 다른 앱 보기: 개발자 페이지(https://jootaanim.github.io/) 를 ACTION_VIEW 로 연다.
 * 두 동작 모두 처리할 앱이 없을 때(ActivityNotFoundException) 앱이 죽지 않도록 안전하게 처리한다.
 */
object AppShare {

    /** Play 스토어 앱 상세 링크 — applicationId 와 같다. */
    const val PLAY_STORE_URL = AppInfo.PLAY_STORE_URL

    /** 개발자의 다른 앱을 모아 둔 페이지. */
    const val DEVELOPER_PAGE_URL = AppInfo.DEVELOPER_URL

    /** 공유 시트에 담을 본문 — 앱 이름, 간단 소개, Play 스토어 링크. */
    fun shareText(context: Context): String {
        val res = context.resources
        return res.getString(
            R.string.share_app_message,
            res.getString(R.string.app_name),
            res.getString(R.string.app_subtitle),
            PLAY_STORE_URL,
        )
    }

    /** 시스템 공유 시트로 넘길 ACTION_SEND(text/plain) 인텐트. */
    fun shareAppIntent(context: Context): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
        putExtra(Intent.EXTRA_TEXT, shareText(context))
    }

    /** 개발자 페이지를 여는 ACTION_VIEW 인텐트. */
    fun developerAppsIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_PAGE_URL))

    /** 앱 공유 시트를 연다. 처리할 앱이 없으면 false. */
    fun shareApp(context: Context): Boolean = try {
        val chooser = Intent.createChooser(shareAppIntent(context), context.getString(R.string.btn_share_app))
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

    /** 개발자의 다른 앱 보기 페이지를 연다. 처리할 앱이 없으면 false. */
    fun openDeveloperApps(context: Context): Boolean = try {
        val intent = developerAppsIntent()
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
