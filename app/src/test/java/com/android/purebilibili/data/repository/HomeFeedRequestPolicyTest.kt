package com.android.purebilibili.data.repository

import com.android.purebilibili.core.network.AppSignUtils
import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.store.TokenManager
import com.android.purebilibili.data.model.response.LiveAppAreaItem
import com.android.purebilibili.data.model.response.LiveAppAreaParent
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.data.model.response.toLiveAreaParent
import kotlinx.coroutines.CancellationException
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeFeedRequestPolicyTest {
    @Test
    fun legacyLoginRetainsPhoneIdentityAndRequestsWideCovers() {
        val initial = buildSignedHomePhoneFeedParams(idx = 0, accessToken = "test-token", platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV, timestampSec = 123L)
        val next = buildSignedHomePhoneFeedParams(idx = 3, accessToken = "test-token", platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV, flush = HOME_FEED_FLUSH_PULL_UP, timestampSec = 124L)
        assertEquals(AppSignUtils.TV_APP_KEY, initial["appkey"])
        assertEquals("android", initial["mobi_app"])
        assertEquals("android", initial["device"])
        assertEquals("8430300", initial["build"])
        assertEquals("test-token", initial["access_key"])
        assertEquals("true", initial["pull"])
        assertEquals("false", next["pull"])
        assertEquals("3", next["idx"])
        assertNull(initial["ps"])
        assertNull(next["ps"])
        assertEquals("4", initial["column"])
        assertEquals("4", next["column"])
        assertEquals("5", initial["flush"])
        assertEquals("8", next["flush"])
        assertEquals("124", next["ts"])
        // 官方 Android 客户端推荐参数
        assertEquals("android", initial["platform"])
        assertEquals("zh-Hans_CN", initial["c_locale"])
        assertEquals("zh-Hans_CN", initial["s_locale"])
        assertEquals("master", initial["channel"])
        assertEquals("0", initial["login_event"])
        assertEquals("16848", initial["fnval"])
        assertEquals("0", initial["fnver"])
        assertEquals("0", initial["force_host"])
        assertEquals("1", initial["fourk"])
        assertEquals("1", initial["old_pegasus"])
        assertEquals("32", initial["qn"])
        assertEquals("1", initial["qn_policy"])
        assertEquals("1", initial["player_net"])
        assertEquals("1", initial["auto_refresh_state"])
        assertEquals("1", initial["inline_sound"])
        assertEquals("2", initial["inline_sound_cold_state"])
        assertEquals("0", initial["guidance"])
        assertEquals("0", initial["https_url_req"])
        assertEquals("123", initial["column_timestamp"])
        assertNull(initial["window_size_type"])
        assertNull(initial["raw_window_size_type"])
    }

    @Test
    fun anonymousOfficialAndroidParamsMatchOfficialAppWithoutAccessKey() {
        val params = buildSignedHomeAnonymousFeedParams(
            idx = 0,
            columns = 1,
            flush = HOME_FEED_FLUSH_PULL_DOWN,
            timestampSec = 123L,
        )
        assertEquals(AppSignUtils.ANDROID_APP_KEY, params["appkey"])
        assertNull(params["access_key"])
        assertEquals("android", params["mobi_app"])
        assertEquals("android", params["platform"])
        assertEquals("android", params["device"])
        assertEquals("8430300", params["build"])
        assertEquals("1", params["login_event"])
        assertEquals("6", params["flush"])
        assertEquals("true", params["pull"])
        assertEquals("1", params["column"])
        assertEquals("123", params["column_timestamp"])
        assertEquals(AppSignUtils.signForAndroidApi(params - "sign")["sign"], params["sign"])
    }

    @Test
    fun manualRefreshRemainsPullEvenAfterPaginationAdvanced() {
        val refresh = buildSignedHomePhoneFeedParams(
            idx = 7, accessToken = "test-token", platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID,
            flush = HOME_FEED_FLUSH_PULL_DOWN, timestampSec = 123L,
        )
        assertEquals("true", refresh["pull"])
        assertEquals("6", refresh["flush"])
        assertEquals("7", refresh["idx"])
    }

    @Test
    fun androidCredentialUsesItsOwnAppKeyAndSignature() {
        val android = buildSignedHomePhoneFeedParams(idx = 0, accessToken = "test-token", platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID, timestampSec = 123L)
        val tv = buildSignedHomePhoneFeedParams(idx = 0, accessToken = "test-token", platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV, timestampSec = 123L)
        assertEquals(AppSignUtils.ANDROID_APP_KEY, android["appkey"])
        assertNotEquals(tv["sign"], android["sign"])
        assertEquals(AppSignUtils.signForAndroidApi(android - "sign")["sign"], android["sign"])
    }

    @Test
    fun blankUnknownAndHdCredentialsCannotUsePhoneSigning() {
        assertFailsWith<IllegalArgumentException> {
            buildSignedHomePhoneFeedParams(0, " ", TokenManager.ACCESS_TOKEN_PLATFORM_TV)
        }
        for (platform in listOf(TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD, "unknown")) {
            assertFailsWith<IllegalArgumentException> {
                buildSignedHomePhoneFeedParams(0, "test-token", platform)
            }
        }
    }

    @Test
    fun hdSigningUsesPhoneParametersAndOptionalAccessToken() {
        val initial = buildSignedHomeHdCredentialFeedParams(0, null, timestampSec = 123L)
        val next = buildSignedHomeHdCredentialFeedParams(1, "test-token", timestampSec = 124L)

        assertEquals("android_hd", initial["mobi_app"])
        assertEquals("pad", initial["device"])
        assertEquals("2001100", initial["build"])
        assertEquals("4", initial["column"])
        assertEquals("5", initial["flush"])
        assertNull(initial["window_size_type"])
        assertEquals("0", initial["idx"])
        assertEquals("true", initial["pull"])
        assertNull(initial["access_key"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, initial["appkey"])
        assertNotNull(initial["sign"])
        assertEquals("1", next["idx"])
        assertEquals("true", next["pull"])
        assertEquals("test-token", next["access_key"])
        assertNotEquals(initial["sign"], next["sign"])
    }

    @Test
    fun hdCredentialFourByThreeUsesOfficialAndroidPhoneParams() {
        val loggedIn = buildSignedHomeHdCredentialOfficialPhoneFeedParams(
            idx = 12,
            accessToken = "test-token",
            columns = 2,
            flush = HOME_FEED_FLUSH_PULL_DOWN,
            timestampSec = 123L,
        )
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, loggedIn["appkey"])
        assertEquals("test-token", loggedIn["access_key"])
        assertEquals("android", loggedIn["mobi_app"])
        assertEquals("android", loggedIn["device"])
        assertEquals("android", loggedIn["platform"])
        assertEquals("8430300", loggedIn["build"])
        assertEquals("16848", loggedIn["fnval"])
        assertEquals("zh-Hans_CN", loggedIn["c_locale"])
        assertEquals("1", loggedIn["old_pegasus"])
        assertEquals("2", loggedIn["column"])
        assertEquals("6", loggedIn["flush"])
        assertEquals("12", loggedIn["idx"])
        assertEquals("0", loggedIn["login_event"])
        assertEquals("true", loggedIn["pull"])
        assertNotNull(loggedIn["sign"])

        val anonymous = buildSignedHomeHdCredentialOfficialPhoneFeedParams(
            idx = 0,
            accessToken = null,
            columns = 2,
            timestampSec = 123L,
        )
        assertNull(anonymous["access_key"])
        assertEquals("1", anonymous["login_event"])
        assertEquals("2", anonymous["column"])
        assertEquals("android", anonymous["mobi_app"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, anonymous["appkey"])
    }

    @Test
    fun officialPopularParamsMatchAndroidAppAndCredentialPlatform() {
        val hd = buildOfficialPopularParams(
            page = 2,
            pageSize = 30,
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            timestampSec = 123L,
        )
        assertEquals("2", hd["pn"])
        assertEquals("30", hd["ps"])
        assertEquals("android", hd["mobi_app"])
        assertEquals("android", hd["device"])
        assertEquals("android", hd["platform"])
        assertEquals("8430300", hd["build"])
        assertEquals("zh-Hans_CN", hd["c_locale"])
        assertEquals("zh-Hans_CN", hd["s_locale"])
        assertEquals("16848", hd["fnval"])
        assertEquals("0", hd["login_event"])
        assertEquals("123", hd["ts"])
        assertEquals("test-token", hd["access_key"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, hd["appkey"])
        assertEquals(AppSignUtils.signForAndroidHdApi(hd - "sign")["sign"], hd["sign"])

        val anonymous = buildOfficialPopularParams(
            page = 1,
            pageSize = 30,
            accessToken = null,
            platform = null,
            timestampSec = 123L,
        )
        assertNull(anonymous["access_key"])
        assertEquals("1", anonymous["login_event"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, anonymous["appkey"])
        assertEquals(AppSignUtils.signForAndroidApi(anonymous - "sign")["sign"], anonymous["sign"])
    }

    @Test
    fun officialPreciousParamsMatchAndroidAppAndCredentialPlatform() {
        val hd = buildOfficialPreciousParams(
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            timestampSec = 123L,
        )
        assertEquals("1", hd["page"])
        assertEquals("100", hd["page_size"])
        assertEquals("android", hd["mobi_app"])
        assertEquals("android", hd["device"])
        assertEquals("android", hd["platform"])
        assertEquals("8430300", hd["build"])
        assertEquals("16848", hd["fnval"])
        assertEquals("0", hd["login_event"])
        assertEquals("123", hd["ts"])
        assertEquals("test-token", hd["access_key"])
        assertEquals(officialAndroidAppDeviceName(), hd["device_name"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, hd["appkey"])
        assertEquals(AppSignUtils.signForAndroidHdApi(hd - "sign")["sign"], hd["sign"])

        val tv = buildOfficialPreciousParams(
            accessToken = "tv-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV,
            timestampSec = 124L,
        )
        assertEquals(AppSignUtils.TV_APP_KEY, tv["appkey"])
        assertEquals(AppSignUtils.signForTvLogin(tv - "sign")["sign"], tv["sign"])

        val anonymous = buildOfficialPreciousParams(
            accessToken = null,
            platform = null,
            timestampSec = 125L,
        )
        assertNull(anonymous["access_key"])
        assertEquals("1", anonymous["login_event"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, anonymous["appkey"])
        assertEquals(AppSignUtils.signForAndroidApi(anonymous - "sign")["sign"], anonymous["sign"])
    }

    @Test
    fun officialDynamicFeedParamsUseAppPlatformAndSignByCredential() {
        val hd = buildOfficialDynamicFeedParams(
            type = "video",
            offset = "123456",
            updateBaseline = "654321",
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            timestampSec = 123L,
        )
        assertEquals("video", hd["type"])
        assertEquals("123456", hd["offset"])
        assertEquals("654321", hd["update_baseline"])
        assertEquals("android", hd["mobi_app"])
        assertEquals("android", hd["platform"])
        assertEquals("8430300", hd["build"])
        assertEquals("test-token", hd["access_key"])
        assertEquals(officialAndroidAppDeviceName(), hd["device_name"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, hd["appkey"])
        assertEquals(AppSignUtils.signForAndroidHdApi(hd - "sign")["sign"], hd["sign"])
        assertEquals(
            com.android.purebilibili.core.network.DYNAMIC_FEED_FEATURES,
            hd["features"],
        )

        val firstPage = buildOfficialDynamicFeedParams(
            type = "all",
            offset = "",
            updateBaseline = "",
            accessToken = null,
            platform = null,
            timestampSec = 124L,
        )
        assertNull(firstPage["offset"])
        assertNull(firstPage["update_baseline"])
        assertNull(firstPage["access_key"])
        assertEquals("1", firstPage["login_event"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, firstPage["appkey"])
        assertEquals(AppSignUtils.signForAndroidApi(firstPage - "sign")["sign"], firstPage["sign"])
    }

    @Test
    fun officialLiveAreaListParamsUseAppPlatformAndEncodedSign() {
        val hd = buildOfficialLiveAreaListParams(
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            timestampSec = 123L,
        )
        assertEquals("appkey", hd["actionKey"])
        assertEquals("8430300", hd["build"])
        assertEquals("8.43.0", hd["version"])
        assertEquals("zh_CN", hd["c_locale"])
        assertEquals("zh_CN", hd["s_locale"])
        assertEquals("master", hd["channel"])
        assertEquals("android", hd["device"])
        assertEquals("android", hd["mobi_app"])
        assertEquals("android", hd["platform"])
        assertEquals("0", hd["disable_rcmd"])
        assertEquals(officialAndroidAppDeviceName(), hd["device_name"])
        assertEquals("123", hd["ts"])
        assertEquals("test-token", hd["access_key"])
        assertEquals(OFFICIAL_LIVE_STATISTICS, hd["statistics"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, hd["appkey"])
        assertEquals(AppSignUtils.signForAndroidHdLogin(hd - "sign")["sign"], hd["sign"])

        val android = buildOfficialLiveAreaListParams(
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID,
            timestampSec = 124L,
        )
        assertEquals(AppSignUtils.ANDROID_APP_KEY, android["appkey"])
        assertEquals(AppSignUtils.signForAndroidEncodedApi(android - "sign")["sign"], android["sign"])

        val tv = buildOfficialLiveAreaListParams(
            accessToken = "tv-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV,
            timestampSec = 125L,
        )
        assertEquals(AppSignUtils.TV_APP_KEY, tv["appkey"])
        assertEquals(AppSignUtils.signForTvApi(tv - "sign")["sign"], tv["sign"])

        val anonymous = buildOfficialLiveAreaListParams(
            accessToken = null,
            platform = null,
            timestampSec = 126L,
        )
        assertNull(anonymous["access_key"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, anonymous["appkey"])
        assertEquals(AppSignUtils.signForAndroidEncodedApi(anonymous - "sign")["sign"], anonymous["sign"])
    }

    @Test
    fun officialLiveFollowingParamsMatchAppAndKeepWebPagingFields() {
        val params = buildOfficialLiveFollowingParams(
            page = 3,
            pageSize = 9,
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID,
            timestampSec = 123L,
        )
        assertEquals("3", params["page"])
        assertEquals("9", params["page_size"])
        assertEquals("1", params["ignoreRecord"])
        assertEquals("true", params["hit_ab"])
        assertEquals("appkey", params["actionKey"])
        assertEquals("8430300", params["build"])
        assertEquals("8.43.0", params["version"])
        assertEquals("android", params["mobi_app"])
        assertEquals("android", params["platform"])
        assertEquals("android", params["device"])
        assertEquals(officialAndroidAppDeviceName(), params["device_name"])
        assertEquals("test-token", params["access_key"])
        assertEquals("123", params["ts"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, params["appkey"])
        assertEquals(AppSignUtils.signForAndroidEncodedApi(params - "sign")["sign"], params["sign"])
    }

    @Test
    fun officialLiveSecondListParamsMatchAppAndAreaFields() {
        val params = buildOfficialLiveSecondListParams(
            page = 2,
            parentAreaId = 1,
            areaId = 145,
            pageSize = 30,
            sortType = "online",
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            timestampSec = 123L,
        )
        assertEquals("2", params["page"])
        assertEquals("30", params["page_size"])
        assertEquals("1", params["parent_area_id"])
        assertEquals("145", params["area_id"])
        assertEquals("online", params["sort_type"])
        assertEquals("0", params["module_select"])
        assertEquals("0", params["qn"])
        assertEquals("1", params["tag_version"])
        assertEquals("912", params["fnval"])
        assertEquals("android", params["mobi_app"])
        assertEquals("android", params["platform"])
        assertEquals("android", params["device"])
        assertEquals(officialAndroidAppDeviceName(), params["device_name"])
        assertEquals("test-token", params["access_key"])
        assertEquals("123", params["ts"])
        assertEquals(OFFICIAL_LIVE_STATISTICS, params["statistics"])
        assertEquals(AppSignUtils.ANDROID_HD_APP_KEY, params["appkey"])
        assertEquals(AppSignUtils.signForAndroidHdLogin(params - "sign")["sign"], params["sign"])

        val withoutSort = buildOfficialLiveSecondListParams(
            page = 1,
            parentAreaId = 0,
            areaId = 0,
            sortType = null,
            accessToken = null,
            platform = null,
            timestampSec = 124L,
        )
        assertNull(withoutSort["sort_type"])
        assertNull(withoutSort["access_key"])
        assertEquals(AppSignUtils.ANDROID_APP_KEY, withoutSort["appkey"])
        assertEquals(AppSignUtils.signForAndroidEncodedApi(withoutSort - "sign")["sign"], withoutSort["sign"])
    }

    @Test
    fun officialLiveAreaListResponseMapsToWebAreaModel() {
        val parent = LiveAppAreaParent(
            id = 1,
            name = "娱乐",
            areaList = listOf(
                LiveAppAreaItem(
                    id = 0,
                    name = "全部娱乐",
                    pic = "pic0",
                    parentId = 1,
                    parentName = "娱乐",
                    areaType = 1,
                ),
                LiveAppAreaItem(
                    id = 145,
                    name = "颜值",
                    pic = "pic145",
                    parentId = 1,
                    parentName = "娱乐",
                    areaType = 2,
                    hotStatus = 3,
                ),
            ),
        ).toLiveAreaParent()
        assertEquals(1, parent.id)
        assertEquals("娱乐", parent.name)
        assertEquals(listOf("0", "145"), parent.list.orEmpty().map { it.id })
        assertEquals(listOf("1", "1"), parent.list.orEmpty().map { it.parent_id })
        assertEquals("全部娱乐", parent.list.orEmpty().first().name)
        assertEquals(3, parent.list.orEmpty().last().hot_status)

        val tabs = LiveAppAreaItem(
            id = 145,
            name = "颜值",
            pic = "pic145",
            parentId = 1,
            parentName = "娱乐",
        ).toLiveAreaNavigationTab(parentAreaId = 1)
        assertEquals(145, tabs.id)
        assertEquals(1, tabs.parentId)
        assertEquals("娱乐", tabs.parentName)
        assertEquals("颜值", tabs.name)
        assertEquals("pic145", tabs.pic)
    }

    @Test
    fun fourByThreeSelectsOfficialPhoneDoubleColumnCovers() {
        assertEquals(2, mobileFeedCoverColumn(HomeFeedCardStyle.OFFICIAL))
        assertEquals(1, mobileFeedCoverColumn(HomeFeedCardStyle.CURRENT))
        assertEquals(1, mobileFeedCoverColumn(HomeFeedCardStyle.BILIPAI))
    }

    @Test
    fun bothMobileRoutesSendActualGridColumns() {
        val phone = buildSignedHomePhoneFeedParams(
            idx = 3,
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID,
            columns = 5,
            flush = HOME_FEED_FLUSH_PULL_UP,
            timestampSec = 123L,
        )
        val hd = buildSignedHomeHdCredentialFeedParams(
            pageIndex = 0,
            accessToken = null,
            timestampSec = 123L,
            columns = 5,
        )
        assertEquals("4", phone["column"])
        assertEquals("4", hd["column"])
        assertEquals(
            "4",
            buildSignedHomePhoneFeedParams(0, "test-token", TokenManager.ACCESS_TOKEN_PLATFORM_TV, columns = 20)["column"],
        )
        assertEquals(
            "1",
            buildSignedHomeHdCredentialFeedParams(0, null, columns = 0)["column"],
        )
    }

    @Test
    fun fourThreeCoverStyleAsksServerForFourThreeCovers() {
        val phone = buildSignedHomePhoneFeedParams(
            idx = 0,
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV,
            columns = 1,
            timestampSec = 123L,
            wideMobileCovers = false,
        )
        assertEquals("2", phone["column"])

        val widePhone = buildSignedHomePhoneFeedParams(
            idx = 0,
            accessToken = "test-token",
            platform = TokenManager.ACCESS_TOKEN_PLATFORM_TV,
            columns = 1,
            timestampSec = 123L,
        )
        assertEquals("1", widePhone["column"])

        val hd = buildSignedHomeHdCredentialFeedParams(
            pageIndex = 0,
            accessToken = "test-token",
            columns = 1,
            timestampSec = 123L,
        )
        assertEquals("android_hd", hd["mobi_app"])
        assertEquals("pad", hd["device"])
        assertEquals("2001100", hd["build"])
    }

    @Test
    fun unavailableMobileCredentialProducesWebOnlyResultAndNotice() {
        val web = listOf(VideoItem(bvid = "web"))
        val page = mergeHomeFeedResults(Result.success(web), Result.failure(IllegalStateException("missing credential"))).getOrThrow()
        assertEquals(web, page.videos)
        assertEquals(setOf(HomeFeedSource.WEB), page.sources)
        assertNotNull(page.notice)
    }

    @Test
    fun missingTokenNoticeDependsOnStoredCredentialPlatform() {
        assertNull(resolveHomeFeedMissingTokenNotice(false, null, TokenManager.ACCESS_TOKEN_PLATFORM_TV))
        assertNull(resolveHomeFeedMissingTokenNotice(true, "hd-token", TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD))

        val hdMissing = resolveHomeFeedMissingTokenNotice(true, "android-token", TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID)
        assertNotNull(hdMissing)
        assertTrue(hdMissing.contains("hd token") && !hdMissing.contains("手机token"))

        for ((token, platform) in listOf(
            "tv-token" to TokenManager.ACCESS_TOKEN_PLATFORM_TV,
            null to TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            " " to TokenManager.ACCESS_TOKEN_PLATFORM_ANDROID_HD,
            "unknown-token" to "unknown",
        )) {
            val notice = resolveHomeFeedMissingTokenNotice(true, token, platform)
            assertNotNull(notice)
            assertTrue(notice.contains("手机token") && notice.contains("hd token"))
        }
    }

    @Test
    fun mergedNoticesKeepFallbackAndHdTokenHintsOnce() {
        assertEquals("a；b", mergeHomeFeedNotices("a", null, "b", "a"))
        assertNull(mergeHomeFeedNotices(null, " "))
    }

    @Test
    fun mergedFeedsDeduplicateAndKeepTheirActualSources() {
        val web = listOf(VideoItem(bvid = "shared"), VideoItem(bvid = "web"))
        val mobile = listOf(VideoItem(bvid = "phone"), VideoItem(bvid = "shared"))
        val page = mergeHomeFeedResults(Result.success(web), Result.success(mobile)).getOrThrow()
        assertEquals(listOf("phone", "shared", "web"), page.videos.map { it.bvid })
        assertEquals(setOf(HomeFeedSource.WEB, HomeFeedSource.MOBILE), page.sources)
        assertNull(page.notice)
    }

    @Test
    fun webFailureShowsMobileOnlyNotice() {
        val mobile = Result.success(listOf(VideoItem(bvid = "mobile")))
        val fallback = mergeHomeFeedResults(Result.failure(IllegalStateException("web failed")), mobile).getOrThrow()
        assertEquals(setOf(HomeFeedSource.MOBILE), fallback.sources)
        assertTrue(fallback.notice.orEmpty().contains("网页端推荐不可用"))
        val merged = mergeHomeFeedResults(Result.success(listOf(VideoItem(bvid = "web"))), mobile).getOrThrow()
        assertNull(merged.notice)
    }

    @Test
    fun emptyBranchesFailAndCancellationCannotBecomeFallback() {
        val empty = Result.success(emptyList<VideoItem>())
        assertTrue(mergeHomeFeedResults(empty, empty).isFailure)
        val cancelled = Result.failure<List<VideoItem>>(CancellationException("cancelled"))
        val videos = Result.success(listOf(VideoItem(bvid = "web")))
        assertFailsWith<CancellationException> { mergeHomeFeedResults(videos, cancelled) }
        assertFailsWith<CancellationException> { mergeHomeFeedResults(cancelled, videos) }
    }

    @Test
    fun desktopFeedParamsMatchOfficialWindowsFeedContract() {
        val initial = buildHomeDesktopFeedParams(idx = 0)
        val next = buildHomeDesktopFeedParams(idx = 2)

        assertEquals("1", initial["plat"])
        assertEquals("V1", initial["feed_version"])
        assertEquals("30", initial["ps"])
        assertEquals("0", initial["fresh_idx"])
        assertEquals("0", initial["fresh_type"])
        assertEquals("3", initial["x_num"])
        assertEquals("4", initial["y_num"])
        assertEquals("2", next["fresh_idx"])
        assertEquals("4", next["fresh_type"])
    }

    @Test
    fun sourceCursorsAdvanceOnlySucceededSources() {
        val initial = HomeFeedSourceCursors()
        assertEquals(0, initial.indexFor(HomeFeedSource.WEB))
        assertEquals(0, initial.indexFor(HomeFeedSource.DESKTOP))

        val afterPartial = initial.advance(setOf(HomeFeedSource.WEB, HomeFeedSource.DESKTOP))
        assertEquals(1, afterPartial.indexFor(HomeFeedSource.WEB))
        assertEquals(1, afterPartial.indexFor(HomeFeedSource.DESKTOP))
        assertEquals(0, afterPartial.indexFor(HomeFeedSource.MOBILE))

        val restored = HomeFeedSourceCursors.fromStorageMap(afterPartial.toStorageMap())
        assertEquals(afterPartial, restored)
    }

    @Test
    fun mobileFeedCursorUsesLastCardIdx() {
        val mobile = listOf(
            VideoItem(id = 1797308814L, bvid = "BV1"),
            VideoItem(id = 1797308805L, bvid = "BV2"),
        )
        val page = mergeOrderedHomeFeedResults(
            listOf(HomeFeedSource.MOBILE to Result.success(mobile))
        ).getOrThrow()

        assertEquals(1797308805, page.nextSourceCursors[HomeFeedSource.MOBILE])
        assertEquals(1797308814, page.refreshSourceCursors[HomeFeedSource.MOBILE])
        val next = HomeFeedSourceCursors().advance(page.succeededSources, page.nextSourceCursors)
        assertEquals(1797308805, next.indexFor(HomeFeedSource.MOBILE))
        assertNull(resolveNextHomeFeedCursor(HomeFeedSource.WEB, mobile))
        assertNull(resolveNewestHomeFeedCursor(HomeFeedSource.WEB, mobile))
    }

    @Test
    fun mobileFeedPullDownRefreshUsesNewestCardIdxWhileLoadMoreKeepsOldestCursor() {
        // 下拉刷新：传当前列表最新（最上面）一张卡的 idx，服务端据此返回 (idx, idx+10] 的下一批全新卡片。
        assertEquals(
            1797308814,
            resolveMobileFeedRequestIdx(
                idx = 1797308805,
                flush = HOME_FEED_FLUSH_PULL_DOWN,
                newestRefreshIdx = 1797308814,
            ),
        )
        // 没有历史游标时才回退到 0（例如冷启动后尚未拿到任何一批）。
        assertEquals(
            0,
            resolveMobileFeedRequestIdx(
                idx = 1797308805,
                flush = HOME_FEED_FLUSH_PULL_DOWN,
                newestRefreshIdx = null,
            ),
        )
        assertEquals(
            0,
            resolveMobileFeedRequestIdx(
                idx = 3,
                flush = HOME_FEED_FLUSH_PULL_DOWN,
                newestRefreshIdx = 0,
            ),
        )
        // 上滑加载更多与首次加载保持原有游标语义。
        assertEquals(
            1797308805,
            resolveMobileFeedRequestIdx(idx = 1797308805, flush = HOME_FEED_FLUSH_PULL_UP),
        )
        assertEquals(
            2,
            resolveMobileFeedRequestIdx(idx = 2, flush = HOME_FEED_FLUSH_DEFAULT),
        )
    }

    @Test
    fun refreshSourceCursorsAdvanceOnlyWithProvidedValues() {
        val initial = HomeFeedSourceCursors()
        assertEquals(
            1797308814,
            initial.withCursors(mapOf(HomeFeedSource.MOBILE to 1797308814))
                .indexFor(HomeFeedSource.MOBILE),
        )
        // 空值或 0 不会覆盖已有游标。
        val kept = HomeFeedSourceCursors(mapOf(HomeFeedSource.MOBILE to 1797308814))
        assertEquals(1797308814, kept.withCursors(emptyMap()).indexFor(HomeFeedSource.MOBILE))
        assertEquals(
            1797308814,
            kept.withCursors(mapOf(HomeFeedSource.MOBILE to 0)).indexFor(HomeFeedSource.MOBILE),
        )
    }

    @Test
    fun official43FeedCoversReuseColumnTwoCoverAsPic43() {
        val videos = listOf(
            VideoItem(bvid = "BV1a", pic = "https://i0.hdslb.com/4x3.jpg"),
            VideoItem(bvid = "BV1b", pic = "https://i0.hdslb.com/existing.jpg", pic43 = "https://i0.hdslb.com/official43.jpg"),
            VideoItem(bvid = "BV1c", pic = ""),
        )

        // column=2（4:3 档）：cover 本身即服务端 4:3 素材，直接作为 pic43，不再查 /x/v2/view。
        val official43 = videos.applyOfficial43FeedCovers(wideMobileCovers = false)
        assertEquals("https://i0.hdslb.com/4x3.jpg", official43[0].pic43)
        assertEquals("https://i0.hdslb.com/official43.jpg", official43[1].pic43)
        assertEquals("", official43[2].pic43)

        // column=1（16:9/16:10 档）：保持原样，不伪造 pic43。
        val wide = videos.applyOfficial43FeedCovers(wideMobileCovers = true)
        assertEquals(videos, wide)
    }

    @Test
    fun orderedMergeHonorsUserOrderAndProducesMultiSourceFallbackNotice() {
        val merged = mergeOrderedHomeFeedResults(
            listOf(
                HomeFeedSource.DESKTOP to Result.success(listOf(VideoItem(bvid = "D1"))),
                HomeFeedSource.MOBILE to Result.failure(IllegalStateException("mobile down")),
                HomeFeedSource.WEB to Result.success(listOf(VideoItem(bvid = "W1"))),
            )
        ).getOrThrow()

        assertEquals(listOf("D1", "W1"), merged.videos.map { it.bvid })
        assertEquals(setOf(HomeFeedSource.DESKTOP, HomeFeedSource.WEB), merged.sources)
        assertEquals(setOf(HomeFeedSource.DESKTOP, HomeFeedSource.WEB), merged.succeededSources)
        assertTrue(merged.notice.orEmpty().contains("手机端推荐不可用"))
    }
}
