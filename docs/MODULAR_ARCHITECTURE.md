# Muslim Press Club — modular architecture

## Rule
The product remains one Android app. Each department is an independent feature module with its own screens, data namespace, status, permissions and export pipeline. The dashboard is the only shared entry point; modules must not directly edit another module's data.

## Stable module IDs
The IDs in `ClubModuleRegistry` are permanent identifiers. Do not rename them casually because existing records use these IDs as keys in the legacy `club_records` preferences file.

## Data preservation
- Existing preferences (`club_records`, `club_members_v2`, `club_admin_grants_v1`, `club_history_v1`, and other current stores) must not be cleared during refactors.
- New module data belongs in `mpc_module_<module-id>_v1`.
- Migration is explicit and module-by-module. Verify counts and representative records before changing a module's screen to the new store.
- Keep the legacy store readable until a verified backup and migration are complete.

## Module boundaries
- Membership: member profiles, membership status and approvals.
- Elections: election setup, candidates, ballot, result and audit.
- Finance: income, expenses, funds, arrears and account ledger.
- Receipts: sequential receipt books, receipt states, cancellations and print/export.
- Advertising: advertiser, campaign/contract, invoices, receipts and outstanding balances.
- Attendance: meetings, member attendance, late arrival and QR logs.
- Performance: assigned work, evidence, approval and monthly/annual reports.
- Meetings, notices, news, constitution, office bearers and activities: each remains a separate department.
- Administration: role grants and per-module permissions; a stored permission slip alone is not security until every protected action enforces it.

## Current implementation status
This foundation registers module identities and provides an isolated JSON store. It does not yet claim that all existing screens have been migrated or that local admin grants enforce security. Those require separate implementation and regression checks.
