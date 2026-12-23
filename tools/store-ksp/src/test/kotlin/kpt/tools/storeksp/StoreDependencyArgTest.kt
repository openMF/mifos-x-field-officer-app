/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.tools.storeksp

import kotlin.test.Test
import kotlin.test.assertEquals

class StoreDependencyArgTest {

    @Test
    fun anUnqualifiedDependencyResolvesByType() {
        assertEquals("dao = get()", storeDependencyArg("dao", qualifier = null))
    }

    @Test
    fun aFromQualifierDependencyResolvesByName() {
        // A store fetching from the self-service endpoint of an API served by several access points
        // (`@ApiBinding("main", "selfservice")`) must get THAT binding, not the default one.
        assertEquals(
            "clientService = get(named(\"selfservice\"))",
            storeDependencyArg("clientService", qualifier = "selfservice"),
        )
    }

    @Test
    fun aGlobalStoreBindsItsProviderResultDirectly() {
        // The default (scope = Global): no decorator — the provider's result is the binding.
        assertEquals(
            "single(AppStoreRegistry.Loans) { provideLoanStore(api = get(), dao = get()) }",
            storeBindingLine("Loans", "provideLoanStore", "api = get(), dao = get()", ownerScoped = false),
        )
    }

    @Test
    fun anOwnerScopedStoreIsBoundBehindOwnerScopedStore() {
        // scope = Owner: store-ksp wraps the provider in OwnerScopedStore(owner = get(), byOwner = …)
        // so records-scoping is injected with no hand-wiring at the provider. `owner = get()` resolves
        // the fork's CurrentOwner; the wrapper presents Store<Unit, T> to features.
        assertEquals(
            "single<Store<Unit, *>>(AppStoreRegistry.Clients) { " +
                "OwnerScopedStore(owner = get(), byOwner = provideClientStore(service = get(), dao = get())) }",
            storeBindingLine("Clients", "provideClientStore", "service = get(), dao = get()", ownerScoped = true),
        )
    }
}
