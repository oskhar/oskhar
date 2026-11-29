# Diff migrasi rollover ke Core Time Deposit

Inquiry tanpa snapshot memakai `03607`. Approval mengambil data deposito dan rekening relasi langsung dari Core Time Deposit, lalu menyimpan audit di database aplikasi melalui Flyway V4.7.

Baseline file lama direkonstruksi dari perubahan yang tercatat karena workspace tidak memiliki metadata Git.

[HTML review](deposit-rollover-direct-core-diff.html) · [Unified diff lengkap](deposit-rollover-direct-core.diff) · [Panduan migrasi](../deposit-rollover-direct-core-migration.md)

## Daftar file

- [`pom.xml`](#pom-xml)
- [`config/id/local/application.properties`](#local-application-properties)
- [`config/id/sit/application.properties`](#sit-application-properties)
- [`config/id/uat/application.properties`](#uat-application-properties)
- [`README.md`](#readme-md)
- [`docs/deposit-rollover-update.md`](#deposit-rollover-update-md)
- [`src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java`](#rolloverworkflowservice-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreClient.java`](#rollovercoreclient-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java`](#rollovercoreexecution-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceStore.java`](#rollovermaintenancestore-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverRateRequestMapper.java`](#rolloverraterequestmapper-java)
- [`docs/deposit-rollover-direct-core.mmd`](#deposit-rollover-direct-core-mmd)
- [`docs/deposit-rollover-direct-core.svg`](#deposit-rollover-direct-core-svg)
- [`src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java`](#timedepositrolloverservice-java)
- [`src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java`](#timedepositrolloverservicetest-java)
- [`src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java`](#rolloverworkfloweventlistener-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceRequestMapper.java`](#rollovermaintenancerequestmapper-java)
- [`src/main/java/com/ocbc/ms/deposit/repository/TimeDepositRolloverAuditRepository.java`](#timedepositrolloverauditrepository-java)
- [`src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreHttpConfiguration.java`](#rollovercorehttpconfiguration-java)
- [`src/main/java/com/ocbc/ms/deposit/repository/entity/TimeDepositRolloverAudit.java`](#timedepositrolloveraudit-java)
- [`src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql`](#v4-7__create_time_deposit_rollover_audit-sql)

<a id="pom-xml"></a>

## `pom.xml`

```diff
diff --git a/pom.xml b/pom.xml
--- a/pom.xml
+++ b/pom.xml
@@ -127,6 +127,18 @@
     </pluginRepositories>
 
     <dependencies>
+        <!-- Legacy transaction DTOs and constructor mappings for the direct core adapter. -->
+        <dependency>
+            <groupId>com.ocbcnisp.velocity.busconnect.common</groupId>
+            <artifactId>commonlib</artifactId>
+            <version>3.0.1-u1</version>
+            <exclusions>
+                <exclusion>
+                    <groupId>*</groupId>
+                    <artifactId>*</artifactId>
+                </exclusion>
+            </exclusions>
+        </dependency>
         <dependency>
             <groupId>com.ocbc.ms</groupId>
             <artifactId>ms-reference-data-command-corp-sdk</artifactId>
```

<a id="local-application-properties"></a>

## `config/id/local/application.properties`

```diff
diff --git a/config/id/local/application.properties b/config/id/local/application.properties
--- a/config/id/local/application.properties
+++ b/config/id/local/application.properties
@@ -965,4 +965,13 @@ com.ocbc.ms.endpoint.alerts=https://alerts-subscription-corp-sg.apps.dev.ocbc.co
 alerts.endpoint.internal.subscription-detail.query=${com.ocbc.ms.endpoint.alerts}/v2/internal/subscription-detail/inquiry
 
 kafka.topic.manage-rollover=ID_OC_WF_TDRM_MNG
-kafka.topic.manage-rollover.autostart=true
\ No newline at end of file
+kafka.topic.manage-rollover.autostart=true
+
+# Direct core destinations for the Kafka TDRM approval handler.
+com.ocbc.ms.deposit.rollover.directCore.3607.uri=http://127.0.0.1:8082/account/inquiry/03607
+com.ocbc.ms.deposit.rollover.directCore.3602.uri=http://127.0.0.1:8082/account/detail/inquiry/03602
+com.ocbc.ms.deposit.rollover.directCore.3803.uri=http://127.0.0.1:8082/file/maintain/specialrate/03803
+com.ocbc.ms.deposit.rollover.directCore.3806.uri=http://127.0.0.1:8082/account/new/maintain/03806
+com.ocbc.ms.deposit.rollover.directCore.3807.uri=http://127.0.0.1:8082/file/maintain/change/03807
+com.ocbc.ms.deposit.rollover.directCore.00650.uri=http://127.0.0.1:8082/masterrate/inquiry/00650
+com.ocbc.ms.deposit.rollover.directCore.02520.uri=http://127.0.0.1:8082/relation/inquiry/02520
```

<a id="sit-application-properties"></a>

## `config/id/sit/application.properties`

```diff
diff --git a/config/id/sit/application.properties b/config/id/sit/application.properties
--- a/config/id/sit/application.properties
+++ b/config/id/sit/application.properties
@@ -966,3 +966,12 @@ ms-audit-log.domain=https://audit-log-corp-sg.apps.dev.ocbc.com
 ocbc.velocity.deposit.getUserSegementUrl=https://customer-profile-corp-sg.apps.dev.ocbc.com/v1/internal/organizations/retrieve
 com.ocbc.ms.endpoint.alerts=https://alerts-subscription-corp-sg.apps.dev.ocbc.com
 alerts.endpoint.internal.subscription-detail.query=${com.ocbc.ms.endpoint.alerts}/v2/internal/subscription-detail/inquiry
+
+# Direct core destinations for the Kafka TDRM approval handler.
+com.ocbc.ms.deposit.rollover.directCore.3607.uri=http://core-timedeposit:8080/account/inquiry/03607
+com.ocbc.ms.deposit.rollover.directCore.3602.uri=http://core-timedeposit:8080/account/detail/inquiry/03602
+com.ocbc.ms.deposit.rollover.directCore.3803.uri=http://core-timedeposit:8080/file/maintain/specialrate/03803
+com.ocbc.ms.deposit.rollover.directCore.3806.uri=http://core-timedeposit:8080/account/new/maintain/03806
+com.ocbc.ms.deposit.rollover.directCore.3807.uri=http://core-timedeposit:8080/file/maintain/change/03807
+com.ocbc.ms.deposit.rollover.directCore.00650.uri=http://core-timedeposit:8080/masterrate/inquiry/00650
+com.ocbc.ms.deposit.rollover.directCore.02520.uri=http://core-timedeposit:8080/relation/inquiry/02520
```

<a id="uat-application-properties"></a>

## `config/id/uat/application.properties`

```diff
diff --git a/config/id/uat/application.properties b/config/id/uat/application.properties
--- a/config/id/uat/application.properties
+++ b/config/id/uat/application.properties
@@ -983,4 +983,13 @@ ocbc.internal.service.entitlementRetrieveUserListWithGroupUrl=https://customer-e
 ms-audit-log.domain=https://audit-log-corp-sg.apps.dev.ocbc.com
 ocbc.velocity.deposit.getUserSegementUrl=https://customer-profile-corp-sg.apps.dev.ocbc.com/v1/internal/organizations/retrieve
 com.ocbc.ms.endpoint.alerts=https://alerts-subscription-corp-sg.apps.dev.ocbc.com
-alerts.endpoint.internal.subscription-detail.query=${com.ocbc.ms.endpoint.alerts}/v2/internal/subscription-detail/inquiry
\ No newline at end of file
+alerts.endpoint.internal.subscription-detail.query=${com.ocbc.ms.endpoint.alerts}/v2/internal/subscription-detail/inquiry
+
+# Direct core destinations for the Kafka TDRM approval handler.
+com.ocbc.ms.deposit.rollover.directCore.3607.uri=http://core-timedeposit:8080/account/inquiry/03607
+com.ocbc.ms.deposit.rollover.directCore.3602.uri=http://core-timedeposit:8080/account/detail/inquiry/03602
+com.ocbc.ms.deposit.rollover.directCore.3803.uri=http://core-timedeposit:8080/file/maintain/specialrate/03803
+com.ocbc.ms.deposit.rollover.directCore.3806.uri=http://core-timedeposit:8080/account/new/maintain/03806
+com.ocbc.ms.deposit.rollover.directCore.3807.uri=http://core-timedeposit:8080/file/maintain/change/03807
+com.ocbc.ms.deposit.rollover.directCore.00650.uri=http://core-timedeposit:8080/masterrate/inquiry/00650
+com.ocbc.ms.deposit.rollover.directCore.02520.uri=http://core-timedeposit:8080/relation/inquiry/02520
```

<a id="readme-md"></a>

## `README.md`

```diff
diff --git a/README.md b/README.md
--- a/README.md
+++ b/README.md
@@ -17,3 +17,4 @@
 ### Dokumentasi alur
 
 - [Update instruksi rollover deposito](docs/deposit-rollover-update.md)
+- [Migrasi handler Kafka rollover ke core langsung](docs/deposit-rollover-direct-core-migration.md)
```

<a id="deposit-rollover-update-md"></a>

## `docs/deposit-rollover-update.md`

```diff
diff --git a/docs/deposit-rollover-update.md b/docs/deposit-rollover-update.md
--- a/docs/deposit-rollover-update.md
+++ b/docs/deposit-rollover-update.md
@@ -1,4 +1,7 @@
 # Update instruksi rollover deposito
+
+> Dokumen ini merekam baseline sebelum migrasi handler Kafka. Untuk alur eksekusi yang sekarang tertulis di source, konfigurasi direct-core, dan perubahan per file, buka [Migrasi handler Kafka ke core langsung](deposit-rollover-direct-core-migration.md).
+
 
 Perubahan dimulai sebagai **permintaan maintenance**. Submit menyimpan detail transaksi dan memulai workflow. Setelah workflow menghasilkan event Kafka `APPROVED`, listener menjalankan rangkaian panggilan Business Connector. Instruksi deposito berubah di core ketika core menerima transaksi maintenance yang dikirim Business Connector. Karena langkah terakhir berlangsung asinkron, keberhasilan submit, keberhasilan TAC, status approval dan perubahan aktual di core perlu dibaca pada tahapnya masing-masing.
 
```

<a id="rolloverworkflowservice-java"></a>

## `src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
--- a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
+++ b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
@@ -1,46 +1,28 @@
 package com.ocbc.ms.deposit.service.workflow;
 
-import com.fasterxml.jackson.annotation.JsonProperty;
 import com.fasterxml.jackson.databind.ObjectMapper;
 import com.ocbc.ms.core.bean.RequestHeader;
 import com.ocbc.ms.core.exception.GenericBadException;
 import com.ocbc.ms.deposit.client.AccountsCorpClientV2;
-import com.ocbc.ms.deposit.client.CreatePreTimeDepositClient;
 import com.ocbc.ms.deposit.client.LimitClient;
-import com.ocbc.ms.deposit.client.TimeDepositRolloverClient;
 import com.ocbc.ms.deposit.constant.TimeDepositConstants;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
-import com.ocbc.ms.deposit.model.dto.AccountDTO;
-import com.ocbc.ms.deposit.model.dto.CreatePreTimeDepositRequestDTO;
-import com.ocbc.ms.deposit.model.dto.CreatePreTimeDepositResponseDTO;
+import com.ocbc.ms.deposit.integration.rollover.RolloverCoreExecution;
 import com.ocbc.ms.deposit.model.dto.GeneralChargesDefaultResDTO;
 import com.ocbc.ms.deposit.model.dto.GeneralChargesResDTO;
 import com.ocbc.ms.deposit.model.dto.StructureChargesInqDTO;
-import com.ocbc.ms.deposit.model.dto.RolloverHandleApprovalDTO;
-import com.ocbc.ms.deposit.model.dto.TimeDepositRolloverDetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.AccountOpeningDetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.DetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.RelationAccountDTO;
 import com.ocbc.ms.deposit.model.enums.TimeDepositErrorCode;
 import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
-import com.ocbc.ms.deposit.model.request.UpdateTimeDepositRateRequest;
 import com.ocbc.ms.deposit.model.request.specialrate.SearchSpecialRateRequest;
 import com.ocbc.ms.deposit.model.response.AccountInquiryListResponse;
 import com.ocbc.ms.deposit.model.response.CalendarCutOffTimeDTO;
-import com.ocbc.ms.deposit.model.response.TimeDepositDetailResponse;
-import com.ocbc.ms.deposit.model.dto.engine.AccountOpeningDetail;
 import com.ocbc.ms.deposit.model.dto.engine.AlternateAccountKeyDetail;
 import com.ocbc.ms.deposit.model.dto.engine.OtherDetail;
-import com.ocbc.ms.deposit.model.dto.engine.TimeDepositDetail;
 import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
-import com.ocbc.ms.deposit.model.enums.AccountType;
 import com.ocbc.ms.deposit.model.response.BaseResponse;
-import com.ocbc.ms.deposit.model.response.TimeDepositCreatePostResponse;
-import com.ocbc.ms.deposit.model.response.TimeDepositCreatePreResponse;
 import com.ocbc.ms.deposit.repository.TDSpecialRateRepository;
 import com.ocbc.ms.deposit.repository.entity.TDSpecialRate;
 import com.ocbc.ms.deposit.service.CalendarCommandService;
-import com.ocbc.ms.deposit.service.impl.TimeDepositRolloverService;
 import com.ocbc.ms.deposit.specification.TDSpecialRateSpecification;
 import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
 import com.ocbc.ms.lib.workflow.model.dto.WorkflowTaskDTO;
@@ -48,15 +30,11 @@
 import lombok.extern.slf4j.Slf4j;
 import org.apache.commons.lang3.ObjectUtils;
 import org.apache.commons.lang3.StringUtils;
-import org.apache.logging.log4j.spi.ObjectThreadContextMap;
 import org.springframework.data.jpa.domain.Specification;
 import org.springframework.stereotype.Service;
 
 import java.math.BigDecimal;
-import java.time.ZoneId;
-import java.util.Date;
 import java.util.List;
-import java.util.Optional;
 import java.util.UUID;
 
 @Slf4j
@@ -66,61 +44,14 @@
     private final AccountsCorpClientV2 accountsCorpClientV2;
     private final LimitClient limitClient;
     private final CalendarCommandService calendarCommandService;
-    private final TimeDepositRolloverClient timeDepositRolloverClient;
     private final ObjectMapper objectMapper;
     private final TDSpecialRateRepository tdSpecialRateRepository;
-    private final CreatePreTimeDepositClient createPreTimeDepositClient;
+    private final RolloverCoreExecution coreExecution;
 
     // # ===================================================
     // # Private Utilities
     // # ===================================================
-    public CreatePreTimeDepositRequestDTO generateRequestCreatePre(TDRolloverRequestDTO tdData) {
-
-        RelationAccountDTO relationAcctInfo = RelationAccountDTO
-                .builder()
-                .acctNo("000000000000")
-                .acctType(" ")
-                .currancyType(tdData.getDebitAcctCcy())
-                .mcBit(false)
-                .branchCode(" ")
-                .build();
-
-        AccountOpeningDetailDTO acctOpeningDetail = AccountOpeningDetailDTO
-                .builder()
-                .acctType("T")
-                .currencyType(tdData.getDebitAcctCcy())
-                .branchCode(" ")
-                .productCode(tdData.getProdCd())
-                .build();
-
-        DetailDTO timeDepositDetail = DetailDTO
-                .builder()
-                .acctOpenReasonCode(" ")
-                .effectiveDate(
-                        Optional.ofNullable(tdData.getEffectiveDate())
-                                .map(dt -> Date.from(dt.atZone(ZoneId.systemDefault()).toInstant()))
-                                .orElse(null))
-                .tdTerm(tdData.getTenor().toString())
-                .tdTermCode(tdData.getTenorType().getCode())
-                .newPlacementAmount(tdData.getTotalAmount())
-                .renewalCode(tdData.getNewRolloverType().name())
-                .intTerm(tdData.getIntTerm().toString())
-                .intTermCode(tdData.getTenorType().getCode())
-                .srcFundCode(" ")
-                .intRate(BigDecimal.ZERO)
-                .build();
-
-        return CreatePreTimeDepositRequestDTO
-                .builder()
-                .orgCd("OCBCNISP")
-                .cifNo("")
-                .relationAcctInfo(relationAcctInfo)
-                .acctOpenDetail(acctOpeningDetail)
-                .timeDepositDetail(timeDepositDetail)
-                .build();
-    }
-
-    private RolloverHandleBCDTO generateRequestBC(RequestHeader requestHeader, TDRolloverRequestDTO tdData) {
+    private RolloverHandleBCDTO prepareMaintenance(RequestHeader requestHeader, TDRolloverRequestDTO tdData) {
         if (StringUtils.isNotBlank(tdData.getDealPromoCode())) {
             Specification<TDSpecialRate> spec = TDSpecialRateSpecification.filter(
                     new SearchSpecialRateRequest(
@@ -260,23 +191,7 @@
         TransactionRecordGroupDTO transactionRecordGroupDTO = objectMapper.convertValue(workflowTask.getDetail(), TransactionRecordGroupDTO.class);
         TDRolloverRequestDTO tdRolloverRequestDTO = objectMapper.convertValue(transactionRecordGroupDTO.getGroupDetail(), TDRolloverRequestDTO.class);
 
-        CreatePreTimeDepositRequestDTO requestPre = generateRequestCreatePre(tdRolloverRequestDTO);
-        CreatePreTimeDepositResponseDTO responsePre = createPreTimeDepositClient.CreatePreTimeDeposit(header, requestPre);
-        RolloverHandleBCDTO requestHandleBC = generateRequestBC(header, tdRolloverRequestDTO);
-        Object responseUpdateRate = timeDepositRolloverClient.updateRate(header,
-                UpdateTimeDepositRateRequest
-                        .builder()
-                        .tdAccount(requestHandleBC.getTdAccount())
-                        .rateFloor(responsePre.getRateFloor())
-                        .originalRate(responsePre.getIntRate())
-                        .rateCeiling(responsePre.getRateCeiling())
-//                        .rateVariance()
-//                        .varianceCode()
-                        .approvalUserId(requestHandleBC.getOtherDetail().getApprovalUserId())
-
-                        .build());
-        TimeDepositCreatePostResponse responseCreatePost = timeDepositRolloverClient.createPost(header, requestHandleBC);
-
-        log.info(responseCreatePost.toString());
-    };
+        coreExecution.execute(header, transactionRecordGroupDTO.getTransactionRecordGroupId(),
+                tdRolloverRequestDTO, prepareMaintenance(header, tdRolloverRequestDTO));
+    }
 }
```

<a id="rollovercoreclient-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreClient.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreClient.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreClient.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreClient.java
@@ -0,0 +1,86 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.fasterxml.jackson.databind.ObjectMapper;
+import com.ocbc.ms.core.bean.RequestHeader;
+import com.ocbc.ms.deposit.exception.BaseServiceException;
+import com.ocbcnisp.velocity.busconnect.common.beans.CommonRequestHeader;
+import com.ocbcnisp.velocity.busconnect.common.beans.Request;
+import com.ocbcnisp.velocity.busconnect.common.beans.Response;
+import com.ocbcnisp.velocity.busconnect.common.constant.ApplicationConstants;
+import lombok.RequiredArgsConstructor;
+import org.springframework.core.ParameterizedTypeReference;
+import org.springframework.core.env.Environment;
+import org.springframework.http.MediaType;
+import org.springframework.stereotype.Component;
+import org.springframework.web.client.RestClient;
+
+import java.net.URI;
+import java.util.LinkedHashMap;
+import java.util.Locale;
+import java.util.Map;
+import java.util.UUID;
+
+@Component
+@RequiredArgsConstructor
+public class RolloverCoreClient {
+    private final Environment environment;
+    private final ObjectMapper mapper;
+    private final RestClient rolloverCoreRestClient;
+
+    Map<String, URI> endpoints() {
+        return Map.of(
+                "3607", endpoint("3607"),
+                "3602", endpoint("3602"),
+                "3803", endpoint("3803"),
+                "3806", endpoint("3806"),
+                "3807", endpoint("3807"),
+                "00650", endpoint("00650"),
+                "02520", endpoint("02520"));
+    }
+
+    URI endpoint(String code) {
+        String url = environment.getProperty("com.ocbc.ms.deposit.rollover.directCore." + code + ".uri", "");
+        return validateUri(url, code);
+    }
+
+    private URI validateUri(String value, String code) {
+        URI uri = URI.create(value);
+        String host = uri.getHost();
+        String path = uri.getPath() == null ? "" : uri.getPath();
+        if (host == null || host.toLowerCase(Locale.ROOT).contains("velocitybc")
+                || uri.getUserInfo() != null || uri.getFragment() != null || uri.getRawQuery() != null
+                || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
+                || path.endsWith("/update/rollover") || path.endsWith("/update/rate")) {
+            throw new IllegalStateException("Configure a direct core URL for transaction " + code);
+        }
+        return uri;
+    }
+
+    <T> T post(URI uri, String transaction, RequestHeader header, String teller, Object payload,
+               ParameterizedTypeReference<Response<T>> type) {
+        // Keep the existing wire names while sending the envelope directly to the configured core route.
+        Map<String, String> fields = new LinkedHashMap<>();
+        fields.put("session_id", header.getSessionId());
+        fields.put("request_id", header.getCorrelationId());
+        fields.put("transaction_id", UUID.randomUUID().toString());
+        fields.put("channel", "IB");
+        fields.put("subsystem", String.valueOf(ApplicationConstants.APP_SUBSYSTEM_WEBSERVICE));
+        fields.put("teller_id", teller);
+        CommonRequestHeader coreHeader = mapper.convertValue(fields, CommonRequestHeader.class);
+
+        Request<Object> request = new Request<>();
+        request.setRequestHeader(coreHeader);
+        request.setRequestPayload(payload);
+        Response<T> response = rolloverCoreRestClient.post().uri(uri).contentType(MediaType.APPLICATION_JSON)
+                .body(request).retrieve()
+                .onStatus(status -> !status.is2xxSuccessful(), (sent, received) -> {
+                    throw new BaseServiceException("99998", "HTTP failure for core transaction " + transaction);
+                })
+                .body(type);
+        if (response == null || !ApplicationConstants.APP_RESPONS_CD_SUCCESS.equals(response.getResponseCode())) {
+            String code = response == null || response.getResponseCode() == null ? "99998" : response.getResponseCode();
+            throw new BaseServiceException(code, "Core transaction " + transaction + " did not return success");
+        }
+        return response.getData();
+    }
+}
```

<a id="rollovercoreexecution-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreExecution.java
@@ -0,0 +1,227 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.ocbc.ms.core.bean.RequestHeader;
+import com.ocbc.ms.deposit.constant.TimeDepositConstants;
+import com.ocbc.ms.deposit.exception.BaseServiceException;
+import com.ocbc.ms.deposit.model.dto.RateNumberDTO;
+import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
+import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
+import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
+import com.ocbc.ms.deposit.repository.RateNumberRepository;
+import com.ocbc.ms.deposit.repository.TellerIdRepository;
+import com.ocbcnisp.velocity.busconnect.common.beans.BaseAccount;
+import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainChangeCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainSpecialRateCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryRelationAccount02520CoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryRelationAccount02520CoreRequest;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryRelationAccount02520Response;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositAccountDetailCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.MasterRateCoreRequest;
+import com.ocbcnisp.velocity.busconnect.common.beans.MasterRateCoreResponse;
+import com.ocbcnisp.velocity.busconnect.common.beans.NewAccountMaintainChangeCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.NewAccountMaintainChangeCoreRequest;
+import com.ocbcnisp.velocity.busconnect.common.beans.Response;
+import com.ocbcnisp.velocity.busconnect.common.util.RestResponseCode;
+import lombok.RequiredArgsConstructor;
+import lombok.extern.slf4j.Slf4j;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.core.ParameterizedTypeReference;
+import org.springframework.stereotype.Service;
+import org.springframework.transaction.annotation.Transactional;
+
+import java.math.BigDecimal;
+import java.net.URI;
+import java.util.List;
+import java.util.Map;
+import java.util.Objects;
+import java.util.UUID;
+
+@Service
+@RequiredArgsConstructor
+@Slf4j
+public class RolloverCoreExecution {
+    private final RolloverCoreClient client;
+    private final RolloverMaintenanceStore store;
+    private final TellerIdRepository tellers;
+    private final RateNumberRepository rateNumbers;
+
+    @Transactional
+    public void execute(RequestHeader header, UUID groupId, TDRolloverRequestDTO approved,
+                        RolloverHandleBCDTO maintenance) {
+        Objects.requireNonNull(groupId, "Rollover approval must have a transaction group ID");
+        String oldCode = Objects.requireNonNull(maintenance.getRenewalCode(), "Missing old renewal code");
+        String newCode = Objects.requireNonNull(maintenance.getNewRenewalCode(), "Missing new renewal code");
+        var account = maintenance.getTdAccount();
+        String number = StringUtils.trimToNull(account.getAccountNo());
+        String currency = StringUtils.trimToNull(account.getCurrencyType());
+        if (number == null || currency == null || StringUtils.isBlank(approved.getOrgId())) {
+            throw new IllegalArgumentException("Missing deposit account, currency, or organization for rollover");
+        }
+
+        store.lockAccount(number, account.getAccountType(), currency);
+        if (store.isRecorded(groupId) || oldCode.equals(newCode)) {
+            return;
+        }
+
+        Map<String, URI> endpoints = client.endpoints();
+        String teller = acquireTeller();
+        try {
+            BaseAccount base = accountKey(number, account.getAccountType());
+            InquiryTimeDepositCoreData detail = readRolloverDetail(header, teller, endpoints.get("3607"), base, oldCode);
+            if (!currency.equals(StringUtils.trim(detail.getCurrencyType()))) {
+                throw new BaseServiceException("01556", "Approved deposit currency differs from core");
+            }
+            InquiryTimeDepositAccountDetailCoreData accountDetail = Objects.requireNonNull(client.post(
+                    endpoints.get("3602"), "3602", header, teller, base,
+                    new ParameterizedTypeReference<Response<InquiryTimeDepositAccountDetailCoreData>>() {}),
+                    "Core inquiry 3602 returned no account detail");
+            if (!currency.equals(StringUtils.trim(accountDetail.getCurrencyType()))
+                    || !oldCode.equals(StringUtils.trim(accountDetail.getAutorenewalCode()))) {
+                throw renewalMismatch();
+            }
+            RolloverMaintenanceStore.Relation relation = readRelation(
+                    header, teller, endpoints.get("02520"), number, currency);
+            RolloverType target = RolloverType.fromString(newCode);
+            // Validate maintenance mapping before the first write.
+            Object request = maintenanceRequest(detail, accountDetail, base, target, relation);
+            if (!"N".equals(oldCode)) {
+                updateRate(header, teller, endpoints, approved, maintenance, accountDetail);
+                detail = readRolloverDetail(header, teller, endpoints.get("3607"), base, oldCode);
+                request = maintenanceRequest(detail, accountDetail, base, target, relation);
+            }
+
+            if (request instanceof NewAccountMaintainChangeCoreRequest newAccountRequest) {
+                client.post(endpoints.get("3806"), "3806", header, teller, newAccountRequest,
+                        new ParameterizedTypeReference<Response<NewAccountMaintainChangeCoreData>>() {});
+            } else {
+                client.post(endpoints.get("3807"), "3807", header, teller, request,
+                        new ParameterizedTypeReference<Response<FileMaintainChangeCoreData>>() {});
+            }
+            readRolloverDetail(header, teller, endpoints.get("3607"), base, newCode);
+
+            store.record(groupId, approved, maintenance, relation);
+        } finally {
+            releaseTeller(teller);
+        }
+    }
+
+    public InquiryTimeDepositCoreData inquire(RequestHeader header, String number) {
+        URI endpoint = client.endpoint("3607");
+        String teller = acquireTeller();
+        try {
+            return readDetail(header, teller, endpoint, accountKey(number, "T"));
+        } finally {
+            releaseTeller(teller);
+        }
+    }
+
+    private String acquireTeller() {
+        String teller = tellers.getTellerId(TimeDepositConstants.APP_TELLER_ID_GET, "", 0);
+        if (StringUtils.isBlank(teller) || "0000000".equals(teller)) {
+            throw new IllegalStateException("No teller available for rollover");
+        }
+        return teller;
+    }
+
+    private void releaseTeller(String teller) {
+        try {
+            tellers.getTellerId(TimeDepositConstants.APP_TELLER_ID_RELEASE, teller, 0);
+        } catch (RuntimeException exception) {
+            log.error("Could not release rollover teller", exception);
+        }
+    }
+
+    private BaseAccount accountKey(String number, String type) {
+        BaseAccount account = new BaseAccount();
+        account.setAccountNo(number);
+        account.setAccountType(type);
+        return account;
+    }
+
+    private Object maintenanceRequest(InquiryTimeDepositCoreData detail,
+                                      InquiryTimeDepositAccountDetailCoreData accountDetail,
+                                      BaseAccount account, RolloverType target,
+                                      RolloverMaintenanceStore.Relation relation) {
+        Object request = "4".equals(StringUtils.trim(detail.getStatus()))
+                ? new NewAccountMaintainChangeCoreRequest() : new FileMaintainChangeCoreData();
+        RolloverMaintenanceRequestMapper.populate(request, detail, accountDetail, account.getAccountType(),
+                target, relation);
+        return request;
+    }
+
+    private RolloverMaintenanceStore.Relation readRelation(RequestHeader header, String teller, URI endpoint,
+                                                           String accountNo, String currency) {
+        InquiryRelationAccount02520CoreRequest request = new InquiryRelationAccount02520CoreRequest();
+        request.setPrimaryAcctNo(accountNo);
+        request.setPrimaryAcctType("T");
+        InquiryRelationAccount02520Response response = client.post(endpoint, "02520", header, teller, request,
+                new ParameterizedTypeReference<Response<InquiryRelationAccount02520Response>>() {});
+        if (response == null || response.getRelation_list() == null) {
+            throw new BaseServiceException("01556", "Core returned no linked account for rollover");
+        }
+        List<RolloverMaintenanceStore.Relation> relations = response.getRelation_list().stream()
+                .filter(item -> currency.equals(StringUtils.trim(item.getPrimaryAcctCcy())))
+                .filter(item -> item.getSequenceNo() != null && item.getSequenceNo().trim().matches("0+"))
+                .map(this::relation)
+                .distinct()
+                .toList();
+        if (relations.size() != 1) {
+            throw new BaseServiceException("01556", "Expected one sequence-zero linked account for rollover");
+        }
+        return relations.getFirst();
+    }
+
+    private RolloverMaintenanceStore.Relation relation(InquiryRelationAccount02520CoreData item) {
+        String number = StringUtils.trimToNull(item.getSecondaryAcctNo());
+        String type = StringUtils.trimToNull(item.getSecondaryAcctType());
+        String currency = StringUtils.trimToNull(item.getSecondaryAcctCcy());
+        String branch = StringUtils.trimToNull(item.getSecondaryAcctBranch());
+        if (number == null || type == null || currency == null || branch == null) {
+            throw new BaseServiceException("01556", "Incomplete linked account from core");
+        }
+        return new RolloverMaintenanceStore.Relation(number, type, currency, branch);
+    }
+
+    private InquiryTimeDepositCoreData readRolloverDetail(RequestHeader header, String teller, URI endpoint,
+                                                         BaseAccount account, String oldCode) {
+        InquiryTimeDepositCoreData detail = readDetail(header, teller, endpoint, account);
+        if (!oldCode.equals(StringUtils.trim(detail.getAutorenewalCode()))) {
+            throw renewalMismatch();
+        }
+        return detail;
+    }
+
+    private InquiryTimeDepositCoreData readDetail(RequestHeader header, String teller, URI endpoint,
+                                                 BaseAccount account) {
+        return Objects.requireNonNull(client.post(endpoint, "3607", header, teller, account,
+                new ParameterizedTypeReference<Response<InquiryTimeDepositCoreData>>() {}),
+                "Core inquiry 3607 returned no account data");
+    }
+
+    private BaseServiceException renewalMismatch() {
+        return new BaseServiceException(RestResponseCode.TD_RENEWAL_CODE_NOT_MATCH.getCode(),
+                "Core renewal code differs from expected instruction");
+    }
+
+    private void updateRate(RequestHeader header, String teller, Map<String, URI> endpoints,
+                            TDRolloverRequestDTO approved, RolloverHandleBCDTO maintenance,
+                            InquiryTimeDepositAccountDetailCoreData detail) {
+        var currency = maintenance.getTdAccount().getCurrencyType();
+        BigDecimal amount = approved.getTotalAmount() == null ? approved.getSubsAmount() : approved.getTotalAmount();
+        RateNumberDTO rate = rateNumbers.getRateNumber(approved.getProdCd(), currency,
+                Objects.requireNonNull(amount, "Missing amount for rollover rate lookup"));
+        if (rate == null || rate.getRateNumber() == null || rate.getRateNumber() <= 0) {
+            throw new IllegalStateException("Missing rate number for rollover");
+        }
+        MasterRateCoreRequest rateRequest = new MasterRateCoreRequest();
+        rateRequest.setRateNumber(rate.getRateNumber().toString());
+        rateRequest.setRateCurrency(currency);
+        MasterRateCoreResponse rates = Objects.requireNonNull(client.post(endpoints.get("00650"), "00650",
+                header, teller, rateRequest, new ParameterizedTypeReference<Response<MasterRateCoreResponse>>() {}),
+                "Core inquiry 00650 returned no master rate");
+        var request = RolloverRateRequestMapper.map(detail, maintenance, rates);
+        client.post(endpoints.get("3803"), "3803", header, teller, request,
+                new ParameterizedTypeReference<Response<FileMaintainSpecialRateCoreData>>() {});
+    }
+}
```

<a id="rollovermaintenancestore-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceStore.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceStore.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceStore.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceStore.java
@@ -0,0 +1,56 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
+import com.ocbc.ms.deposit.model.enums.DepositApprovalStatus;
+import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
+import com.ocbc.ms.deposit.repository.TimeDepositOpeningRepository;
+import com.ocbc.ms.deposit.repository.TimeDepositRolloverAuditRepository;
+import com.ocbc.ms.deposit.repository.entity.TimeDepositRolloverAudit;
+import lombok.RequiredArgsConstructor;
+import org.springframework.stereotype.Component;
+
+import java.time.Instant;
+import java.util.UUID;
+
+@Component
+@RequiredArgsConstructor
+class RolloverMaintenanceStore {
+    private final TimeDepositRolloverAuditRepository audits;
+    private final TimeDepositOpeningRepository openings;
+
+    record Relation(String accountNo, String accountType, String currency, String branch) {}
+
+    void lockAccount(String number, String type, String currency) {
+        audits.lockAccount("td-rollover:" + type + ":" + currency + ":" + number);
+    }
+
+    boolean isRecorded(UUID groupId) {
+        return audits.existsById(groupId);
+    }
+
+    void record(UUID groupId, TDRolloverRequestDTO approved, RolloverHandleBCDTO maintenance, Relation relation) {
+        var deposit = maintenance.getTdAccount();
+        var refs = maintenance.getOtherDetail();
+        audits.save(TimeDepositRolloverAudit.builder()
+                .groupId(groupId)
+                .completedAt(Instant.now())
+                .orgId(approved.getOrgId())
+                .bankRef(refs.getBankRefNo())
+                .customerRef(refs.getCustRefNo())
+                .depositAccountNo(deposit.getAccountNo())
+                .depositAccountType(deposit.getAccountType())
+                .depositCurrency(deposit.getCurrencyType())
+                .relationAccountNo(relation.accountNo())
+                .relationAccountType(relation.accountType())
+                .relationBranch(relation.branch())
+                .relationCurrency(relation.currency())
+                .oldRenewalCode(maintenance.getRenewalCode())
+                .newRenewalCode(maintenance.getNewRenewalCode())
+                .build());
+
+        openings.findByTdAcctNoAndApprovalStatus(deposit.getAccountNo(), DepositApprovalStatus.COMPLETED)
+                .filter(opening -> approved.getOrgId().equals(opening.getOrgId()))
+                .filter(opening -> deposit.getCurrencyType().equals(opening.getDebitAcctCcy()))
+                .ifPresent(opening -> opening.setRolloverType(maintenance.getNewRenewalCode()));
+    }
+}
```

<a id="rolloverraterequestmapper-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverRateRequestMapper.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverRateRequestMapper.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverRateRequestMapper.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverRateRequestMapper.java
@@ -0,0 +1,240 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
+import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainSpecialRateCoreRequest;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositAccountDetailCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.MasterRateCoreResponse;
+
+import java.math.BigDecimal;
+import java.math.RoundingMode;
+
+final class RolloverRateRequestMapper {
+    private RolloverRateRequestMapper() {}
+
+    static FileMaintainSpecialRateCoreRequest map(InquiryTimeDepositAccountDetailCoreData dataInq,
+                                                  RolloverHandleBCDTO maintenance, MasterRateCoreResponse rates) {
+        var request = new FileMaintainSpecialRateCoreRequest();
+        var account = maintenance.getTdAccount();
+        var other = maintenance.getOtherDetail();
+
+        request.setBranchNo(dataInq.getBranchNo());
+        request.setCifNo(dataInq.getCifNo());
+        request.setShortName(dataInq.getShortName());
+        request.setCdTypeCode(dataInq.getCdTypeCode());
+        request.setFixedorCertificateDeposit(dataInq.getFixedorCertificateDeposit());
+        request.setReportingBranch(dataInq.getReportingBranch());
+        request.setGlGroupCode(dataInq.getGlGroupCode());
+        request.setAlternateAddress(dataInq.getAlternateAddress());
+        request.setAlternateName(dataInq.getAlternateName());
+        request.setAliasname(dataInq.getAliasname());
+        request.setOfficer(dataInq.getOfficer());
+        request.setStatus(dataInq.getStatus());
+        request.setPriorStatus(dataInq.getPriorStatus());
+        request.setLocalClass(dataInq.getLocalClass());
+        request.setAccountGroupNumber(dataInq.getAccountGroupNumber());
+        request.setOriginalAmount(dataInq.getOriginalAmount());
+        request.setLedgerBalance(dataInq.getLedgerBalance());
+        request.setHoldAmount(dataInq.getHoldAmount());
+        request.setHoldDescription(dataInq.getHoldDescription());
+        request.setStmtPassbookCode(dataInq.getStmtPassbookCode());
+        request.setAmountLastInterestPd(dataInq.getAmountLastInterestPd());
+        request.setAccruedInterest(dataInq.getAccruedInterest());
+        request.setAnticipatedInterest(dataInq.getAnticipatedInterest());
+        request.setWithdrawableInterest(dataInq.getWithdrawableInterest());
+        request.setWithdrawableWHtax(dataInq.getWithdrawableWHtax());
+        request.setDailyAccrual(dataInq.getDailyAccrual());
+        request.setYeartoDateinterest(dataInq.getYeartoDateinterest());
+        request.setPreviousyearinterest(dataInq.getPreviousyearinterest());
+        request.setPreviousyearpenalty(dataInq.getPreviousyearpenalty());
+        request.setPreviousyearFedWH(dataInq.getPreviousyearFedWH());
+        request.setPreviousyearStateWH(dataInq.getPreviousyearStateWH());
+        request.setTermtoDateinterest(dataInq.getTermtoDateinterest());
+        request.setTermtoDatepenalty(dataInq.getTermtoDatepenalty());
+        request.setTermtoDateFedWH(dataInq.getTermtoDateFedWH());
+        request.setTermtoDateStateWH(dataInq.getTermtoDateStateWH());
+        request.setLifetodateInterest(dataInq.getLifetodateInterest());
+        request.setyTDInterestPenalty(dataInq.getyTDInterestPenalty());
+        request.setPreviousPaymentBal(dataInq.getPreviousPaymentBal());
+        request.setBalatLastRenewal(dataInq.getBalatLastRenewal());
+        request.setyTDContribution(dataInq.getyTDContribution());
+        request.setPenaltyForEarlyRedeem(dataInq.getPenaltyForEarlyRedeem());
+        request.setAccrualatBegofyear(dataInq.getAccrualatBegofyear());
+        request.setAccrualatBegofmonth(dataInq.getAccrualatBegofmonth());
+        request.setBalanceYesterday(dataInq.getBalanceYesterday());
+        request.setAccruedYesterday(dataInq.getAccruedYesterday());
+        request.setAccruedToday(dataInq.getAccruedToday());
+        request.setIntDebitsToday(dataInq.getIntDebitsToday());
+        request.setIntcreditsToday(dataInq.getIntcreditsToday());
+        request.setInterestdroppedToday(dataInq.getInterestdroppedToday());
+        request.setBackdatedIntToday(dataInq.getBackdatedIntToday());
+        request.setInterestPaidtoday(dataInq.getInterestPaidtoday());
+        request.setBalanceLastStmt(dataInq.getBalanceLastStmt());
+        request.setCollectedbalance(dataInq.getCollectedbalance());
+        request.setDepositsthisterm(dataInq.getDepositsthisterm());
+        request.setWithdrawalsthisterm(dataInq.getWithdrawalsthisterm());
+        request.setBalsubjecttopenalty(dataInq.getBalsubjecttopenalty());
+        request.setAggregateBalance(dataInq.getAggregateBalance());
+        request.setAggregateAccrued(dataInq.getAggregateAccrued());
+        request.setAggregateDays(dataInq.getAggregateDays());
+        request.setCurrentexpenses(dataInq.getCurrentexpenses());
+        request.setmTDexpenses(dataInq.getmTDexpenses());
+        request.setyTDexpenses(dataInq.getyTDexpenses());
+        request.setTermtodateExpenses(dataInq.getTermtodateExpenses());
+        request.setLifetodateExpenses(dataInq.getLifetodateExpenses());
+        request.setDateIssued(dataInq.getDateIssued());
+        request.setLastRenewalDate(dataInq.getLastRenewalDate());
+        request.setLastPayDate(dataInq.getLastPayDate());
+        request.setNextPayDate(dataInq.getNextPayDate());
+        request.setMaturityDate(dataInq.getMaturityDate());
+        request.setRedemptionDate(dataInq.getRedemptionDate());
+        request.setLastMaintDate(dataInq.getLastMaintDate());
+        request.setRateReviewDate(dataInq.getRateReviewDate());
+        request.setDateLastStatement(dataInq.getDateLastStatement());
+        request.setDateLastStatuschg(dataInq.getDateLastStatuschg());
+        request.setDateEntered(dataInq.getDateEntered());
+        request.setDayofMoForCheck(dataInq.getDayofMoForCheck());
+        request.setCdTerm(dataInq.getCdTerm());
+        request.setCdTermCode(dataInq.getCdTermCode());
+        request.setInterestTerm(dataInq.getInterestTerm());
+        request.setInterestTermCode(dataInq.getInterestTermCode());
+        request.setAutorenewalCode(dataInq.getAutorenewalCode());
+        request.setInterestDisposition(dataInq.getInterestDisposition());
+        request.setAccrualMethod(dataInq.getAccrualMethod());
+        request.setYearBase(dataInq.getYearBase());
+        request.setEvenPaymentCode(dataInq.getEvenPaymentCode());
+        request.setEvenPaymentChanged(dataInq.getEvenPaymentChanged());
+        request.setDepositAcctNum(dataInq.getDepositAcctNum());
+        request.setDepositAcctType(dataInq.getDepositAcctType());
+        request.setCifNumberForchecks(dataInq.getCifNumberForchecks());
+        request.setRateReviewTerm(dataInq.getRateReviewTerm());
+        request.setRateReviewTermCode(dataInq.getRateReviewTermCode());
+        request.setVariableRateNumber(dataInq.getVariableRateNumber());
+        request.setRateScheduleCode(dataInq.getRateScheduleCode());
+        request.setBalrate2(dataInq.getBalrate2());
+        request.setIntrate2(dataInq.getIntrate2());
+        request.setBalrate3(dataInq.getBalrate3());
+        request.setIntrate3(dataInq.getIntrate3());
+        request.setBalrate4(dataInq.getBalrate4());
+        request.setIntrate4(dataInq.getIntrate4());
+        request.setBalrate5(dataInq.getBalrate5());
+        request.setIntrate5(dataInq.getIntrate5());
+        request.setSplitAccMethod(dataInq.getSplitAccMethod());
+        request.setTotalAccrualFloat(dataInq.getTotalAccrualFloat());
+        request.setTotAvailibilityFloat(dataInq.getTotAvailibilityFloat());
+        request.setTotalCashFloat(dataInq.getTotalCashFloat());
+        request.setTotalOCamount(dataInq.getTotalOCamount());
+        request.setTotalOCPamount(dataInq.getTotalOCPamount());
+        request.setTotalODOCamount(dataInq.getTotalODOCamount());
+        request.setTotalMCamount(dataInq.getTotalMCamount());
+        request.setTotalIBTamount(dataInq.getTotalIBTamount());
+        request.setTotalLLCamount(dataInq.getTotalLLCamount());
+        request.setTotalXTRamount(dataInq.getTotalXTRamount());
+        request.setTotalSuspenseAmount(dataInq.getTotalSuspenseAmount());
+        request.setWithholdingCode(dataInq.getWithholdingCode());
+        request.setAlternateWHAcct(dataInq.getAlternateWHAcct());
+        request.setAlternateWHAcctType(dataInq.getAlternateWHAcctType());
+        request.setWhAlternateRate(dataInq.getWhAlternateRate());
+        request.setWhToday(dataInq.getWhToday());
+        request.setWHMTD(dataInq.getWHMTD());
+        request.setWHQTD(dataInq.getWHQTD());
+        request.setWHYTD(dataInq.getWHYTD());
+        request.setWHLTD(dataInq.getWHLTD());
+        request.setState(dataInq.getState());
+        request.setStateWHCode(dataInq.getStateWHCode());
+        request.setStateWHAltRate(dataInq.getStateWHAltRate());
+        request.setStateWHtoday(dataInq.getStateWHtoday());
+        request.setStateWHMTD(dataInq.getStateWHMTD());
+        request.setStateWHQTD(dataInq.getStateWHQTD());
+        request.setStateWHYTD(dataInq.getStateWHYTD());
+        request.setStateWHLTD(dataInq.getStateWHLTD());
+        request.setHighestintRateEarned(dataInq.getHighestintRateEarned());
+        request.setSpecialInfoCode1(dataInq.getSpecialInfoCode1());
+        request.setSpecialInfoCode2(dataInq.getSpecialInfoCode2());
+        request.setSpecialInfoCode3(dataInq.getSpecialInfoCode3());
+        request.setSpecialInfoCode4(dataInq.getSpecialInfoCode4());
+        request.setUserCode(dataInq.getUserCode());
+        request.setSpecialMessageCode(dataInq.getSpecialMessageCode());
+        request.setIncludeonCombinedStm(dataInq.getIncludeonCombinedStm());
+        request.setHoldMailCode(dataInq.getHoldMailCode());
+        request.setPrintReminders(dataInq.getPrintReminders());
+        request.setEntryinCDCHCKFile(dataInq.getEntryinCDCHCKFile());
+        request.setEntryinCDDCHKFile(dataInq.getEntryinCDDCHKFile());
+        request.setIraCode(dataInq.getIraCode());
+        request.setRepoBlockNumber(dataInq.getRepoBlockNumber());
+        request.setPenaltyType(dataInq.getPenaltyType());
+        request.setOidChangeFlag(dataInq.getOidChangeFlag());
+        request.setMaturityDateRequired(dataInq.getMaturityDateRequired());
+        request.setStatementCode(dataInq.getStatementCode());
+        request.setFlexibleType(dataInq.getFlexibleType());
+        request.setOriginalSrcOfFunds(dataInq.getOriginalSrcOfFunds());
+        request.setPaperlessCDCode(dataInq.getPaperlessCDCode());
+        request.setPayaccruedlastPayment(dataInq.getPayaccruedlastPayment());
+        request.setAllowintdatePastMat(dataInq.getAllowintdatePastMat());
+        request.setCurrencyDecimals(dataInq.getCurrencyDecimals());
+        request.setMaturityOnBusinessDay(dataInq.getMaturityOnBusinessDay());
+        request.setCalAnticipatedInterestByActualMonth(dataInq.getCalAnticipatedInterestByActualMonth());
+        request.setAutoclosedForManualOnMaturity(dataInq.getAutoclosedForManualOnMaturity());
+        request.setInterestExpenseMode(dataInq.getInterestExpenseMode());
+        request.setAccrueOnActualDays(dataInq.getAccrueOnActualDays());
+        request.setReceiptSerialNo(dataInq.getReceiptSerialNo());
+        request.setTellerSpecialStatus(dataInq.getTellerSpecialStatus());
+        request.setChargesCode(dataInq.getChargesCode());
+        request.setChargeOn(dataInq.getChargeOn());
+        request.setIntPaySeq(dataInq.getIntPaySeq());
+        request.setTransfertoSpecialGL(dataInq.getTransfertoSpecialGL());
+        request.setStopAccruing(dataInq.getStopAccruing());
+        request.setLastBalance(dataInq.getLastBalance());
+        request.setPrefixBilyetNo(dataInq.getPrefixBilyetNo());
+        request.setSiccode5(dataInq.getSiccode5());
+        request.setSiccode6(dataInq.getSiccode6());
+        request.setSiccode7(dataInq.getSiccode7());
+        request.setSiccode8(dataInq.getSiccode8());
+        request.setNoOfRenewal(dataInq.getNoOfRenewal());
+        request.setLokasi(dataInq.getLokasi());
+        request.setUic1UserDefined(dataInq.getUic1UserDefined());
+        request.setUic2UserDefined(dataInq.getUic2UserDefined());
+        request.setUic3UserDefined(dataInq.getUic3UserDefined());
+        request.setUic4UserDefined(dataInq.getUic4UserDefined());
+        request.setUic5UserDefined(dataInq.getUic5UserDefined());
+        request.setUic6UserDefined(dataInq.getUic6UserDefined());
+        request.setUic7UserDefined(dataInq.getUic7UserDefined());
+        request.setUic8UserDefined(dataInq.getUic8UserDefined());
+        request.setAdditionalname1(dataInq.getAdditionalName1());
+        request.setAdditionalName2(dataInq.getAdditionalName2());
+        request.setAlternateAddrSeq(dataInq.getAlternateAddrSeq());
+        request.setHoldMailatBrn(dataInq.getHoldMailatBrn());
+        request.setMarketingOfficer(dataInq.getMarketingOfficer());
+        request.setMarketingBooking(dataInq.getMarketingBooking());
+        request.setTarketBalance(dataInq.getTarketBalance());
+        request.setReferalCIF(dataInq.getReferalCIF());
+        request.setPromotionCode(dataInq.getPromotionCode());
+        request.setCustomerNumber(dataInq.getCustomerNumber());
+        request.setEmployeeID(dataInq.getEmployeeID());
+        request.setMarketingSupervisor(dataInq.getMarketingSupervisor());
+        request.setReferalCode(dataInq.getReferalCode());
+        request.setReserve4(dataInq.getReserve4());
+        request.setReserve5(dataInq.getReserve5());
+        request.setReserveBucket3(dataInq.getReserveBucket3());
+        request.setReserveBucket4(dataInq.getReserveBucket4());
+        request.setCustomerNumber002("");
+        request.setAdditionalName1002(dataInq.getAdditionalName1002());
+        request.setCustomerNumber003("");
+        request.setAdditionalName1003(dataInq.getAdditionalName1003());
+        request.setCustomerNumber004("");
+        request.setAdditionalName1004(dataInq.getAdditionalName1004());
+        request.setCustomerNumber005("");
+        request.setAdditionalName1005(dataInq.getAdditionalName1005());
+
+        request.setAccountNo(account.getAccountNo());
+        request.setAccountType(account.getAccountType());
+        request.setCurrencyType(account.getCurrencyType());
+        request.setInterestRate(new BigDecimal(rates.getCurrentRate().toString()));
+        request.setRateFloor(new BigDecimal(rates.getMinimumRate().toString()));
+        request.setRateCeiling(new BigDecimal(rates.getMaximumRate().toString()));
+        BigDecimal variance = other.getRateVariance() == null ? BigDecimal.ZERO : other.getRateVariance();
+        request.setRateVariance(variance.movePointRight(2).setScale(2, RoundingMode.HALF_UP));
+        request.setRateVarianceCode(other.getRateVarianceCode());
+        request.setNikApproval(other.getApprovalUserId());
+        return request;
+    }
+}
```

<a id="deposit-rollover-direct-core-mmd"></a>

## `docs/deposit-rollover-direct-core.mmd`

```diff
diff --git a/docs/deposit-rollover-direct-core.mmd b/docs/deposit-rollover-direct-core.mmd
new file mode 100644
--- /dev/null
+++ b/docs/deposit-rollover-direct-core.mmd
@@ -0,0 +1,30 @@
+sequenceDiagram
+    participant U as Inquiry dan submit
+    participant K as Kafka APPROVED
+    participant X as RolloverCoreExecution
+    participant DB as Database new-timedeposit
+    participant C as Core Time Deposit
+    U->>U: Validasi entitlement rekening deposito
+    opt Snapshot lokal belum ada
+        U->>C: 03607 inquiry deposito
+    end
+    U->>K: Workflow dan approval
+    K->>X: UUID grup dan payload disetujui
+    X->>DB: Lock rekening dan cek audit UUID
+    X->>DB: Peroleh teller
+    X->>C: 03607 dan 03602 validasi kode lama
+    X->>C: 02520 ambil rekening relasi
+    opt Kode lama A atau Y
+        X->>DB: Cari rate number
+        X->>C: 00650 master rate dan 03803 update rate
+        X->>C: 03607 baca ulang deposito
+    end
+    alt Status deposito 4
+        X->>C: 03806 update rollover
+    else Status lainnya
+        X->>C: 03807 update rollover
+    end
+    X->>C: 03607 verifikasi instruksi baru
+    X->>DB: Simpan audit dan perbarui snapshot yang cocok
+    X->>DB: Lepas teller dan commit
+    X-->>K: Approval selesai
```

<a id="deposit-rollover-direct-core-svg"></a>

## `docs/deposit-rollover-direct-core.svg`

[Lihat diagram SVG](../deposit-rollover-direct-core.svg). Diff source SVG tersedia di unified diff lengkap.

<a id="timedepositrolloverservice-java"></a>

## `src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java b/src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java
--- a/src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java
+++ b/src/main/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverService.java
@@ -8,22 +8,18 @@
 import com.ocbc.ms.cust.entitlement.sdk.model.account.AccountEntitlementDTO;
 import com.ocbc.ms.cust.entitlement.sdk.model.account.AccountEntitlementItemDTO;
 import com.ocbc.ms.cust.entitlement.sdk.model.rest.EntitlementReqDTO;
-import com.ocbc.ms.deposit.client.TimeDepositRolloverClient;
+import com.ocbc.ms.deposit.integration.rollover.RolloverCoreExecution;
 import com.ocbc.ms.deposit.constant.CommonConstants;
 import com.ocbc.ms.deposit.constant.TimeDepositConstants;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
 import com.ocbc.ms.deposit.exception.TDValidationException;
 import com.ocbc.ms.deposit.kafka.producer.KafkaProducer;
-import com.ocbc.ms.deposit.model.dto.engine.TimeDepositInquiryResponseDTO;
-import com.ocbc.ms.deposit.model.dto.CorporateAccountDetailDto;
 import com.ocbc.ms.deposit.model.dto.AccountDTO;
 import com.ocbc.ms.deposit.model.dto.RolloverOptionDto;
 import com.ocbc.ms.deposit.model.dto.TimeDepositRolloverDetailDTO;
 import com.ocbc.ms.deposit.model.enums.DepositApprovalStatus;
-import com.ocbc.ms.deposit.model.request.TimeDepositDetailRequest;
 import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
 import com.ocbc.ms.deposit.model.request.specialrate.SearchBBOServiceDowntimeTimeDepositResponse;
-import com.ocbc.ms.deposit.model.response.TimeDepositAdviceResponse;
 import com.ocbc.ms.deposit.model.response.CompactRolloverDetailResponse;
 import com.ocbc.ms.deposit.model.response.TDRolloverSubmitResponse;
 import com.ocbc.ms.deposit.model.response.TimeDepositDetailResponse;
@@ -50,7 +46,6 @@
 import com.ocbc.ms.deposit.strategy.dto.TransitFlexibleArgsDTO;
 import com.ocbc.ms.deposit.util.Constants;
 import com.ocbc.ms.deposit.util.DateTimeUtil;
-import com.ocbc.ms.deposit.util.LogUtils;
 import com.ocbc.ms.deposit.util.TDCommonUtil;
 import com.ocbc.ms.lib.cust.maintenance.utility.model.enums.WorkflowStateName;
 import com.ocbc.ms.lib.its.core.service.command.TransactionRecordGroupCommandService;
@@ -68,7 +63,6 @@
 import lombok.RequiredArgsConstructor;
 import lombok.extern.slf4j.Slf4j;
 import org.apache.commons.lang3.StringUtils;
-import org.springframework.beans.BeanUtils;
 import org.springframework.beans.factory.annotation.Value;
 import org.springframework.stereotype.Service;
 import org.springframework.util.CollectionUtils;
@@ -82,8 +76,8 @@
 import java.time.ZoneId;
 import java.util.ArrayList;
 import java.util.Collection;
-import java.util.Comparator;
 import java.util.Collections;
+import java.util.Date;
 import java.util.EnumSet;
 import java.util.List;
 import java.util.Map;
@@ -99,7 +93,7 @@
 @Slf4j
 @RequiredArgsConstructor
 public class TimeDepositRolloverService {
-    private final TimeDepositRolloverClient timeDepositRolloverClient;
+    private final RolloverCoreExecution rolloverCoreExecution;
     private final RequestSynchronizationManager requestSynchronizationManager;
     private final CustEntitlementInquiryClientService entitlementInquiryClientService;
     private final CalendarCommandService calendarCommandService;
@@ -139,14 +133,23 @@
             return temporal.plus(1, java.time.temporal.ChronoUnit.DAYS);
         });
     }
-    private TransactionRecordGroupDTO loadExistingGroup(String transactionRecordGroupId) {
-        UUID groupId = UUID.fromString(transactionRecordGroupId);
+    private TransactionRecordGroupDTO loadExistingGroup(String transactionRecordGroupId, RequestHeader header) {
+        UUID groupId = parseGroupId(transactionRecordGroupId);
         TransactionRecordGroupDTO group = transactionRecordGroupQueryService.findById(groupId);
-        if (group == null) {
+        if (group == null || StringUtils.isBlank(header.getOrgId())
+                || !header.getOrgId().equalsIgnoreCase(group.getCustomerId())) {
             throw new TDValidationException(TRANSACTION_RECORD_GROUP_NOT_FOUND);
         }
         return group;
     }
+    private UUID parseGroupId(String value) {
+        try {
+            return UUID.fromString(value);
+        } catch (IllegalArgumentException | NullPointerException exception) {
+            throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Invalid transaction group ID");
+        }
+    }
+
     private TransactionRecordGroupDTO createTransactionRecordDTO(TDRolloverRequestDTO request,
                                                                  RequestHeader header) {
         LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
@@ -193,6 +196,7 @@
         request.setMcaFlag(tdDetailDto.getMcaFlag());
         request.setBranchCode(tdDetailDto.getBranchCode());
         request.setDebitAcctType(tdDetailDto.getDebitAcctType());
+        request.setDebitAcctCcy(tdDetailDto.getDebitAcctCcy());
         request.setSubsCcy(tdDetailDto.getSubsCcy());
         request.setDealType(tdDetailDto.getDealType());
         request.setDealPromoCode(tdDetailDto.getDealPromoCode());
@@ -274,18 +278,6 @@
         return transactionRecordGroupDTO;
     }
     private TransactionRecordGroupDTO createTransactionGroup(TDRolloverRequestDTO request, RequestHeader header) throws JsonProcessingException {
-        // If transactionRecordGroupId is provided, find existing group from DB
-        if (StringUtils.isNotBlank(request.getTransactionRecordGroupId())) {
-            log.info("request trxRecordGroupId = {}", request.getTransactionRecordGroupId());
-            UUID groupId = UUID.fromString(request.getTransactionRecordGroupId());
-            log.info("transactionRecordGroupId provided, finding existing group: {}", groupId);
-            TransactionRecordGroupDTO existingGroup = transactionRecordGroupQueryService.findById(groupId);
-            if (existingGroup == null) {
-                throw new TDValidationException(TRANSACTION_RECORD_GROUP_NOT_FOUND);
-            }
-            return existingGroup;
-        }
-
         // Save TransactionRecordGroupDTO
         return transactionRecordGroupCommandService.createTransactionRecordGroup(
                 createTransactionRecordDTO(request, header)
@@ -293,63 +285,47 @@
     }
     private TransactionRecordGroupDTO prepareTransactionRecordGroup(
             TDRolloverRequestDTO request, RequestHeader header, boolean isReSubmit) throws JsonProcessingException {
+        if (StringUtils.isBlank(request.getTransactionRecordGroupId())) {
+            return createTransactionGroup(request, header);
+        }
+
+        TransactionRecordGroupDTO group = loadExistingGroup(request.getTransactionRecordGroupId(), header);
+        TDRolloverRequestDTO saved = objectMapper.convertValue(group.getGroupDetail(), TDRolloverRequestDTO.class);
+        if (saved == null || !Objects.equals(saved.getDebitAcctNo(), request.getDebitAcctNo())
+                || saved.getRolloverType() != request.getRolloverType()
+                || saved.getNewRolloverType() != request.getNewRolloverType()) {
+            throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Rollover differs from saved transaction");
+        }
         if (isReSubmit) {
-            TransactionRecordGroupDTO group = loadExistingGroup(request.getTransactionRecordGroupId());
             transactionRecordGroupCommandService.updateTransactionRecordGroupForRootDataOnly(group);
-
-            log.info("Re-submit: group DTO updated and saved to DB - groupId: {}", group.getTransactionRecordGroupId());
-
-            return group;
-        } else if (StringUtils.isNotBlank(request.getTransactionRecordGroupId())) {
-            return loadExistingGroup(request.getTransactionRecordGroupId());
-        } else {
-            return createTransactionGroup(request, header);
-        }
+        }
+        return group;
     }
     private void checkAccountTypeDP(AccountEntitlementDTO userAccountEntitlement, String accountNo) {
-        if (CollectionUtils.isEmpty(userAccountEntitlement.getEntitlementItems())) {
+        if (userAccountEntitlement == null || CollectionUtils.isEmpty(userAccountEntitlement.getEntitlementItems())) {
             throw new GenericBadException(TimeDepositErrorCode.INVALID_ENTITLE_PRODUCT,
                     new Object[]{TimeDepositConstants.PRODUCT_CODE_LEGACY});
         }
 
-        List<String[]> validAccountRows = userAccountEntitlement.getEntitlementItems().stream()
-                .map(AccountEntitlementItemDTO::getAccounts)
-                .filter(Objects::nonNull)
-                .flatMap(Collection::stream)
+        if (userAccountEntitlement.getEntitlementItems().stream().noneMatch(item -> includesDeposit(item, accountNo))) {
+            throw new GenericBadException(TimeDepositErrorCode.INVALID_ENTITLE_PRODUCT, "Entitlement deposit account is not valid");
+        }
+    }
+
+    private boolean includesDeposit(AccountEntitlementItemDTO item, String accountNo) {
+        return item != null && item.getAccounts() != null && item.getAccounts().stream()
                 .filter(Objects::nonNull)
                 .map(row -> row.split("\\|"))
-                .filter(splitRow -> splitRow.length > 3)
-                .toList();
-
-        boolean isAccountTypeValid = validAccountRows.stream().anyMatch(splitRow -> "DP".equals(splitRow[3].trim()));
-        if (!isAccountTypeValid)
-            throw new GenericBadException(TimeDepositErrorCode.INVALID_ENTITLE_PRODUCT, "Entitlement Account type is not valid");
-
-        boolean isAccountNoValid = validAccountRows.stream().anyMatch(splitRow -> accountNo.equals(splitRow[1].trim()));
-        if (!isAccountNoValid)
-            throw new GenericBadException(TimeDepositErrorCode.INVALID_ENTITLE_PRODUCT, "Entitlement Account number is not valid");
-    }
-    private boolean checkIsSingleAccess(AccountEntitlementDTO userAccountEntitlement) {
+                .anyMatch(row -> row.length > 3 && accountNo.equals(row[1].trim()) && "DP".equals(row[3].trim()));
+    }
+
+    private boolean checkIsSingleAccess(AccountEntitlementDTO userAccountEntitlement, String accountNo) {
         return userAccountEntitlement.getEntitlementItems().stream()
+                .filter(item -> includesDeposit(item, accountNo))
                 .map(AccountEntitlementItemDTO::getActions)
                 .filter(Objects::nonNull)
                 .flatMap(Collection::stream)
-                .filter(Objects::nonNull)
-                .anyMatch(row -> "SINGLE_ACCESS".equals(row.trim()));
-    }
-    private List<CorporateAccountDetailDto> getAllAccountBasedOnAccountType(Map<String, List<CorporateAccountDetailDto>> functionAccountMap, String accountNo) {
-        Comparator<CorporateAccountDetailDto> accountComparator = Comparator.comparing(
-                accountDetailDto -> StringUtils.isNotEmpty(accountDetailDto.getClearingBranchCode()) ?
-                        accountDetailDto.getClearingBranchCode() + accountDetailDto.getAccountNo() : accountDetailDto.getAccountNo()
-        );
-
-        return functionAccountMap.values().stream()
-                .flatMap(List::stream)
-                .filter(corporateAccountListDTO -> AccountType.DP.equals(corporateAccountListDTO.getAccountType()))
-                .filter(corporateAccountListDTO -> accountNo.equals(corporateAccountListDTO.getAccountNo()))
-                .distinct()
-                .sorted(accountComparator)
-                .collect(Collectors.toList());
+                .anyMatch(action -> "SINGLE_ACCESS".equals(StringUtils.trim(action)));
     }
     private TDRolloverRequestDTO handleSingleAccessTac(RequestHeader header, TDRolloverRequestDTO requestBody) {
         String transactionId = requestBody.getCustomerReferenceNo() + header.getJwtSub();
@@ -403,26 +379,45 @@
                     new Object[]{TimeDepositConstants.PRODUCT_CODE_LEGACY});
     }
     public TimeDepositDetailResponse getInquiryDetailByCall(RequestHeader requestHeader, String accountNo) {
-        Map<String, String> editedHeader = requestHeader.getHeaders();
-        editedHeader.put("Content-Type", "application/json");
-        RequestHeader headers = new RequestHeader(editedHeader);
-
-        Map<String, List<CorporateAccountDetailDto>> functionAccountMap = timeDepositRolloverClient.portfolioSummaryAccounts(headers);
-        List<CorporateAccountDetailDto> timeDepositAccountList = getAllAccountBasedOnAccountType(
-                functionAccountMap, accountNo);
-
-        TimeDepositInquiryResponseDTO inquiryResponseDTO = timeDepositRolloverClient
-                .getTimeDepositInquiry(headers, timeDepositAccountList);
-        TimeDepositAdviceResponse tdAdviceResponse = timeDepositRolloverClient
-                .getTimeDepositDetail(
-                        headers,
-                        TimeDepositDetailRequest.builder().accountNo(accountNo).accountType("T").build());
-
-        TimeDepositDetailResponse result = new TimeDepositDetailResponse();
-        BeanUtils.copyProperties(tdAdviceResponse, result);
-        BeanUtils.copyProperties(inquiryResponseDTO, result);
-
-        return result;
+        var detail = rolloverCoreExecution.inquire(requestHeader, accountNo);
+        Date issued = parseCoreDate(detail.getDateIssued());
+        Date renewed = parseCoreDate(detail.getLastRenewalDate());
+        return TimeDepositDetailResponse.builder()
+                .accountNo(detail.getAccountNo())
+                .currencyType(detail.getCurrencyType())
+                .fullName(detail.getShortName())
+                .principalAmount(detail.getLedgerBalance())
+                .cdTerm(parseCoreTerm(detail.getCdTerm()))
+                .cdTermCode(detail.getCdTermCode())
+                .interestTerm(parseCoreTerm(detail.getInterestTerm()))
+                .interestTermCode(detail.getInterestTermCode())
+                .dateIssued(issued)
+                .effectiveDate(renewed == null ? issued : renewed)
+                .maturityDate(parseCoreDate(detail.getMaturityDate()))
+                .autoRenewal(detail.getAutorenewalCode())
+                .build();
+    }
+
+    private Integer parseCoreTerm(String value) {
+        try {
+            return Integer.valueOf(StringUtils.trimToEmpty(value));
+        } catch (NumberFormatException exception) {
+            throw new GenericBadException(TimeDepositErrorCode.RECORD_NOT_FOUND);
+        }
+    }
+
+    private Date parseCoreDate(String value) {
+        String date = StringUtils.right(StringUtils.trimToEmpty(value), 6);
+        if (date.isEmpty() || "000000".equals(date)) {
+            return null;
+        }
+        var format = new java.text.SimpleDateFormat("ddMMyy");
+        format.setLenient(false);
+        try {
+            return format.parse(date);
+        } catch (java.text.ParseException exception) {
+            throw new GenericBadException(TimeDepositErrorCode.RECORD_NOT_FOUND);
+        }
     }
 
     // # =====================================================
@@ -627,14 +622,16 @@
     }
     public TDRolloverSubmitResponse submit(RequestHeader header, TDRolloverRequestDTO requestBody) throws JsonProcessingException {
         // Submit only for Monthly tenor type
-        if (!requestBody.getTenorTypeOption().equals(TenorTypeOption.MONTHLY))
+        if (requestBody.getTenorTypeOption() != TenorTypeOption.MONTHLY)
             throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Unsupported tenor type: " + requestBody.getTenorTypeOption());
 
-        if (requestBody.getRolloverType().equals(requestBody.getNewRolloverType()))
-            throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "You cannot select the same value for rollover and new rollover.");
+        if (requestBody.getRolloverType() == null || requestBody.getNewRolloverType() == null
+                || requestBody.getRolloverType() == requestBody.getNewRolloverType()) {
+            throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Select two distinct rollover instructions");
+        }
 
         AccountEntitlementDTO accountEntitlement = validateAccountEntitlement(requestBody.getDebitAcctNo());
-        boolean isSingleAccess = checkIsSingleAccess(accountEntitlement);
+        boolean isSingleAccess = checkIsSingleAccess(accountEntitlement, requestBody.getDebitAcctNo());
         requestBody.setSingleAccess(isSingleAccess);
         if (isSingleAccess) {
             TDRolloverRequestDTO tacResponse = handleSingleAccessTac(header, requestBody);
@@ -702,22 +699,17 @@
     }
     public TDRolloverTransitResponse transit(RequestHeader header, TDRolloverTransitRequest request) {
         WorkflowAction action = request.workflowAction();
-        UUID groupId = UUID.fromString(request.getTransactionRecordGroupId());
-        if (!VALID_ACTIONS.contains(action.name())) {
+        if (action == null || !VALID_ACTIONS.contains(action.name())) {
             throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Unsupported action: " + action);
         }
 
-        LogUtils.info(log, "Transit started - action: {}, groupId: {}, loginId: {}, request: {}", action, groupId, header.getLoginId(), request);
-
-        // 1. Find TransactionRecordGroupDTO
-        TransactionRecordGroupDTO group = transactionRecordGroupQueryService.findById(groupId);
-        if (group == null)
-            throw new GenericBadException(TimeDepositErrorCode.RECORD_NOT_FOUND);
+        TransactionRecordGroupDTO group = loadExistingGroup(request.getTransactionRecordGroupId(), header);
 
         if (action.equals(WorkflowAction.EDIT)) {
             TDRolloverRequestDTO tdRolloverRequestDTO = objectMapper.convertValue(group.getGroupDetail(), TDRolloverRequestDTO.class);
 
             if (Objects.equals(tdRolloverRequestDTO.getNewRolloverType(), request.getNewRolloverType())
+                    || tdRolloverRequestDTO.getRolloverType() == request.getNewRolloverType()
                     || request.getNewRolloverType() == null)
                 throw new GenericBadException(TimeDepositErrorCode.INVALID_REQUEST, "Invalid selected new rollover");
 
```

<a id="timedepositrolloverservicetest-java"></a>

## `src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java`

```diff
diff --git a/src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java b/src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java
--- a/src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java
+++ b/src/test/java/com/ocbc/ms/deposit/service/impl/TimeDepositRolloverServiceTest.java
@@ -6,7 +6,7 @@
 import com.ocbc.ms.cust.entitlement.sdk.client.CustEntitlementInquiryClientService;
 import com.ocbc.ms.cust.entitlement.sdk.model.account.AccountEntitlementDTO;
 import com.ocbc.ms.cust.entitlement.sdk.model.account.AccountEntitlementItemDTO;
-import com.ocbc.ms.deposit.client.TimeDepositRolloverClient;
+import com.ocbc.ms.deposit.integration.rollover.RolloverCoreExecution;
 import com.ocbc.ms.deposit.kafka.producer.KafkaProducer;
 import com.ocbc.ms.deposit.model.dto.TimeDepositRolloverDetailDTO;
 import com.ocbc.ms.deposit.model.enums.DepositApprovalStatus;
@@ -50,7 +50,7 @@
 class TimeDepositRolloverServiceTest {
 
     @Mock
-    private TimeDepositRolloverClient timeDepositRolloverClient;
+    private RolloverCoreExecution rolloverCoreExecution;
 
     @Mock
     private RequestSynchronizationManager requestSynchronizationManager;
@@ -165,7 +165,7 @@
                 mock(AccountEntitlementItemDTO.class);
 
         when(item.getAccounts())
-                .thenReturn(List.of("1|123456789|AAA|CA"));
+                .thenReturn(List.of("1|123456789|AAA|CA", "1|999999999|AAA|DP"));
 
         AccountEntitlementDTO dto =
                 mock(AccountEntitlementDTO.class);
```

<a id="rolloverworkfloweventlistener-java"></a>

## `src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java b/src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java
--- a/src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java
+++ b/src/main/java/com/ocbc/ms/deposit/listener/callback/RolloverWorkflowEventListener.java
@@ -40,7 +40,6 @@
                         Acknowledgment acknowledgment) {
         try {
             JsonNode root = objectMapper.readTree(message);
-            log.info("message : {}", root);
             String eventType = root.get("type").asText();
 
             if (eventType.equals("APPROVED")) {
@@ -69,11 +68,12 @@
             acknowledgment.acknowledge();
         } catch (JsonProcessingException exception) {
             log.error("[Rollover Workflow] Message is not a valid workflow event; " +
-                    "acknowledging to avoid infinite redelivery: {}, error: {}", message, exception.getMessage(), exception);
+                    "acknowledging malformed message; topic={}, key={}", workflowTopic, key);
             acknowledgment.acknowledge();
-        } catch (Exception exception) {
+        } catch (RuntimeException exception) {
             log.error("[Rollover Workflow] Failed to process workflow event; topic={}, key={}",
                     workflowTopic, key, exception);
+            throw exception;
         }
     }
 }
```

<a id="rollovermaintenancerequestmapper-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceRequestMapper.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceRequestMapper.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceRequestMapper.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverMaintenanceRequestMapper.java
@@ -0,0 +1,61 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositAccountDetailCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositCoreData;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.beans.BeanWrapper;
+import org.springframework.beans.PropertyAccessorFactory;
+
+import java.beans.PropertyDescriptor;
+import java.util.HashMap;
+import java.util.Locale;
+import java.util.Map;
+
+final class RolloverMaintenanceRequestMapper {
+    private RolloverMaintenanceRequestMapper() {}
+
+    static void populate(Object request, InquiryTimeDepositCoreData detail,
+                         InquiryTimeDepositAccountDetailCoreData accountDetail, String accountType,
+                         RolloverType target, RolloverMaintenanceStore.Relation relation) {
+        if (StringUtils.isBlank(detail.getCifNo())) {
+            throw new IllegalStateException("Core inquiry 3607 returned no CIF number");
+        }
+
+        Map<String, Object> fields = new HashMap<>();
+        // 03602 supplies additionalName1 and customerNumber. 03607 supplies current
+        // maintenance values and takes precedence after the rate update.
+        collect(accountDetail, fields);
+        collect(detail, fields);
+        fields.put("cifnumber", detail.getCifNo());
+        fields.putIfAbsent("collectedbalance", fields.get("collectebbalance"));
+
+        BeanWrapper destination = PropertyAccessorFactory.forBeanPropertyAccess(request);
+        for (PropertyDescriptor property : destination.getPropertyDescriptors()) {
+            String name = property.getName();
+            Object value = fields.get(name.toLowerCase(Locale.ROOT));
+            if (property.getWriteMethod() != null && value != null) {
+                destination.setPropertyValue(name, value);
+            }
+        }
+        destination.setPropertyValue("accountType", accountType);
+        destination.setPropertyValue("autorenewalCode", target.name());
+        destination.setPropertyValue("interestDisposition", target.getInterestDisposition());
+        destination.setPropertyValue("secAccountNumber", relation.accountNo());
+        destination.setPropertyValue("secAcBranchNo", relation.branch());
+        destination.setPropertyValue("secAcType", relation.accountType());
+        destination.setPropertyValue("secAcCurrency", relation.currency());
+    }
+
+    private static void collect(Object source, Map<String, Object> fields) {
+        BeanWrapper bean = PropertyAccessorFactory.forBeanPropertyAccess(source);
+        for (PropertyDescriptor property : bean.getPropertyDescriptors()) {
+            if (property.getReadMethod() != null) {
+                Object value = bean.getPropertyValue(property.getName());
+                if (value != null) {
+                    fields.put(property.getName().toLowerCase(Locale.ROOT), value);
+                }
+            }
+        }
+    }
+}
```

<a id="timedepositrolloverauditrepository-java"></a>

## `src/main/java/com/ocbc/ms/deposit/repository/TimeDepositRolloverAuditRepository.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/repository/TimeDepositRolloverAuditRepository.java b/src/main/java/com/ocbc/ms/deposit/repository/TimeDepositRolloverAuditRepository.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/repository/TimeDepositRolloverAuditRepository.java
@@ -0,0 +1,13 @@
+package com.ocbc.ms.deposit.repository;
+
+import com.ocbc.ms.deposit.repository.entity.TimeDepositRolloverAudit;
+import org.springframework.data.jpa.repository.JpaRepository;
+import org.springframework.data.jpa.repository.Query;
+import org.springframework.data.repository.query.Param;
+
+import java.util.UUID;
+
+public interface TimeDepositRolloverAuditRepository extends JpaRepository<TimeDepositRolloverAudit, UUID> {
+    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended(:key, 0))", nativeQuery = true)
+    int lockAccount(@Param("key") String key);
+}
```

<a id="rollovercorehttpconfiguration-java"></a>

## `src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreHttpConfiguration.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreHttpConfiguration.java b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreHttpConfiguration.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/integration/rollover/RolloverCoreHttpConfiguration.java
@@ -0,0 +1,30 @@
+package com.ocbc.ms.deposit.integration.rollover;
+
+import com.fasterxml.jackson.databind.ObjectMapper;
+import org.springframework.context.annotation.Bean;
+import org.springframework.context.annotation.Configuration;
+import org.springframework.http.client.JdkClientHttpRequestFactory;
+import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
+import org.springframework.web.client.RestClient;
+
+import java.net.http.HttpClient;
+import java.time.Duration;
+
+@Configuration(proxyBeanMethods = false)
+class RolloverCoreHttpConfiguration {
+    @Bean
+    RestClient rolloverCoreRestClient(ObjectMapper mapper) {
+        HttpClient transport = HttpClient.newBuilder()
+                .connectTimeout(Duration.ofSeconds(5))
+                .followRedirects(HttpClient.Redirect.NEVER)
+                .build();
+        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(transport);
+        factory.setReadTimeout(Duration.ofSeconds(30));
+        return RestClient.builder().requestFactory(factory)
+                .messageConverters(converters -> {
+                    converters.removeIf(MappingJackson2HttpMessageConverter.class::isInstance);
+                    converters.add(new MappingJackson2HttpMessageConverter(mapper));
+                })
+                .build();
+    }
+}
```

<a id="timedepositrolloveraudit-java"></a>

## `src/main/java/com/ocbc/ms/deposit/repository/entity/TimeDepositRolloverAudit.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/repository/entity/TimeDepositRolloverAudit.java b/src/main/java/com/ocbc/ms/deposit/repository/entity/TimeDepositRolloverAudit.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/repository/entity/TimeDepositRolloverAudit.java
@@ -0,0 +1,35 @@
+package com.ocbc.ms.deposit.repository.entity;
+
+import jakarta.persistence.Entity;
+import jakarta.persistence.Id;
+import jakarta.persistence.Table;
+import lombok.AccessLevel;
+import lombok.AllArgsConstructor;
+import lombok.Builder;
+import lombok.NoArgsConstructor;
+
+import java.time.Instant;
+import java.util.UUID;
+
+@Entity
+@Table(name = "t_deposit_rollover_audit")
+@Builder
+@AllArgsConstructor(access = AccessLevel.PRIVATE)
+@NoArgsConstructor(access = AccessLevel.PROTECTED)
+public class TimeDepositRolloverAudit {
+    @Id
+    private UUID groupId;
+    private Instant completedAt;
+    private String orgId;
+    private String bankRef;
+    private String customerRef;
+    private String depositAccountNo;
+    private String depositAccountType;
+    private String depositCurrency;
+    private String relationAccountNo;
+    private String relationAccountType;
+    private String relationBranch;
+    private String relationCurrency;
+    private String oldRenewalCode;
+    private String newRenewalCode;
+}
```

<a id="v4-7__create_time_deposit_rollover_audit-sql"></a>

## `src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql`

```diff
diff --git a/src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql b/src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql
new file mode 100644
--- /dev/null
+++ b/src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql
@@ -0,0 +1,16 @@
+CREATE TABLE t_deposit_rollover_audit (
+    group_id UUID PRIMARY KEY,
+    completed_at TIMESTAMP WITH TIME ZONE NOT NULL,
+    org_id VARCHAR(36) NOT NULL,
+    bank_ref VARCHAR(50),
+    customer_ref VARCHAR(50),
+    deposit_account_no VARCHAR(35) NOT NULL,
+    deposit_account_type VARCHAR(20) NOT NULL,
+    deposit_currency VARCHAR(3) NOT NULL,
+    relation_account_no VARCHAR(35) NOT NULL,
+    relation_account_type VARCHAR(20) NOT NULL,
+    relation_branch VARCHAR(10) NOT NULL,
+    relation_currency VARCHAR(3) NOT NULL,
+    old_renewal_code VARCHAR(1) NOT NULL,
+    new_renewal_code VARCHAR(1) NOT NULL
+);
```
