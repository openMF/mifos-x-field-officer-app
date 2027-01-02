# legal/privacy/inventory.rb — reads app-profile/privacy.yaml (+ the identity in app.yaml) and renders
# everything a store or a regulator reads from it: the privacy policy, the terms, the Play Data safety
# CSV and the App Store privacy answers. ONE reader, used by `./gradlew syncForkConfig`, the pre-commit
# hook, legal/generate.sh and the privacy-inventory product-health check, so the documents and the
# check can never parse the inventory differently — and nobody has to remember to regenerate them.
#
# Usage (from the repo root):
#   ruby legal/privacy/inventory.rb sync <repo-root>                 # write every legal output in place
#   ruby legal/privacy/inventory.rb render <repo-root> <output-dir>  # render into another directory
require "yaml"
require "erb"
require "csv"
require "json"
require "fileutils"

module PrivacyInventory
  HERE = File.expand_path(__dir__)

  # Identity values read from app.yaml, each overridable by the env var legal/generate.sh has always
  # honoured (CI can render without an app-profile edit).
  IDENTITY = {
    "APP_NAME" => %w[identity app_name],
    "APP_ID" => %w[identity app_id],
    "COMPANY_NAME" => %w[legal company_name],
    "JURISDICTION" => %w[legal jurisdiction],
    "EFFECTIVE_DATE" => %w[legal effective_date],
    "LEGAL_CONTACT_EMAIL" => %w[legal contact_email],
    "ORG_NAME" => %w[org name],
    "ORG_EMAIL" => %w[org email],
    "APP_WEBSITE" => %w[org marketing_url],
    "SUPPORT_URL" => %w[org support_url],
    "PRIVACY_POLICY_URL" => %w[org privacy_url],
  }.freeze

  # Parses a YAML file (aliases allowed: app.yaml uses anchors).
  def self.load_yaml(path)
    text = File.read(path)
    YAML.respond_to?(:unsafe_load) ? YAML.unsafe_load(text) : YAML.load(text)
  end

  # The parsed inventory plus the identity it renders with.
  class Inventory
    attr_reader :root, :data, :app, :identity

    # Loads the inventory and app.yaml under `root`; identity values honour env overrides.
    def initialize(root)
      @root = root
      inventory = File.join(root, "app-profile/privacy.yaml")
      @has_inventory = File.exist?(inventory)
      @data = @has_inventory ? (PrivacyInventory.load_yaml(inventory) || {}) : {}
      app_path = File.join(root, "app-profile/app.yaml")
      @app = File.exist?(app_path) ? (PrivacyInventory.load_yaml(app_path) || {}) : {}
      @identity = IDENTITY.to_h do |env, keys|
        from_env = ENV[env].to_s
        [env, from_env.empty? ? @app.dig(*keys).to_s : from_env]
      end
      @identity["COMPANY_NAME"] = @identity["ORG_NAME"] if @identity["COMPANY_NAME"].empty?
      @identity["LEGAL_CONTACT_EMAIL"] = @identity["ORG_EMAIL"] if @identity["LEGAL_CONTACT_EMAIL"].empty?
      @identity["APP_PROJECT_NAME"] = ENV["APP_PROJECT_NAME"].to_s.then { |v| v.empty? ? project_name : v }
    end

    # True when the fork has a data inventory; without one the policy renders from its own template.md.
    def inventory?
      @has_inventory
    end

    # Identity values every legal document needs, by variable name, that are empty.
    def missing_identity
      %w[APP_NAME COMPANY_NAME JURISDICTION EFFECTIVE_DATE LEGAL_CONTACT_EMAIL].select { |k| identity[k].empty? }
    end

    # `${VAR}` in a legal template replaced by its identity value. Only the known names are touched —
    # a legal text is full of `$` and braces, so a blanket substitution would corrupt it.
    def substitute(text)
      text.gsub(/\$\{([A-Z_]+)\}/) { identity.key?(Regexp.last_match(1)) ? identity[Regexp.last_match(1)] : Regexp.last_match(0) }
    end

    # The Gradle root project name (`fork.project.name`), the one identity value not in app.yaml.
    def project_name
      props = File.join(root, "gradle.properties")
      return "" unless File.exist?(props)
      File.foreach(props).map { |l| l[/\Afork\.project\.name\s*=\s*(.*?)\s*\z/, 1] }.compact.first.to_s
    end

    # Every data category, as declared.
    def categories
      Array(data["categories"])
    end
    # Every service the app talks to, as declared.
    def services
      Array(data["services"])
    end
    # Categories that never leave the device.
    def device_categories
      categories.select { |c| c["storage"] == "device" }
    end
    # Categories sent to a service (what the stores call "collected").
    def sent_categories
      categories.reject { |c| c["storage"] == "device" }
    end
    # Sent categories that need the user's consent.
    def consent_categories
      sent_categories.select { |c| c["basis"] == "consent" }
    end
    # Security measures the policy may claim.
    def controls
      Array(data["security_controls"])
    end
    # True when the security control `id` is declared.
    def control?(id)
      controls.any? { |c| c["id"] == id }
    end
    # True when any category leaves the device.
    def collects_data?
      !sent_categories.empty?
    end
    # Who is responsible: address, grievance officer, DPO, representatives.
    def controller
      data["controller"] || {}
    end
    # Statements that hold for every category (no sale, no tracking, …).
    def commitments
      data["commitments"] || {}
    end
    # Youngest intended user.
    def minimum_age
      data["minimum_age"]
    end
    # Whether the app has user accounts: none, optional or required.
    def accounts
      data["accounts"].to_s
    end
    # Permissions declared for `platform` (android or ios).
    def permissions(platform)
      Array(data.dig("permissions", platform))
    end
    # The web build's relay settings.
    def web
      data["web"] || {}
    end
    # The service row with this id, or nil.
    def service(id)
      services.find { |s| s["id"] == id }
    end
    # The privacy contact (India's grievance officer): the declared one, else the app's own legal identity —
    # so a copy of the template's inventory never names another organisation's contact.
    def grievance_officer
      declared = controller["grievance_officer"] || {}
      name = declared["name"].to_s.strip
      email = declared["email"].to_s.strip
      {
        "name" => name.empty? ? "Privacy team, #{identity["COMPANY_NAME"]}" : name,
        "email" => email.empty? ? identity["LEGAL_CONTACT_EMAIL"] : email,
      }
    end
    # Where privacy requests go: the grievance officer, else the legal contact.
    def contact_email
      grievance_officer["email"]
    end
    # Days within which requests are answered.
    def response_days
      (data.dig("requests", "response_days") || 30).to_i
    end

    # The starting state of a consent category, from app.yaml#privacy (ABSENT = off).
    def consent_default_on?(category)
      app.dig("privacy", category["consent_setting"].to_s) == true
    end

    # Services that process data abroad under a named safeguard.
    def transfer_services
      services.select { |s| s["transfer_safeguard"] }
    end

    # The privacy policy, as Markdown.
    def render_policy
      template = File.read(File.join(HERE, "../privacy-policy/policy.md.erb"))
      ERB.new(template, trim_mode: "-").result(binding)
    end

    # The Play Console Data safety import CSV, filled in from the inventory. `skeleton` is the
    # questionnaire Play exports (every question, no answers); unknown ids raise, so a typo in the
    # inventory fails the render instead of silently dropping an answer.
    def render_play_csv(skeleton)
      rows = CSV.parse(File.read(skeleton))
      header, body = rows.first, rows.drop(1)
      body.each { |r| r[2] = nil }
      set = lambda do |qid, rid, value|
        row = body.find { |r| r[0] == qid && r[1].to_s == rid.to_s }
        raise "Play Data safety: no question #{qid} / #{rid.inspect} in #{skeleton}" unless row
        row[2] = value.to_s
      end

      set.call("PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA", nil, collects_data?)
      set.call("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_NONE", true) if accounts == "none"
      if collects_data?
        set.call("PSL_DATA_COLLECTION_ENCRYPTED_IN_TRANSIT", nil, control?("https"))
        set.call("PSL_SUPPORT_DATA_DELETION_BY_USER", "DATA_DELETION_YES", true)
        url = identity["PRIVACY_POLICY_URL"]
        set.call("PSL_DATA_DELETION_URL", nil, url) unless url.empty?
      end

      play_types.each do |type, use|
        group = body.find { |r| r[0].start_with?("PSL_DATA_TYPES_") && r[1] == type }
        raise "Play Data safety: unknown data type #{type}" unless group
        set.call(group[0], type, true)
        prefix = "PSL_DATA_USAGE_RESPONSES:#{type}"
        set.call("#{prefix}:PSL_DATA_USAGE_COLLECTION_AND_SHARING", "PSL_DATA_USAGE_ONLY_COLLECTED", true)
        set.call("#{prefix}:PSL_DATA_USAGE_EPHEMERAL", nil, false)
        control = use[:optional] ? "PSL_DATA_USAGE_USER_CONTROL_OPTIONAL" : "PSL_DATA_USAGE_USER_CONTROL_REQUIRED"
        set.call("#{prefix}:DATA_USAGE_USER_CONTROL", control, true)
        use[:purposes].each { |p| set.call("#{prefix}:DATA_USAGE_COLLECTION_PURPOSE", p, true) }
      end
      CSV.generate { |csv| ([header] + body).each { |r| csv << r } }
    end

    # Play data type → { purposes, optional }. A type collected by several categories takes the union
    # of their purposes, and is optional only if every one of them is.
    def play_types
      sent_categories.each_with_object({}) do |c, acc|
        Array(c.dig("play", "data_types")).each do |t|
          use = (acc[t] ||= { purposes: [], optional: true })
          use[:purposes] |= Array(c.dig("play", "purposes"))
          use[:optional] &&= c["basis"] == "consent"
        end
      end
    end

    # App Store data type → purposes, from every sent category.
    def apple_types
      sent_categories.each_with_object({}) do |c, acc|
        Array(c.dig("apple", "data_types")).each do |t|
          (acc[t] ||= []).concat(Array(c.dig("apple", "purposes"))).uniq!
        end
      end
    end

    # The App Store privacy labels in the JSON fastlane's `upload_app_privacy_details_to_app_store`
    # reads: one entry per data type with its purposes and protection, or DATA_NOT_COLLECTED.
    def render_apple_privacy_json
      entries = apple_types.map do |type, purposes|
        category = APPLE_DATA_TYPES.fetch(type) { raise "App Store privacy: unknown data type #{type.inspect}" }
        ids = purposes.map { |p| APPLE_PURPOSES.fetch(p) { raise "App Store privacy: unknown purpose #{p.inspect}" } }
        protections = [commitments["tracking"] == false ? nil : "DATA_USED_TO_TRACK_YOU",
                       linked?(type) ? "DATA_LINKED_TO_YOU" : "DATA_NOT_LINKED_TO_YOU"].compact
        { "category" => category, "purposes" => ids, "data_protections" => protections }
      end
      entries = [{ "data_protections" => ["DATA_NOT_COLLECTED"] }] if entries.empty?
      "#{JSON.pretty_generate(entries)}\n"
    end

    # True when any category collecting Apple data type `type` declares it linked to the user's identity.
    def linked?(type)
      sent_categories.any? { |c| Array(c.dig("apple", "data_types")).include?(type) && c.dig("apple", "linked") == true }
    end

    # The Play and App Store privacy answers, as Markdown.
    def render_store_answers
      template = File.read(File.join(HERE, "store-answers.md.erb"))
      ERB.new(template, trim_mode: "-").result(binding)
    end
  end

  # Pipe-safe text for a Markdown table cell.
  def self.cell(text)
    text.to_s.gsub("|", "\\|").gsub(/\s+/, " ").strip
  end

  # Where the Play deploy reads the Data safety answers; also the questionnaire skeleton.
  PLAY_CSV = "app-profile/platforms/android/app-content/data-safety.csv"

  # Where syncForkConfig picks up the App Store privacy labels for each Apple store.
  APPLE_JSON = %w[
    app-profile/platforms/apple/ios/app-content/app_privacy_details.json
    app-profile/platforms/apple/macos/app-content/app_privacy_details.json
  ].freeze

  # The deployment/ copies syncForkConfig (step 6e) makes of each app-profile store answer. Written
  # here too, when they exist, so a commit that regenerates the answers (pre-commit hook) leaves no
  # stale copy behind for a lane to upload.
  DEPLOY_COPIES = {
    PLAY_CSV => ["deployment/android/app-content/data-safety.csv"],
    APPLE_JSON[0] => ["deployment/ios/appstore/metadata/app_privacy_details.json"],
    APPLE_JSON[1] => ["deployment/desktop/mac-app-store/metadata/app_privacy_details.json"],
  }.freeze

  # App Store Connect data types (as written in the inventory) → App Store Connect API ids.
  APPLE_DATA_TYPES = {
    "Name" => "NAME", "Email Address" => "EMAIL_ADDRESS", "Phone Number" => "PHONE_NUMBER",
    "Physical Address" => "PHYSICAL_ADDRESS", "Other User Contact Info" => "OTHER_USER_CONTACT_INFO",
    "Health" => "HEALTH", "Fitness" => "FITNESS", "Payment Info" => "PAYMENT_INFORMATION",
    "Credit Info" => "CREDIT_INFORMATION", "Other Financial Info" => "OTHER_FINANCIAL_INFO",
    "Precise Location" => "PRECISE_LOCATION", "Coarse Location" => "COARSE_LOCATION",
    "Sensitive Info" => "SENSITIVE_INFO", "Contacts" => "CONTACTS", "Emails or Text Messages" => "EMAILS_OR_TEXT_MESSAGES",
    "Photos or Videos" => "PHOTOS_OR_VIDEOS", "Audio Data" => "AUDIO", "Gameplay Content" => "GAMEPLAY_CONTENT",
    "Customer Support" => "CUSTOMER_SUPPORT", "Other User Content" => "OTHER_USER_CONTENT",
    "Browsing History" => "BROWSING_HISTORY", "Search History" => "SEARCH_HISTORY", "User ID" => "USER_ID",
    "Device ID" => "DEVICE_ID", "Purchase History" => "PURCHASE_HISTORY", "Product Interaction" => "PRODUCT_INTERACTION",
    "Advertising Data" => "ADVERTISING_DATA", "Other Usage Data" => "OTHER_USAGE_DATA", "Crash Data" => "CRASH_DATA",
    "Performance Data" => "PERFORMANCE_DATA", "Other Diagnostic Data" => "OTHER_DIAGNOSTIC_DATA",
    "Environment Scanning" => "ENVIRONMENT_SCANNING", "Hands" => "HANDS", "Head" => "HEAD", "Other Data Types" => "OTHER_DATA_TYPES",
  }.freeze

  # App Store Connect purposes → App Store Connect API ids.
  APPLE_PURPOSES = {
    "Third-Party Advertising" => "THIRD_PARTY_ADVERTISING", "Developer's Advertising or Marketing" => "DEVELOPERS_ADVERTISING",
    "Analytics" => "ANALYTICS", "Product Personalization" => "PRODUCT_PERSONALIZATION",
    "App Functionality" => "APP_FUNCTIONALITY", "Other Purposes" => "OTHER_PURPOSES",
  }.freeze

  # Renders every legal output, keyed by its path under the repo root. Nothing is written.
  def self.render_all(root)
    inv = Inventory.new(root)
    missing = inv.missing_identity
    raise "missing legal identity: #{missing.join(", ")} — fill the legal:/org:/identity: blocks of app-profile/app.yaml" unless missing.empty?

    outputs = {}
    if inv.inventory?
      outputs["legal/output/privacy-policy.md"] = inv.render_policy
      outputs["legal/output/store-privacy-answers.md"] = inv.render_store_answers
      skeleton = File.join(root, PLAY_CSV)
      if File.exist?(skeleton)
        csv = inv.render_play_csv(skeleton)
        outputs["legal/output/play-data-safety.csv"] = csv
        outputs[PLAY_CSV] = csv
        DEPLOY_COPIES[PLAY_CSV].each { |rel| outputs[rel] = csv if File.exist?(File.join(root, rel)) }
      end
      apple = inv.render_apple_privacy_json
      outputs["legal/output/app-privacy-details.json"] = apple
      APPLE_JSON.each do |rel|
        next unless File.exist?(File.join(root, rel))
        outputs[rel] = apple
        DEPLOY_COPIES[rel].each { |copy| outputs[copy] = apple if File.exist?(File.join(root, copy)) }
      end
    elsif File.exist?(File.join(root, "legal/privacy-policy/template.md"))
      outputs["legal/output/privacy-policy.md"] = inv.substitute(File.read(File.join(root, "legal/privacy-policy/template.md")))
    end
    terms = File.join(root, "legal/terms/template.md")
    outputs["legal/output/terms.md"] = inv.substitute(File.read(terms)) if File.exist?(terms)
    outputs
  end

  # Writes every legal output in place, creating directories as needed. Returns the paths that changed.
  def self.sync(root)
    render_all(root).filter_map do |rel, text|
      path = File.join(root, rel)
      next if File.exist?(path) && File.read(path) == text
      FileUtils.mkdir_p(File.dirname(path))
      File.write(path, text)
      rel
    end
  end
end

if $PROGRAM_NAME == __FILE__
  cmd, root, out = ARGV
  begin
    case cmd
    when "sync"
      abort "usage: ruby #{$PROGRAM_NAME} sync <repo-root>" unless root
      changed = PrivacyInventory.sync(File.expand_path(root))
      puts(changed.empty? ? "legal outputs already current" : changed.map { |p| "  ✅ #{p}" })
    when "render"
      abort "usage: ruby #{$PROGRAM_NAME} render <repo-root> <output-dir>" unless root && out
      PrivacyInventory.render_all(File.expand_path(root)).each do |rel, text|
        dest = File.join(out, rel)
        FileUtils.mkdir_p(File.dirname(dest))
        File.write(dest, text)
        puts "  ✅ #{rel}"
      end
    else
      abort "usage: ruby #{$PROGRAM_NAME} sync <repo-root> | render <repo-root> <output-dir>"
    end
  rescue StandardError => e
    abort "legal: #{e.message}"
  end
end
