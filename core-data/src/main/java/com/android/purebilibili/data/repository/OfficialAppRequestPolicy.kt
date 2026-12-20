package com.android.purebilibili.data.repository

import com.android.purebilibili.core.network.AppSignUtils
import com.android.purebilibili.core.store.TokenManager

/** 官方 Android 手机 App（8.43.0 / build 8430300）参数基线。 */
const val OFFICIAL_APP_BUILD_NUMBER = "8430300"
const val OFFICIAL_APP_VERSION_NAME = "8.43.0"

/** 与官方 App 的 device_name / UA 一致，使用本机真实机型（如荣耀 WIN）。 */
fun officialAndroidAppDeviceName(): String =
    android.os.Build.MODEL?.takeIf { it.isNotBlank() } ?: "android"

/**
 * 按 access_key 所属平台选择 appkey 与签名密钥：
 * 登录凭证（如 HD 平台）与 Android appkey 不匹配会被服务端拒绝，
 * 因此 Android/TV/HD 分别使用各自 appkey + 对应密钥签名；未登录时回退官方 Android 匿名 appkey。
 */
fun signOfficialAppParams(
    params: Map<String, String>,
    accessToken: String?,
    platform: String?,
): Map<String, String> {
    val withAccess = params.toMutableMap()
    if (!accessToken.isNullOrBlank()) {
        withAccess["access_key"] = accessToken
    } else {
        withAccess.remove("access_key")
    }
    return when (platform) {
        TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD -> {
            withAccess["appkey"] = AppSignUtils.ANDROID_HD_APP_KEY
            AppSignUtils.signForAndroidHdApi(withAccess)
        }
        TokenManager.ACCESS_TOKEN_PLATFORM_TV -> {
            withAccess["appkey"] = AppSignUtils.TV_APP_KEY
            AppSignUtils.signForTvLogin(withAccess)
        }
        else -> {
            withAccess["appkey"] = AppSignUtils.ANDROID_APP_KEY
            AppSignUtils.signForAndroidApi(withAccess)
        }
    }
}

/**
 * 直播 App 接口使用官方客户端一致的 percent-encode 签名规则（含 statistics 等 JSON 参数）。
 */
fun signOfficialAppParamsEncoded(
    params: Map<String, String>,
    accessToken: String?,
    platform: String?,
): Map<String, String> {
    val withAccess = params.toMutableMap()
    if (!accessToken.isNullOrBlank()) {
        withAccess["access_key"] = accessToken
    } else {
        withAccess.remove("access_key")
    }
    return when (platform) {
        TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD -> {
            withAccess["appkey"] = AppSignUtils.ANDROID_HD_APP_KEY
            AppSignUtils.signForAndroidHdLogin(withAccess)
        }
        TokenManager.ACCESS_TOKEN_PLATFORM_TV -> {
            withAccess["appkey"] = AppSignUtils.TV_APP_KEY
            AppSignUtils.signForTvApi(withAccess)
        }
        else -> {
            withAccess["appkey"] = AppSignUtils.ANDROID_APP_KEY
            AppSignUtils.signForAndroidEncodedApi(withAccess)
        }
    }
}

/**
 * 热门页官方 Android App 参数（接口仍为 x/web-interface/popular，响应自带 cover43 4:3 封面）。
 */
fun buildOfficialPopularParams(
    page: Int,
    pageSize: Int = 30,
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialAppBaseParams(accessToken, timestampSec)
    params["pn"] = page.coerceAtLeast(1).toString()
    params["ps"] = pageSize.coerceAtLeast(1).toString()
    return signOfficialAppParams(params, accessToken, platform)
}

/**
 * 入站必刷（x/web-interface/popular/precious）官方 Android App 参数，
 * 与首页推荐/热门一致按凭证平台选择 appkey 并签名；4:3 档使用。
 */
fun buildOfficialPreciousParams(
    page: Int = 1,
    pageSize: Int = 100,
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialAppBaseParams(accessToken, timestampSec)
    params["page"] = page.coerceAtLeast(1).toString()
    params["page_size"] = pageSize.coerceAtLeast(1).toString()
    return signOfficialAppParams(params, accessToken, platform)
}

/**
 * 关注流/动态页（x/polymer/web-dynamic/v1/feed/all）官方 Android App 参数；
 * 与 Web 请求的差异是 platform=android、mobi_app=android 并附带 appkey/access_key/sign。
 * 动态接口只下发 16:9 的 archive.cover，没有 4:3 资产字段，也没有 column 等双列/比例参数。
 */
