# Migrasi Teller ID dan aturan verifikasi statis

Download advice pada jalur inquiry rekening, inquiry suku bunga, dan kedua jalur rollover memakai klien JSON yang sama. Aplikasi mendaftarkan klien melalui `@Import`. Converter JSON menggunakan mapper lokal agar registrasi klien tidak memerlukan bean `ObjectMapper` aplikasi.

Setiap lease yang berhasil diperoleh memicu release di blok `finally`. Perintah release yang gagal dicatat tanpa mengganti hasil atau error operasi utama. API Teller lama dengan operasi G/R dihapus.

Verifikasi terbatas pada pemeriksaan statis terhadap pemanggil, wiring Spring, konfigurasi, kontrak request/response, dan alur cleanup. Aplikasi, build, dan unit test tidak dijalankan. Status startup dan endpoint belum diverifikasi. Diff dinormalisasi ke LF untuk tampilan Markdown.

## `AGENTS.md`

```diff
diff --git a/AGENTS.md b/AGENTS.md
--- a/AGENTS.md
+++ b/AGENTS.md
@@ -25,3 +25,12 @@
 - Respect filesystem sandbox restrictions.
 - Do not request elevated permissions.
 - Do not bypass security controls.
+
+## Mandatory AI verification and change records
+
+These rules apply to every AI agent and sub-agent working anywhere in this repository.
+
+- Use static inspection only. Never start, deploy, or run the application or its components. Never execute unit, integration, smoke, or manual tests, send test requests, or invoke builds or scripts that execute project code. Source reads, searches, edits, and diff inspection are permitted.
+- Before changing code, search all project modules and relevant source sets for callers, implementations, configuration, and legacy or duplicate paths related to the change. Follow each affected entry point through its dependencies and external contracts. Inspect test source and fixtures where they reference changed code.
+- Before finishing, repeat the cross-check against the final diff. Verify imports, method signatures, dependency declarations, Spring registration and injection, applicable configuration, payloads, and success, failure, and cleanup paths. Check that removed APIs have no remaining callers. Fix any inconsistencies found and state any behavior that static inspection cannot confirm.
+- For every change to this project, including changes to these instructions, generate a local Markdown file containing a complete GitHub-style diff preview. Include every added, modified, renamed, or deleted project file. Store the Markdown at the root of `~/Github/oskhar`, verify the file exists and covers the final changes, and link its exact path in the final response. Keep secrets and credentials out of the preview. Do not push or upload it.
```

## `new-timedeposit/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java b/new-timedeposit/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
@@ -1,6 +1,7 @@
 package com.ocbc.ms;
 
 import com.ocbc.ms.audit.sdk.config.EnableCommonAuditSdk;
+import com.ocbc.ms.deposit.client.TellerResourceClient;
 import com.ocbc.ms.lib.its.core.config.EnableCommonITS;
 import com.ocbc.ms.lib.its.monitor.config.EnableITSMonitor;
 import com.ocbc.ms.utility.core.EnableUtilityCore;
@@ -9,10 +10,12 @@
 import org.springframework.boot.autoconfigure.SpringBootApplication;
 import org.springframework.boot.autoconfigure.domain.EntityScan;
 import org.springframework.context.annotation.ComponentScan;
+import org.springframework.context.annotation.Import;
 import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
 import org.springframework.transaction.annotation.EnableTransactionManagement;
 
 @SpringBootApplication
