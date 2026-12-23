-- The mifos-bank-1 field-officer gateway's published demo roles, in the community sheet's order:
-- adds Council member and Teller to the five already listed. Re-runnable: it sets the whole list.
update public.app_server_config
set demo_accounts = '[{"role":"Field officer","username":"fieldofficer","password":"password"},
                      {"role":"Supervisor","username":"supervisor","password":"password"},
                      {"role":"Capturist","username":"capturist","password":"password"},
                      {"role":"Control officer","username":"controlofficer","password":"password"},
                      {"role":"Council member","username":"councilmember","password":"Councilmember2026#"},
                      {"role":"Treasurer","username":"treasurer","password":"password"},
                      {"role":"Teller","username":"teller","password":"password"}]'::jsonb
where endpoint = 'apis.mifos.community' and platform_tenant_id = 'mifos-bank-1';
