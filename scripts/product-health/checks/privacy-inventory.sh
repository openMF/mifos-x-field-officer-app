#!/usr/bin/env bash
# checks/privacy-inventory.sh — the privacy policy says only what the app does.
#
# `app-profile/privacy.yaml` is the data inventory; `legal/generate.sh` renders the privacy policy, the
# Play Data safety CSV and the App Store privacy answers from it. This check holds the inventory to the
# code, so a new endpoint, permission or consent default cannot ship while the policy says otherwise:
#
#   PI-0  the inventory is well formed (ids, storage, legal basis, referenced services)
#   PI-1  every network access point in app.yaml is a `services` row or a `not_contacted` row
#   PI-2  nothing in the inventory names an access point app.yaml no longer declares
#   PI-3  the web relay named in the inventory is the one app.yaml#network.web_cors configures
#   PI-4  every consent-based category names its app.yaml#privacy default switch
#   PI-5  the Android permissions declared match the app manifest
#   PI-6  the iOS usage descriptions declared match Info.plist
#   PI-7  every security claim is backed — `https` and `release_logging` by app.yaml, the rest by an
#         `evidence` file that exists
#   PI-8  app-content.yaml's "collects data" answer agrees with the inventory
#   PI-9  the minimum age agrees with the Play target audience
#   PI-10 every legal output — legal/output/** and the Play data-safety.csv the deploy reads — is a
#         fresh render (syncForkConfig and the pre-commit hook regenerate them; this catches a bypass)
#   PI-11 the macOS sandbox entitlements declared match cmp-desktop/mac-app-store.entitlements, and
#         each `usage_key` matches the generated macOS Info.plist (mac-privacy-infoplist.xml)
#   PI-12 the web features declared match the Permissions-Policy meta in each cmp-web index.html
#
# WHY: the hosted policy named a third-party CORS relay months after the web build moved to its own,
# and the Play answers said "no data collected" for an app that sends analytics once a user agrees.
# Both were true when written; nothing re-checked them when the code changed.
#
# Usage: privacy-inventory.sh [repo-root]   (default $HEALTH_ROOT). exit 0 PASS / 1 FAIL / 2 WARN.
set -uo pipefail
ROOT="${1:-${HEALTH_ROOT:-}}"
[ -n "$ROOT" ] || { echo "privacy-inventory: no repo root (pass one, or run via product-health.sh)"; exit 1; }

[ -f "$ROOT/app-profile/privacy.yaml" ] || {
  echo "⚠️  no app-profile/privacy.yaml — the privacy policy is not generated from a data inventory"
  echo "   → copy the template's app-profile/privacy.yaml, describe your app, run bash legal/generate.sh"
  exit 2
}
command -v ruby >/dev/null 2>&1 || { echo "ruby not available — cannot audit the data inventory"; exit 1; }
LIB="$ROOT/legal/privacy/inventory.rb"
[ -f "$LIB" ] || { echo "  ✗ PI-0 legal/privacy/inventory.rb is missing — cannot render the inventory"; exit 1; }

ruby - "$ROOT" "$LIB" <<'RUBY'
require "tmpdir"
root, lib = ARGV
require lib
PrivacyInventory::IDENTITY.each_key { |k| ENV.delete(k) }   # render exactly what the files say

fails = []
fail = ->(id, msg) { fails << "  ✗ #{id} #{msg}" }

begin
  inv = PrivacyInventory::Inventory.new(root)
rescue StandardError => e
  puts "  ✗ PI-0 app-profile/privacy.yaml does not parse: #{e.message.lines.first.strip}"; exit 1
end
app = inv.app

# PI-0 shape ------------------------------------------------------------------------------------
service_ids = inv.services.map { |s| s["id"] }
fail.("PI-0", "duplicate service id(s): #{(service_ids.tally.select { |_, n| n > 1 }.keys).join(", ")}") if service_ids.uniq.size != service_ids.size
inv.categories.each do |c|
  cid = c["id"] || "(no id)"
  %w[id name purpose storage basis retention].each { |k| fail.("PI-0", "category #{cid}: `#{k}` is missing") if c[k].to_s.strip.empty? }
  fail.("PI-0", "category #{cid}: storage must be device or service, not #{c["storage"].inspect}") unless %w[device service].include?(c["storage"])
  unless %w[consent contract legitimate_interests legal_obligation not_applicable].include?(c["basis"])
    fail.("PI-0", "category #{cid}: unknown legal basis #{c["basis"].inspect}")
  end
  if c["storage"] == "device" && c["basis"] != "not_applicable"
    fail.("PI-0", "category #{cid}: device-only data we never receive has basis not_applicable")
  end
  if c["storage"] == "service"
    fail.("PI-0", "category #{cid}: data that leaves the device needs a legal basis") if c["basis"] == "not_applicable"
    svc = Array(c["services"])
    fail.("PI-0", "category #{cid}: lists no services that receive it") if svc.empty?
    (svc - service_ids).each { |s| fail.("PI-0", "category #{cid}: service #{s} is not in `services`") }
  end