+@Import(TellerResourceClient.class)
 @ComponentScan(basePackages = {
 		"com.ocbc.ms.lib.locale",
 		"com.ocbc.ms.core",
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java
@@ -1,13 +1,12 @@
 package com.ocbc.ms.deposit.client;
 
-import com.fasterxml.jackson.databind.ObjectMapper;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
+import lombok.extern.slf4j.Slf4j;
 import org.apache.commons.lang3.StringUtils;
 import org.springframework.beans.factory.annotation.Value;
 import org.springframework.http.MediaType;
 import org.springframework.http.client.JdkClientHttpRequestFactory;
 import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
-import org.springframework.stereotype.Component;
 import org.springframework.web.client.ResourceAccessException;
 import org.springframework.web.client.RestClient;
 import org.springframework.web.client.RestClientException;
@@ -16,14 +15,14 @@
 import java.time.Duration;
 import java.util.Optional;
 
-@Component
+@Slf4j
 public class TellerResourceClient {
 
     private static final String RESOURCE_PATH = "/v1/internal/teller-resource";
+    private static final String EMPTY_TELLER_ID = "0000000";
     private final RestClient client;
 
     public TellerResourceClient(
-            ObjectMapper mapper,
             @Value("${com.ocbc.ms.endpoint.ms-reference-data-command-corp:http://ms-reference-data-command-corp:8080}")
             String endpoint) {
         HttpClient transport = HttpClient.newBuilder()
@@ -37,7 +36,7 @@
                 .requestFactory(factory)
                 .messageConverters(converters -> {
                     converters.clear();
-                    converters.add(new MappingJackson2HttpMessageConverter(mapper));
+                    converters.add(new MappingJackson2HttpMessageConverter());
                 })
                 .defaultStatusHandler(status -> !status.is2xxSuccessful(), (request, response) -> {
                     throw new BaseServiceException("teller-0003",
@@ -57,18 +56,22 @@
         if (!Boolean.TRUE.equals(response.available()) || StringUtils.isBlank(response.tellerId())) {
             throw new BaseServiceException("teller-0003", "Invalid teller acquire response", null);
         }
-        return Optional.of(response.tellerId());
+        return Optional.of(response.tellerId())
+                .filter(id -> !EMPTY_TELLER_ID.equals(id.trim()));
     }
 
-    public boolean releaseTeller(String tellerId) {
+    public void releaseTeller(String tellerId) {
         if (StringUtils.isBlank(tellerId)) {
             throw new BaseServiceException("teller-0001", "Teller ID is required for release", null);
         }
-        ReleaseResponse response = post("/release", new ReleaseRequest(tellerId), ReleaseResponse.class);
-        if (response.released() == null) {
-            throw new BaseServiceException("teller-0003", "Invalid teller release response", null);
+        try {
+            ReleaseResponse response = post("/release", new ReleaseRequest(tellerId), ReleaseResponse.class);
+            if (!Boolean.TRUE.equals(response.released())) {
+                log.warn("Teller resource service did not confirm lease release");
+            }
+        } catch (BaseServiceException exception) {
+            log.error("Could not release teller lease ({})", exception.getCode());
         }
-        return response.released();
     }
 
     private <T> T post(String path, Object request, Class<T> responseType) {
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/constant/TimeDepositConstants.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/constant/TimeDepositConstants.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/constant/TimeDepositConstants.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/constant/TimeDepositConstants.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/constant/TimeDepositConstants.java
@@ -141,8 +141,6 @@
             "DRAFT", TransactionStatusType.PROCESSING,
             "PENDING_APPROVAL", TransactionStatusType.PROCESSING
     );
-    public static final String APP_TELLER_ID_GET = "G";
-    public static final String APP_TELLER_ID_RELEASE = "R";
     public static final String ACCOUNT_TYPE_ERROR = "01002";
     public static final String BRANCH_NO_VALIDATION_ERROR = "01559";
     public static final String BRANCH_DETAIL_VALIDATION_ERROR = "01004";
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java
@@ -1,14 +1,13 @@
 package com.ocbc.ms.deposit.integration.rollover;
 
 import com.ocbc.ms.core.bean.RequestHeader;
-import com.ocbc.ms.deposit.constant.TimeDepositConstants;
+import com.ocbc.ms.deposit.client.TellerResourceClient;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
 import com.ocbc.ms.deposit.model.dto.RateNumberDTO;
 import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
 import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
 import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
 import com.ocbc.ms.deposit.repository.RateNumberRepository;
-import com.ocbc.ms.deposit.repository.TellerIdRepository;
 import com.ocbcnisp.velocity.busconnect.common.beans.BaseAccount;
 import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainChangeCoreData;
 import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainSpecialRateCoreData;
@@ -41,7 +40,7 @@
 public class RolloverCoreExecution {
     private final RolloverCoreClient client;
     private final RolloverMaintenanceStore store;
-    private final TellerIdRepository tellers;
+    private final TellerResourceClient tellerResourceClient;
     private final RateNumberRepository rateNumbers;
 
     @Transactional
@@ -100,7 +99,7 @@
 
             store.record(groupId, approved, maintenance, relation);
         } finally {
-            tellers.getTellerId(TimeDepositConstants.APP_TELLER_ID_RELEASE, teller, 0);
+            tellerResourceClient.releaseTeller(teller);
         }
     }
 
@@ -110,16 +109,13 @@
         try {
             return readDetail(header, teller, endpoint, accountKey(number, "T"));
         } finally {
-            tellers.getTellerId(TimeDepositConstants.APP_TELLER_ID_RELEASE, teller, 0);
+            tellerResourceClient.releaseTeller(teller);
         }
     }
 
     private String acquireTeller() {
-        String teller = tellers.getTellerId(TimeDepositConstants.APP_TELLER_ID_GET, "", 0);
-        if (teller == null) {
-            throw new IllegalStateException("No teller available for rollover");
-        }
-        return teller;
+        return tellerResourceClient.acquireTeller(0)
+                .orElseThrow(() -> new IllegalStateException("No teller available for rollover"));
     }
 
     private BaseAccount accountKey(String number, String type) {
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/repository/TellerIdRepository.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/repository/TellerIdRepository.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/repository/TellerIdRepository.java
deleted file mode 100644
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/repository/TellerIdRepository.java
+++ /dev/null
@@ -1,6 +0,0 @@
-package com.ocbc.ms.deposit.repository;
-;
-
-public interface TellerIdRepository {
-    public String getTellerId(String type, String tellerId, Integer onfxBit);
-}
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/InterestRateService.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/InterestRateService.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/InterestRateService.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/InterestRateService.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/InterestRateService.java
@@ -2,6 +2,7 @@
 
 import com.ocbc.ms.core.bean.RequestHeader;
 import com.ocbc.ms.deposit.constant.CommonConstants;
+import com.ocbc.ms.deposit.client.TellerResourceClient;
 import com.ocbc.ms.deposit.constant.TimeDepositConstants;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
 import com.ocbc.ms.deposit.integration.tibco.TibcoMasterRateClient;
@@ -16,7 +17,6 @@
 import com.ocbc.ms.deposit.model.response.InterestRateInquiryResponse;
 import com.ocbc.ms.deposit.repository.RateNumberRepository;
 import com.ocbc.ms.deposit.repository.TDSpecialRateRepository;
-import com.ocbc.ms.deposit.repository.TellerIdRepository;
 import com.ocbc.ms.deposit.repository.entity.TDSpecialRate;
 import com.ocbc.ms.deposit.specification.TDSpecialRateSpecification;
 import com.ocbc.ms.utility.core.service.RequestSynchronizationManager;
@@ -40,7 +40,7 @@
 
     private final InterestRateValidationService validationService;
     private final RateNumberRepository rateNumberRepository;
-    private final TellerIdRepository tellerIdRepository;
+    private final TellerResourceClient tellerResourceClient;
     private final TibcoMasterRateClient tibcoMasterRateClient;
     private final RequestSynchronizationManager requestSynchronizationManager;
     private final TDSpecialRateRepository tdSpecialRateRepository;
@@ -63,10 +63,8 @@
         validationService.validateRateNumber(rateNumberDTO, request);
 
         // Step 4: Call TIBCO
-        String tellerId = tellerIdRepository.getTellerId(TimeDepositConstants.APP_TELLER_ID_GET, "", 0);
-        if (StringUtils.isBlank(tellerId)) {
-            throw new IllegalStateException("No teller ID available");
-        }
+        String tellerId = tellerResourceClient.acquireTeller(0)
+                .orElseThrow(() -> new IllegalStateException("No teller ID available"));
 
         TibcoMasterRateResult tibcoResult;
         try {
@@ -76,7 +74,7 @@
                     tellerId
             );
         } finally {
-            tellerIdRepository.getTellerId(TimeDepositConstants.APP_TELLER_ID_RELEASE, tellerId, 0);
+            tellerResourceClient.releaseTeller(tellerId);
         }
 
         // Step 5: Build response
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/TimeDepositDownloadAdviceService.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/TimeDepositDownloadAdviceService.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/TimeDepositDownloadAdviceService.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/TimeDepositDownloadAdviceService.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/TimeDepositDownloadAdviceService.java
@@ -9,6 +9,7 @@
 import com.ocbc.ms.deposit.client.*;
 import com.ocbc.ms.deposit.constant.AppConstant;
 import com.ocbc.ms.deposit.constant.HeaderConstants;
+import com.ocbc.ms.deposit.client.TellerResourceClient;
 import com.ocbc.ms.deposit.constant.TimeDepositConstants;
 import com.ocbc.ms.deposit.exception.TDValidationException;
 import com.ocbc.ms.deposit.model.dto.*;
@@ -17,7 +18,6 @@
 import com.ocbc.ms.deposit.model.request.CoreTimeDepositAccountInquiryRequest;
 import com.ocbc.ms.deposit.model.response.AccountInquiryListResponse;
 import com.ocbc.ms.deposit.model.response.CoreTimeDepositAccountInquiryResponse;
-import com.ocbc.ms.deposit.repository.TellerIdRepository;
 import com.ocbc.ms.deposit.util.Constants;
 import com.ocbc.ms.lib.alerts.core.service.cfoflow.utils.ValidateUtils;
 import com.ocbc.ms.lib.audit.model.dto.AuditLogDTO;
@@ -42,7 +42,7 @@
 @RequiredArgsConstructor
 public class TimeDepositDownloadAdviceService {
 
-    private final TellerIdRepository tellerIdRepository;
+    private final TellerResourceClient tellerResourceClient;
 
     private static final String P_USER_ID = "P_USER_ID";
     private static final String P_COUNTRY = "P_COUNTRY";
@@ -131,11 +131,8 @@
             timeDepositAdviceDto.setFromStatuses(true);
         } else {
 
-            String tellerId = tellerIdRepository.getTellerId(TimeDepositConstants.APP_TELLER_ID_GET, "", 0);
-
-            if (StringUtils.isBlank(tellerId)) {
-                throw new IllegalStateException("No teller ID available");
-            }
+            String tellerId = tellerResourceClient.acquireTeller(0)
+                    .orElseThrow(() -> new IllegalStateException("No teller ID available"));
 
             CoreTimeDepositAccountInquiryResponse coreTimeDepositAccountInquiryResponse;
 
@@ -143,7 +140,7 @@
                 CoreTimeDepositAccountInquiryRequest requestToBc= CoreTimeDepositAccountInquiryRequest.builder().accountNoComp(timeDepositOpeningDTO.getDebitAcctNo()).accountType(AccountType.valueOf(timeDepositOpeningDTO.getDebitAcctType()).getOtsAccountType()).build();
                 coreTimeDepositAccountInquiryResponse =  bcAccountDetailClient.getCoreDepositAccountInquiry(requestToBc, tellerId, requestHeader);
             } finally {
-                tellerIdRepository.getTellerId(TimeDepositConstants.APP_TELLER_ID_RELEASE, tellerId, 0);
+                tellerResourceClient.releaseTeller(tellerId);
             }
 
 
```

## `new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java`

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java
deleted file mode 100644
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java
+++ /dev/null
@@ -1,40 +0,0 @@
-package com.ocbc.ms.deposit.service.impl;
-
-import com.ocbc.ms.deposit.client.TellerResourceClient;
-import com.ocbc.ms.deposit.repository.TellerIdRepository;
-import lombok.RequiredArgsConstructor;
-import lombok.extern.slf4j.Slf4j;
-import org.apache.commons.lang3.StringUtils;
-import org.springframework.stereotype.Repository;
-
-import static com.ocbc.ms.deposit.constant.TimeDepositConstants.APP_TELLER_ID_RELEASE;
-
-@Slf4j
-@Repository
-@RequiredArgsConstructor
-public class TellerIdRepositoryImpl implements TellerIdRepository {
-
-    private static final String LEGACY_EMPTY_TELLER_ID = "0000000";
-
-    private final TellerResourceClient tellerResourceClient;
-
-    @Override
-    public String getTellerId(String type, String tellerId, Integer onfxBit) {
-        if (APP_TELLER_ID_RELEASE.equals(type)) {
-            try {
-                if (!tellerResourceClient.releaseTeller(tellerId)) {
-                    log.warn("Teller resource service did not release the lease");
-                }
-            } catch (RuntimeException exception) {
-                log.error("Could not release teller lease ({})", exception.getClass().getSimpleName());
-            }
-            // Preserve the legacy release return value. The service reports release as a boolean.
-            return LEGACY_EMPTY_TELLER_ID;
-        }
-
-        return tellerResourceClient.acquireTeller(onfxBit)
-                .filter(StringUtils::isNotBlank)
-                .filter(id -> !LEGACY_EMPTY_TELLER_ID.equals(id.trim()))
-                .orElse(null);
-    }
-}
```