fun buildOfficialDynamicFeedParams(
    type: String = "all",
    offset: String = "",
    updateBaseline: String = "",
    features: String = com.android.purebilibili.core.network.DYNAMIC_FEED_FEATURES,
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialAppBaseParams(accessToken, timestampSec)
    params["type"] = type
    if (offset.isNotBlank()) params["offset"] = offset
    if (updateBaseline.isNotBlank()) params["update_baseline"] = updateBaseline
    params["features"] = features
    params["timezone_offset"] = "-480"
    params["web_location"] = "333.1365"
    return signOfficialAppParams(params, accessToken, platform)
}

/** 直播 App 接口统一使用的 statistics 参数（与官方客户端一致）。 */
const val OFFICIAL_LIVE_STATISTICS = """{"appId":1,"platform":3,"version":"8.43.0","abtest":""}"""

private fun officialLiveAppBaseParams(
    timestampSec: Long,
): MutableMap<String, String> = linkedMapOf(
    "actionKey" to "appkey",
    "build" to OFFICIAL_APP_BUILD_NUMBER,
    "version" to OFFICIAL_APP_VERSION_NAME,
    "c_locale" to "zh_CN",
    "s_locale" to "zh_CN",
    "channel" to "master",
    "device" to "android",
    "device_name" to officialAndroidAppDeviceName(),
    "device_type" to "0",
    "disable_rcmd" to "0",
    "mobi_app" to "android",
    "platform" to "android",
    "statistics" to OFFICIAL_LIVE_STATISTICS,
    "ts" to timestampSec.toString(),
)

/**
 * 直播分区索引/分区导航（xlive/app-interface/v2/index/getAreaList）官方 Android App 参数。
 */
fun buildOfficialLiveAreaListParams(
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialLiveAppBaseParams(timestampSec)
    return signOfficialAppParamsEncoded(params, accessToken, platform)
}

/**
 * 直播关注列表（xlive/web-ucenter/user/following）官方 Android App 参数；
 * 接口沿用同一路径，但补齐官方客户端的公共参数与签名。
 */
fun buildOfficialLiveFollowingParams(
    page: Int,
    pageSize: Int = 9,
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialLiveAppBaseParams(timestampSec)
    params["page"] = page.coerceAtLeast(1).toString()
    params["page_size"] = pageSize.coerceIn(1, 10).toString()
    params["ignoreRecord"] = "1"
    params["hit_ab"] = "true"
    return signOfficialAppParamsEncoded(params, accessToken, platform)
}

/**
 * 直播二级分区列表（xlive/app-interface/v2/second/getList）官方 Android App 参数。
 */
fun buildOfficialLiveSecondListParams(
    page: Int,
    parentAreaId: Int,
    areaId: Int,
    pageSize: Int = 20,
    sortType: String? = null,
    accessToken: String?,
    platform: String?,
    timestampSec: Long = AppSignUtils.getTimestamp(),
): Map<String, String> {
    val params = officialLiveAppBaseParams(timestampSec)
    params["fnval"] = "912"
    params["https_url_req"] = "1"
    params["network"] = "wifi"
    params["scale"] = "2"
    params["module_select"] = "0"
    params["page"] = page.coerceAtLeast(1).toString()
    params["page_size"] = pageSize.coerceAtLeast(1).toString()
    params["qn"] = "0"
    params["tag_version"] = "1"
    params["parent_area_id"] = parentAreaId.toString()
    params["area_id"] = areaId.toString()
    if (!sortType.isNullOrBlank()) {
        params["sort_type"] = sortType
    }
    return signOfficialAppParamsEncoded(params, accessToken, platform)
}

private fun officialAppBaseParams(
    accessToken: String?,
    timestampSec: Long,
): MutableMap<String, String> = linkedMapOf(
    "build" to OFFICIAL_APP_BUILD_NUMBER,
    "mobi_app" to "android",
    "device" to "android",
    "platform" to "android",
    "device_name" to officialAndroidAppDeviceName(),
    "device_type" to "0",
    "channel" to "master",
    "c_locale" to "zh-Hans_CN",
    "s_locale" to "zh-Hans_CN",
    "network" to "wifi",
    "fnval" to "16848",
    "fnver" to "0",
    "fourk" to "1",
    "force_host" to "0",
    "qn" to "32",
    "qn_policy" to "1",
    "player_net" to "1",
    "old_pegasus" to "1",
    "recsys_mode" to "0",
    "disable_rcmd" to "0",
    "client_attr" to "0",
    "login_event" to if (accessToken.isNullOrBlank()) "1" else "0",
    "guidance" to "0",
    "https_url_req" to "0",
    "ts" to timestampSec.toString(),
)
