# Aturan konfigurasi Time Deposit

Perubahan ini hanya memperbarui aturan di `AGENTS.md`.

```diff
diff --git a/AGENTS.md b/AGENTS.md
--- a/AGENTS.md
+++ b/AGENTS.md
@@ -34,3 +34,8 @@
 - Before changing code, search all project modules and relevant source sets for callers, implementations, configuration, and legacy or duplicate paths related to the change. Follow each affected entry point through its dependencies and external contracts. Inspect test source and fixtures where they reference changed code.
 - Before finishing, repeat the cross-check against the final diff. Verify imports, method signatures, dependency declarations, Spring registration and injection, applicable configuration, payloads, and success, failure, and cleanup paths. Check that removed APIs have no remaining callers. Fix any inconsistencies found and state any behavior that static inspection cannot confirm.
 - For every change to this project, including changes to these instructions, generate a local Markdown file containing a complete GitHub-style diff preview. Include every added, modified, renamed, or deleted project file. Store the Markdown at the root of `~/Github/oskhar`, verify the file exists and covers the final changes, and link its exact path in the final response. Keep secrets and credentials out of the preview. Do not push or upload it.
+
+## Application configuration
+
+- Manage Time Deposit application properties only in the applicable `config/id/local/`, `config/id/sit/`, or `config/id/uat/` directory. Never create or modify `application.properties` under `src/main/resources` or other resource directories. Never modify application configuration for any other profile, region, or configuration directory.
+- When analyzing integration between `new-timedeposit` and `core-timedeposit`, inspect the bootstrap configuration of `old-timedeposit` and `new-timedeposit` as read-only references. Compare how they load and resolve configuration, including profiles, property sources, and integration endpoints. The repository security policy still applies to every read.
```
