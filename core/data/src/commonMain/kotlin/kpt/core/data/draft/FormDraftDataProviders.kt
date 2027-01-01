/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.draft

import kpt.core.base.data.annotation.DataProvider
import kpt.core.base.database.infra.dao.DraftDao
import kpt.core.base.store.submit.draft.FormDraftRepository
import kpt.core.base.store.submit.draft.RoomFormDraftRepository

/**
 * The one [FormDraftRepository] every form's `FormDraftSlot` is built over — resume-only
 * ("Save & exit") and server-refused drafts, kept in the same `framework_submit_drafts` table the
 * offline outboxes use, so Sync & Drafts lists them unchanged.
 *
 * `forms` is empty on purpose: `observeAll()` is the per-form lister a dedicated drafts screen
 * would use, and the template's Sync & Drafts screen reads `DraftInventory` instead. A fork that
 * wants a "My drafts" surface passes its form keys here.
 */
@DataProvider
fun provideFormDraftRepository(dao: DraftDao): FormDraftRepository =
    RoomFormDraftRepository(dao = dao, forms = emptyList())