end

# PI-1 / PI-2 access points ---------------------------------------------------------------------
points = Array(app.dig("network", "access_points")).map { |p| p["id"].to_s }
covered = inv.services.map { |s| s["access_point"] }.compact.map(&:to_s)
skipped = Array(inv.data["not_contacted"])
skipped.each { |n| fail.("PI-1", "not_contacted #{n["id"]}: give a `reason`") if n["reason"].to_s.strip.empty? }
skipped_ids = skipped.map { |n| n["id"].to_s }
(points - covered - skipped_ids).each do |p|
  fail.("PI-1", "access point #{p} is not in the privacy inventory — add a `services` row (who it is, what it receives) or a `not_contacted` row with a reason")
end
((covered + skipped_ids).uniq - points).each do |p|
  fail.("PI-2", "the inventory names access point #{p}, which app.yaml does not declare — remove it")
end

# PI-3 web relay --------------------------------------------------------------------------------
cors = app.dig("network", "web_cors") || {}
mode = (cors["mode"] || "relay").to_s
relay = (cors["relay"] || "/cors").to_s
claimed = inv.web["relay"].to_s
if mode == "relay" && claimed != relay
  fail.("PI-3", "the web build relays through #{relay.inspect} (app.yaml#network.web_cors.relay) but the inventory says #{claimed.inspect}")
elsif mode == "direct" && !claimed.empty?
  fail.("PI-3", "the web build calls services directly (web_cors.mode: direct) but the inventory names relay #{claimed.inspect}")
end

# PI-4 consent defaults -------------------------------------------------------------------------
switches = app["privacy"].is_a?(Hash) ? app["privacy"] : {}
inv.consent_categories.each do |c|
  key = c["consent_setting"].to_s
  if key.empty?
    fail.("PI-4", "category #{c["id"]}: consent-based data names no `consent_setting` (the app.yaml#privacy switch)")
  elsif !switches.key?(key)
    fail.("PI-4", "category #{c["id"]}: consent_setting #{key} is not a key of app.yaml#privacy")
  elsif ![true, false].include?(switches[key])
    fail.("PI-4", "category #{c["id"]}: app.yaml#privacy.#{key} must be true or false")
  end
  fail.("PI-4", "category #{c["id"]}: say how a user changes it (`how_to_change`)") if c["how_to_change"].to_s.strip.empty?
end

# PI-5 Android permissions ----------------------------------------------------------------------
manifest = File.join(root, "cmp-android/src/main/AndroidManifest.xml")
if File.exist?(manifest)
  xml = File.read(manifest).gsub(/<!--.*?-->/m, "")
  used = xml.scan(/<uses-permission\b[^>]*>/m).reject { |t| t =~ /tools:node\s*=\s*"remove"/ }
            .map { |t| t[/android:name\s*=\s*"([^"]+)"/, 1] }.compact.uniq
  declared = inv.permissions("android").map { |p| p["id"].to_s }
  (used - declared).each { |p| fail.("PI-5", "the app requests #{p} but the inventory does not declare it") }
  (declared - used).each { |p| fail.("PI-5", "the inventory declares #{p} but the manifest does not request it") }
end

# PI-6 iOS usage descriptions -------------------------------------------------------------------
plist = File.join(root, "cmp-ios/iosApp/Info.plist")
if File.exist?(plist)
  used = File.read(plist).scan(%r{<key>(NS\w+UsageDescription)</key>}).flatten.uniq
  declared = inv.permissions("ios").map { |p| p["id"].to_s }
  (used - declared).each { |p| fail.("PI-6", "Info.plist declares #{p} but the inventory does not") }
  (declared - used).each { |p| fail.("PI-6", "the inventory declares #{p} but Info.plist does not") }
end
inv.permissions("android").chain(inv.permissions("ios")).each do |p|
  fail.("PI-6", "permission #{p["id"]}: give a `reason`") if p["reason"].to_s.strip.empty?
end

# PI-11 macOS sandbox entitlements + usage strings ----------------------------------------------
ent = File.join(root, "cmp-desktop/mac-app-store.entitlements")
if File.exist?(ent)
  xml = File.read(ent)
  # Capability entitlements are the <key>com.apple.security.*</key><true/> pairs; the identity
  # entitlements (application-identifier, team-identifier) are <string> values and are not declared.
  granted = xml.scan(%r{<key>(com\.apple\.security\.[^<]+)</key>\s*<true\s*/>}m).flatten.uniq
  declared = inv.permissions("macos").map { |p| p["id"].to_s }
  (granted - declared).each { |p| fail.("PI-11", "mac-app-store.entitlements grants #{p} but the inventory does not declare it") }
  (declared - granted).each { |p| fail.("PI-11", "the inventory declares #{p} but mac-app-store.entitlements does not grant it") }
