/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.store.center

import kpt.core.base.store.annotation.CacheKey
import kpt.core.base.store.annotation.StoreProvider
import kpt.core.database.cache.dao.ApiResponseCacheDao
import kpt.core.model.center.Center
import kpt.core.model.center.CentreLocation
import kpt.core.model.objects.databaseobjects.CollectionSheet
import kpt.core.model.shared.Payload
import kpt.core.network.mifos.center.api.CenterApi
import kpt.core.store.cache.cachedRead
import kpt.core.store.config.AppCacheKeys
import org.mobilenativefoundation.store.store5.Store
import kpt.core.model.center.CenterAccounts as CenterAccountsModel
import kpt.core.model.center.CenterWithAssociations as CenterWithAssociationsModel

/**
 * Keyed reads for center with no table of their own — cached through the shared read cache so the
 * last-known answer still renders with no signal.
 */

@StoreProvider(id = "centerGetCenterAccounts", ttl = "12h")
@CacheKey(fn = "forKey", key = "centerGetCenterAccounts:{key}", params = ["key:String"])
fun provideGetCenterAccountsStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<Int, CenterAccountsModel> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterGetCenterAccounts.forKey(key.toString()) },
    fetch = { key -> centerApi.getCenterAccounts(centerId = key) },
)

/** Store reading the center with group members and collection meeting calendar. */
@StoreProvider(id = "centerGetCenterWithGroupMembersAndCollectionMeetingCalendar", ttl = "12h")
@CacheKey(
    fn = "forKey",
    key = "centerGetCenterWithGroupMembersAndCollectionMeetingCalendar:{key}",
    params = ["key:String"],
)
fun provideGetCenterWithGroupMembersAndCollectionMeetingCalendarStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<Int, CenterWithAssociationsModel> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterGetCenterWithGroupMembersAndCollectionMeetingCalendar.forKey(key.toString()) },
    fetch = { key -> centerApi.getCenterWithGroupMembersAndCollectionMeetingCalendar(centerId = key) },
)

/** Store reading all groups for center. */
@StoreProvider(id = "centerGetAllGroupsForCenter", ttl = "12h")
@CacheKey(fn = "forKey", key = "centerGetAllGroupsForCenter:{key}", params = ["key:String"])
fun provideGetAllGroupsForCenterStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<Int, CenterWithAssociationsModel> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterGetAllGroupsForCenter.forKey(key.toString()) },
    fetch = { key -> centerApi.getAllGroupsForCenter(centerId = key) },
)

/** Addresses one `getAllCentersInOffice` read. */
data class GetAllCentersInOfficeKey(
    /** The office's server id. */
    val officeId: Int,
    /** Extra query parameters sent with the request. */
    val additionalParams: Map<String, String>,
)

/** Store reading all centers in office. */
@StoreProvider(id = "centerGetAllCentersInOffice", ttl = "12h")
@CacheKey(fn = "forKey", key = "centerGetAllCentersInOffice:{key}", params = ["key:String"])
fun provideGetAllCentersInOfficeStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<GetAllCentersInOfficeKey, List<Center>> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterGetAllCentersInOffice.forKey("${key.officeId}:${key.additionalParams}") },
    fetch = { key ->
        centerApi.getAllCentersInOffice(
            officeId = key.officeId,
            additionalParams = key.additionalParams,
        )
    },
)

/**
 * Addresses one generated center collection sheet — every field Fineract's
 * `?command=generateCollectionSheet` body carries, so a different meeting or date is a different
 * sheet rather than the previous one served back.
 */
data class CenterCollectionSheetKey(
    /** The centre's server id. */
    val centerId: Long,
    /** The meeting calendar's id. */
    val calendarId: Long,
    /** Date of the transaction. */
    val transactionDate: String?,
    /** Pattern the dates are written in. */
    val dateFormat: String,
    /** Locale the dates and numbers are written in. */
    val locale: String,
) {
    /** Builds keys from a payload. */
    companion object {
        /** The key of the sheet [payload] generates — or, for a save body, the sheet it saved. */
        fun of(centerId: Long, payload: Payload) = CenterCollectionSheetKey(
            centerId = centerId,
            calendarId = payload.calendarId,
            transactionDate = payload.transactionDate,
            dateFormat = payload.dateFormat,
            locale = payload.locale,
        )
    }
}

/**
 * A generated center sheet. POST-shaped, but a READ: the body only selects which sheet. Cached so
 * `CenterCommandRepository` can record a saved sheet's outcome against the same row.
 */
@StoreProvider(id = "centerCollectionSheet", ttl = "12h")
@CacheKey(fn = "forKey", key = "centerCollectionSheet:{key}", params = ["key:String"])
fun provideCenterCollectionSheetStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<CenterCollectionSheetKey, CollectionSheet> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterCollectionSheet.forKey(key.toString()) },
    fetch = { key ->
        centerApi.getCollectionSheet(
            centerId = key.centerId,
            payload = Payload().apply {
                calendarId = key.calendarId
                transactionDate = key.transactionDate
                dateFormat = key.dateFormat
                locale = key.locale
            },
        )
    },
)

/**
 * Store reading a centre's saved meeting place (`centre_pinpoint_location`). Cached per centre, so Home's distance
 * and Directions work offline once read; a tenant without the table answers 404 and the place stays unknown.
 */
@StoreProvider(id = "centerGetCentrePinpointLocations", ttl = "24h")
@CacheKey(fn = "forKey", key = "centerGetCentrePinpointLocations:{key}", params = ["key:String"])
fun provideGetCentrePinpointLocationsStore(
    centerApi: CenterApi,
    cache: ApiResponseCacheDao,
): Store<Int, List<CentreLocation>> = cachedRead(
    dao = cache,
    keyOf = { key -> AppCacheKeys.CenterGetCentrePinpointLocations.forKey(key.toString()) },
    fetch = { key -> centerApi.getCentrePinpointLocations(centerId = key) },
)
