#!/usr/bin/env bash
#
# Copyright 2026 Mifos Initiative
#
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at https://mozilla.org/MPL/2.0/.
#
# See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
#
# Deferred generated pages for `refresh.sh --check`.
#
# A generated page can be out of step for a reason a PR cannot fix in itself — the page needs a
# different review than the code that moved it, and lands in its own PR. The fork-owned list
# `app-profile/docs-check-deferred.tsv` names such pages, one per line:
#   <path under docs/><TAB><reason, naming the PR or ticket that brings it in step>
#
# For each listed page `--check` keeps the COMMITTED copy in place of the regenerated one, so the rest
# of the tree is still checked, and it always prints what it deferred and why — a deferral is never
# silent. A listed page that is already in step is reported too, so its line gets removed.
#
#   docs_apply_deferrals <committed-snapshot-docs-dir> <regenerated-docs-dir> [<list-file>]

docs_apply_deferrals() {
  local snap="$1" docs="$2" list="${3:-app-profile/docs-check-deferred.tsv}" path reason
  [ -f "$list" ] || return 0
  while IFS=$'\t' read -r path reason || [ -n "$path" ]; do
    case "$path" in ''|'#'*) continue ;; esac
    path="${path#docs/}"
    if [ ! -f "$snap/$path" ]; then
      echo "docs-refresh --check: deferred entry names a page that does not exist: docs/$path" >&2
      continue
    fi
    if cmp -s "$snap/$path" "$docs/$path"; then
      echo "docs-refresh --check: docs/$path is in step — remove it from $list"
    else
      echo "docs-refresh --check: DEFERRED docs/$path — ${reason:-no reason given}"
      cp "$snap/$path" "$docs/$path"
    fi
  done < "$list"
}