end
plistx = File.join(root, "cmp-desktop/mac-privacy-infoplist.xml")
used_usage = File.exist?(plistx) ? File.read(plistx).scan(%r{<key>(NS\w+UsageDescription)</key>}).flatten.uniq : []
declared_usage = inv.permissions("macos").map { |p| p["usage_key"].to_s }.reject(&:empty?)
(used_usage - declared_usage).each { |p| fail.("PI-11", "the macOS Info.plist declares #{p} but no macos permission names it as `usage_key`") }
(declared_usage - used_usage).each { |p| fail.("PI-11", "a macos permission names usage_key #{p} but the macOS Info.plist (mac-privacy-infoplist.xml) does not declare it") }
inv.permissions("macos").each { |p| fail.("PI-11", "macos permission #{p["id"]}: give a `reason`") if p["reason"].to_s.strip.empty? }

# PI-12 web Permissions-Policy ------------------------------------------------------------------
declared_web = inv.permissions("web").map { |p| p["id"].to_s }.reject(&:empty?)
%w[jsMain wasmJsMain].each do |sset|
  html = File.join(root, "cmp-web/src/#{sset}/resources/index.html")
  next unless File.exist?(html)
  policy = File.read(html)[%r{<meta\s+http-equiv="Permissions-Policy"\s+content="([^"]*)"}, 1]
  if declared_web.empty?
    fail.("PI-12", "cmp-web/#{sset} index.html declares a Permissions-Policy (#{policy}) but the inventory declares no web features") if policy && !policy.strip.empty?
  elsif policy.nil?
    fail.("PI-12", "the inventory declares web features #{declared_web.join(", ")} but cmp-web/#{sset} index.html has no Permissions-Policy meta")
  else
    declared_web.each { |f| fail.("PI-12", "web feature #{f} is declared but cmp-web/#{sset} index.html Permissions-Policy does not gate it") unless policy.include?(f) }
  end
end

# PI-7 security claims --------------------------------------------------------------------------
inv.controls.each do |ctl|
  cid = ctl["id"].to_s
  fail.("PI-7", "security control #{cid}: `text` is missing") if ctl["text"].to_s.strip.empty?
  case cid
  when "https"
    Array(app.dig("network", "access_points")).each do |p|
      url = p["base_url"].to_s
      fail.("PI-7", "the policy claims HTTPS but access point #{p["id"]} is #{url}") unless url.start_with?("https://")
    end
  when "release_logging"
    level = (app.dig("network", "logging", "release") || "none").to_s
    fail.("PI-7", "the policy claims release builds do not log request contents, but network.logging.release is #{level}") if level == "body"
  else
    ev = ctl["evidence"].to_s
    if ev.empty?
      fail.("PI-7", "security control #{cid}: name the `evidence` file that implements it")
    elsif !File.exist?(File.join(root, ev))
      fail.("PI-7", "security control #{cid}: evidence #{ev} does not exist — the claim is not backed by code")
    end
  end
end

# PI-8 Play Data safety -------------------------------------------------------------------------
content = File.join(root, "app-profile/platforms/android/app-content/app-content.yaml")
if File.exist?(content)
  answer = PrivacyInventory.load_yaml(content).dig("data_safety", "collects_or_shares_data")
  unless answer == inv.collects_data?
    fail.("PI-8", "app-content.yaml#data_safety.collects_or_shares_data is #{answer.inspect}, but the inventory #{inv.collects_data? ? "sends data off the device" : "collects nothing"}")
  end
end
# (data-safety.csv itself is a rendered output, so PI-10 holds every one of its answers to the inventory.)

# PI-9 age --------------------------------------------------------------------------------------
age = inv.minimum_age
if age.nil? || !age.is_a?(Integer)
  fail.("PI-9", "minimum_age must be a whole number")
elsif age >= 18 && File.exist?(content)
  audience = PrivacyInventory.load_yaml(content)["target_audience"] || {}
  groups = Array(audience["age_groups"])
  if groups != ["18 and over"] || audience["appeals_to_children"] == true
    fail.("PI-9", "the inventory is 18+ but the Play target audience is #{groups.inspect}#{audience["appeals_to_children"] ? " and appeals to children" : ""}")
  end
end

# PI-10 rendered output is fresh ----------------------------------------------------------------
begin
  PrivacyInventory.render_all(root).each do |rel, text|
    path = File.join(root, rel)
    if !File.exist?(path)
      fail.("PI-10", "#{rel} is missing — run ./gradlew syncForkConfig (or bash legal/generate.sh)")
    elsif File.read(path) != text
      fail.("PI-10", "#{rel} is stale or hand-edited — run ./gradlew syncForkConfig (or bash legal/generate.sh) and commit the result")
    end
  end
rescue StandardError => e
  fail.("PI-10", "the inventory does not render: #{e.message}")
end

if fails.empty?
  puts "  ✓ privacy inventory matches the code (#{inv.categories.size} categories, #{inv.services.size} services, #{points.size} access points)"
  exit 0
end
puts fails
exit 1
RUBY
