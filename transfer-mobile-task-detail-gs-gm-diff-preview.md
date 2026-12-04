# Pratinjau diff Mobile Task Detail untuk GS dan GM

- Endpoint khusus Payroll dan Management Payroll memakai sumber GIRO/ITS, entitlement VIEW per produk, validasi organisasi, routing signature set, dan masking GIRO.
- Tata letak, pagination, action, dan status memakai kontrak mobile. Label tersedia dalam EN, ID, dan zh_CN.
- Scope sumber mencakup `ms-fund-transfer-svc`, `ms-lib-fund-transfer-core`, test source, dan dokumentasi mobile.
- Verifikasi dilakukan secara statis. Diff dinormalisasi ke LF agar dapat ditinjau. Build, aplikasi, dan tests tidak dijalankan.

````diff
diff --git a/docs/mobile-task-detail-dev-guide.md b/docs/mobile-task-detail-dev-guide.md
index aab3494..9d891e9 100644
--- a/docs/mobile-task-detail-dev-guide.md
+++ b/docs/mobile-task-detail-dev-guide.md
@@ -302,6 +302,20 @@ public TaskDetailActionPolicy actionPolicy() {
 master, task, referenceDataClient)` builds the context; assert section ids, field keys,
 formatted values, and `verify` ref-data call counts.
 
+### GS Payroll and GM Management Payroll
+
+The [mobile contract](../mobile-task-detail-api.md#13-gs-payroll-and-gm-management-payroll) lists the product-specific routes.
+Both products use the GIRO workflow and ITS as their data source. `GIROPaymentService` checks the product and
+organisation before loading the current group and payees. Its existing signature-set selection and masking rules
+are applied to the preview and paginated payees. `PayrollMobileTaskDetailService` adapts that data for the shared
+layout in `AbstractTaskDetailContent`. `PayrollTaskDetailContent` supplies the payee fields and product labels.
+LFT providers continue to use `AbstractTaskDetailContentProvider`, which combines the shared layout with the SPI.
+
+The stable transfer codes are `GS` and `GM`. Footer actions require a workflow action plus entitlement
+for the actual GIRO function code and debit account. UI status is read from the current ITS group and falls back to
+workflow state for older records. The stored maker is displayed as `submitted-by`. Rejection remarks use the
+`rejection-reason` field. Labels and status descriptions use the existing EN, ID, and zh_CN bundles.
+
 ## 5. How to add …
 
 | What | Where |
diff --git a/docs/mobile-task-detail-translations.md b/docs/mobile-task-detail-translations.md
index 2a09b5c..10f0de5 100644
--- a/docs/mobile-task-detail-translations.md
+++ b/docs/mobile-task-detail-translations.md
@@ -58,9 +58,23 @@ Rules:
 | bifast.section.notify-payee | Notify payee of successful transfer | Beri tahu penerima tentang transfer yang berhasil | 通知收款人转账成功 | draft |
 | bifast.label.notify-email | Email | Email | 电子邮件 | draft |
 | bifast.label.notify-remarks | Remarks | Catatan | 备注 | draft |
+| payroll.transaction-type | Payroll | Payroll | Payroll | draft |
+| payroll.management-transaction-type | Management Payroll | Management Payroll | Management Payroll | draft |
+| payroll.label.rejection-reason | Rejection reason | Alasan penolakan | 拒绝原因 | draft |
 
 Review status values: `draft` (not reviewed yet), `in-review`, `approved`.
 
+### Payroll status entries
+
+These keys use the `lft-mobile-task-detail-status` bundles with the same prefix.
+
+| Key | English | Indonesian | Chinese | Review status |
+|---|---|---|---|---|
+| status.PARTIALLY_SUCCESSFUL.label | Partially Successful | Berhasil Sebagian | 部分成功 | draft |
+| status.PARTIALLY_SUCCESSFUL.desc | Some payments in this batch were processed successfully. | Sebagian pembayaran dalam batch ini berhasil diproses. | 此批次中的部分付款已成功处理。 | draft |
+| status.PARTIALLY_REJECTED.label | Partially Rejected | Ditolak Sebagian | 部分被拒绝 | draft |
+| status.PARTIALLY_REJECTED.desc | Some payments in this batch were rejected. | Sebagian pembayaran dalam batch ini ditolak. | 此批次中的部分付款被拒绝。 | draft |
+
 ## Section B – Drafts not in use yet
 
 Add new wording here before it goes into code, for example labels for a new product or a future feature. Follow the key conventions below.
diff --git a/mobile-task-detail-api.md b/mobile-task-detail-api.md
index 5406606..911d380 100644
--- a/mobile-task-detail-api.md
+++ b/mobile-task-detail-api.md
@@ -47,7 +47,26 @@ GET /v1/local-fund-transfer/mobile/task-detail/{workflow-id}/payees?page={n}&siz
 The embedded `payee-details` section in the task-detail response is **capped at 5 cards**
 (`badge` carries the real total). Use this endpoint for "see all".
 
-### 1.3 Envelope (`BaseMobileResponse<T>`)
+### 1.3 GS Payroll and GM Management Payroll
+
+| Product | Task detail (GET) | Payees (GET) | Entitlement |
+|---|---|---|---|
+| `GS` Payroll | `/v1/giro-payroll/mobile/task-detail/{workflow-id}` | `/v1/giro-payroll/mobile/task-detail/{workflow-id}/payees` | `GS` + `VIEW` |
+| `GM` Management Payroll | `/v1/giro-mgmt-payroll/mobile/task-detail/{workflow-id}` | `/v1/giro-mgmt-payroll/mobile/task-detail/{workflow-id}/payees` | `GM` + `VIEW` |
+
+Both routes use the mobile envelope and `x-lang-id`. The task ID is the workflow UUID.
+The response contains a localized `data.status` object with `code`, `label`, and `description`.
+For example, ITS `RETURNED BY AUTHORISER` is exposed as `REJECTED_BY_AUTHORISER`.
+`PARTIALLY_SUCCESSFUL` and `PARTIALLY_REJECTED` use the same localized status dictionary as the other codes.
+
+The service checks the workflow and ITS group against the route product and the caller's organisation.
+The detail response previews up to five visible payees and the payees route accepts `page` and `size`
+(defaults `0` and `20`). GIRO signature-set routing and sensitive-field rules apply to both responses.
+The `submitted-by` field uses the stored creator. The `rejection-reason` field is returned for rejected
+transactions when a reason is available. Use the existing GIRO `/transactions/action/{actionType}` route for the
+selected product. The client sends `CANCEL` to that endpoint for the footer's `DELETE` action.
+
+### 1.4 Envelope (`BaseMobileResponse<T>`)
 
 ```json
 {
@@ -72,7 +91,7 @@ All payloads are serialized with `NON_NULL` — a property that is `null` is sim
 | `transferType` | string | Master `productCode`, e.g. `BIFAST` |
 | `transactionType` | string | `SINGLE` or `BATCH` |
 | `header` | object | `TaskDetailHeader` |
-| `status` | string enum | `NEW`, `PENDING_AUTH`, `AUTHORISED`, `REJECTED`, `CANCELLED`, `SUSPECT` |
+| `status` | object | Stable `code` and localized `label` and `description` |
 | `amount` | object | `TaskDetailAmount` — may be absent |
 | `sections` | array | `TaskDetailSection[]` — may be empty |
 | `footer` | object | `TaskDetailFooter` |
@@ -564,8 +583,6 @@ Same SIT record; only display text changes — values, codes, amounts and dates
 
 ## 10. Known gaps / out of scope
 
-- **Localized status label + legend** — the `status` enum is English-only today; a localized
-  label/legend is a separate feature.
 - **BIFAST purpose on the web detail screen** — the web `getTaskDetails` does not show it
   because the save path does not persist `trx_purpose`/`transfer_purpose`; the mobile
   purpose field additionally reads the workflow detail to cover in-flight tasks.
diff --git a/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/PayrollMobileTaskDetailController.java b/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/PayrollMobileTaskDetailController.java
new file mode 100644
index 0000000..c4659ba
--- /dev/null
+++ b/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/PayrollMobileTaskDetailController.java
@@ -0,0 +1,84 @@
+package com.ocbc.ms.fundtransfer.svc.corporate.controller;
+
+import com.ocbc.ms.core.exception.GenericBadException;
+import com.ocbc.ms.cust.entitlement.sdk.annotation.ValidatedCustEntitlementAction;
+import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.payroll.PayrollMobileTaskDetailService;
+import com.ocbc.ms.fundtransfer.lib.model.enums.ResponseStatusEnum;
+import com.ocbc.ms.fundtransfer.svc.bv.corporate.model.BaseMobileResponse;
+import lombok.RequiredArgsConstructor;
+import lombok.extern.slf4j.Slf4j;
+import org.springframework.data.domain.Page;
+import org.springframework.data.domain.Pageable;
+import org.springframework.data.domain.Sort;
+import org.springframework.data.web.PageableDefault;
+import org.springframework.http.MediaType;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.PathVariable;
+import org.springframework.web.bind.annotation.RequestMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.Locale;
+import java.util.UUID;
+import java.util.function.Supplier;
+
+@Slf4j
+@RestController
+@RequiredArgsConstructor
+@RequestMapping(value = GIROConstants.REQUEST_MAPPING_RESOURCE_VERSION, produces = MediaType.APPLICATION_JSON_VALUE)
+public class PayrollMobileTaskDetailController {
+
+    private static final String PAYROLL_TASK = GIROConstants.REQUEST_MAPPING_GIRO_PAYROLL + "/mobile/task-detail/{workflow-id}";
+    private static final String MANAGEMENT_TASK = GIROConstants.REQUEST_MAPPING_GIRO_MGMT_PAYROLL + "/mobile/task-detail/{workflow-id}";
+
+    private final PayrollMobileTaskDetailService taskDetailService;
+
+    @GetMapping(PAYROLL_TASK)
+    @ValidatedCustEntitlementAction(productCode = GIROConstants.PAYROLL_PRODUCT_CODE, actionCode = GIROConstants.VIEW_ACTION)
+    public BaseMobileResponse<MobileTaskDetailResponseDTO> getPayrollTask(@PathVariable("workflow-id") UUID workflowId) {
+        return read(workflowId, () -> taskDetailService.getTaskDetail(workflowId, GIROConstants.PAYROLL_PRODUCT_CODE));
+    }
+
+    @GetMapping(MANAGEMENT_TASK)
+    @ValidatedCustEntitlementAction(productCode = GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE, actionCode = GIROConstants.VIEW_ACTION)
+    public BaseMobileResponse<MobileTaskDetailResponseDTO> getManagementPayrollTask(@PathVariable("workflow-id") UUID workflowId) {
+        return read(workflowId, () -> taskDetailService.getTaskDetail(workflowId, GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE));
+    }
+
+    @GetMapping(PAYROLL_TASK + "/payees")
+    @ValidatedCustEntitlementAction(productCode = GIROConstants.PAYROLL_PRODUCT_CODE, actionCode = GIROConstants.VIEW_ACTION)
+    public BaseMobileResponse<Page<TaskDetailListItem>> getPayrollPayees(@PathVariable("workflow-id") UUID workflowId,
+            @PageableDefault(size = 20, sort = "createdTime", direction = Sort.Direction.DESC) Pageable pageable) {
+        return read(workflowId, () -> taskDetailService.getPayees(workflowId, GIROConstants.PAYROLL_PRODUCT_CODE, pageable));
+    }
+
+    @GetMapping(MANAGEMENT_TASK + "/payees")
+    @ValidatedCustEntitlementAction(productCode = GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE, actionCode = GIROConstants.VIEW_ACTION)
+    public BaseMobileResponse<Page<TaskDetailListItem>> getManagementPayrollPayees(@PathVariable("workflow-id") UUID workflowId,
+            @PageableDefault(size = 20, sort = "createdTime", direction = Sort.Direction.DESC) Pageable pageable) {
+        return read(workflowId, () -> taskDetailService.getPayees(workflowId, GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE, pageable));
+    }
+
+    private <T> BaseMobileResponse<T> read(UUID workflowId, Supplier<T> inquiry) {
+        try {
+            return BaseMobileResponse.<T>builder().status(ResponseStatusEnum.SUCCESS).data(inquiry.get()).build();
+        } catch (GenericBadException e) {
+            log.warn("Payroll mobile task detail business error workflowId={} code={}", workflowId, e.getErrorCode().getLocalCode());
+            return BaseMobileResponse.<T>builder()
+                    .status(ResponseStatusEnum.FAILED)
+                    .errorCode(e.getErrorCode().getLocalCode())
+                    .description(e.getErrorCode().getDescription(Locale.getDefault()))
+                    .errorInfo(e.getErrorInfo())
+                    .build();
+        } catch (Exception e) {
+            log.error("Payroll mobile task detail inquiry failed workflowId={}", workflowId, e);
+            return BaseMobileResponse.<T>builder()
+                    .status(ResponseStatusEnum.FAILED)
+                    .errorCode("LFT9999")
+                    .description("Unexpected internal error. Please try again later.")
+                    .build();
+        }
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/mobile/taskdetail/TaskDetailStatusEnum.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/mobile/taskdetail/TaskDetailStatusEnum.java
index 00e5240..582dfa6 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/mobile/taskdetail/TaskDetailStatusEnum.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/mobile/taskdetail/TaskDetailStatusEnum.java
@@ -19,5 +19,7 @@ public enum TaskDetailStatusEnum {
     REPUSH_APPROVED,
     REPUSHED_PENDING_AUTHORISATION,
     SAVED,
-    WAITING_FOR_ACCOUNT_RELEASE
+    WAITING_FOR_ACCOUNT_RELEASE,
+    PARTIALLY_SUCCESSFUL,
+    PARTIALLY_REJECTED
 }
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentService.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentService.java
index d581fd0..d997b7f 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentService.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentService.java
@@ -25,6 +25,7 @@ import com.ocbc.ms.fundtransfer.lib.corporate.model.response.ErrorResp;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.common.TaskDetailCommonService;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.common.ViewSensitiveService;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.giro.common.its.converter.TrxRecGrpDetlObjToGiroReqConverter;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.enums.LocalFundTransferErrorCode;
 import com.ocbc.ms.fundtransfer.lib.corporate.utils.StringEscapeUtils;
 import com.ocbc.ms.fundtransfer.lib.corporate.utils.ValidateUtils;
 import com.ocbc.ms.lib.dialect.specification.SearchCriteria;
@@ -187,15 +188,46 @@ public class GIROPaymentService {
         return transactionRecordDTOList;
     }
 
-    public WorkflowTaskWithHistoryDTO getBatchTaskDetailsByWorkFlowId (UUID workflowId, Pageable pageable, boolean isPaged){
-        if (!isPaged) {
-            pageable = Pageable.unpaged();
+    public WorkflowTaskWithHistoryDTO getBatchTaskDetailsByWorkFlowId(UUID workflowId, Pageable pageable, boolean isPaged) {
+        log.info("GET /v1/workflow/tasks/{}/detail", workflowId);
+        WorkflowTaskWithHistoryDTO task = getWorkflowTaskWithHist(workflowId);
+        TransactionRecordGroupDTO group = objectMapper.convertValue(task.getDetail(), TransactionRecordGroupDTO.class);
+        populateBatchTaskDetails(task, group, isPaged ? pageable : Pageable.unpaged(), false);
+        task.setFirstWorkflowTaskHistory(null);
+        task.setLastWorkflowTaskHistory(null);
+        task.setWorkflowTaskHistories(null);
+        return task;
+    }
+
+    public WorkflowTaskWithHistoryDTO getPayrollMobileTaskDetails(UUID workflowId, String productCode, Pageable pageable) {
+        if (!GIROConstants.PAYROLL_PRODUCT_CODE.equals(productCode)
+                && !GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE.equals(productCode)) {
+            throw new GenericBadException(LocalFundTransferErrorCode.TRANSFER_TYPE_NOT_RECOGNIZED);
+        }
+        WorkflowTaskWithHistoryDTO task = getWorkflowTaskWithHist(workflowId);
+        TransactionRecordGroupDTO workflowGroup = objectMapper.convertValue(task.getDetail(), TransactionRecordGroupDTO.class);
+        if (workflowGroup == null || workflowGroup.getTransactionRecordGroupId() == null
+                || task.getState() == null || task.getState().getContext() == null
+                || !productCode.equals(workflowGroup.getGroupType())
+                || !workflowGroup.getTransactionRecordGroupId().toString().equals(task.getTransactionId())) {
+            throw new GenericBadException(LocalFundTransferErrorCode.TRANSACTION_NOT_FOUND);
+        }
+        RequestHeader header = requestSynchronizationManager.getCurrentRequestHeader();
+        ValidateUtils.validateOrgTransaction(workflowGroup, header);
+        TransactionRecordGroupDTO group = transactionRecordGroupQueryService.findById(
+                workflowGroup.getTransactionRecordGroupId(), false, false, false);
+        if (group == null || !productCode.equals(group.getGroupType())
+                || !workflowGroup.getTransactionRecordGroupId().equals(group.getTransactionRecordGroupId())) {
+            throw new GenericBadException(LocalFundTransferErrorCode.TRANSACTION_NOT_FOUND);
         }
+        populateBatchTaskDetails(task, group, pageable, true);
+        return task;
+    }
 
-        log.info("GET /v1/workflow/tasks/{}/detail", workflowId);
+    private void populateBatchTaskDetails(WorkflowTaskWithHistoryDTO workflowTaskWithHistoryDTO,
+                                          TransactionRecordGroupDTO transactionRecordGroupDTO,
+                                          Pageable pageable, boolean mobilePayroll) {
         List<TransactionRecordDTO> filteredRecords = new ArrayList<>();
-        WorkflowTaskWithHistoryDTO workflowTaskWithHistoryDTO = getWorkflowTaskWithHist(workflowId);
-        TransactionRecordGroupDTO transactionRecordGroupDTO = objectMapper.convertValue(workflowTaskWithHistoryDTO.getDetail(),TransactionRecordGroupDTO.class);
         String productCode = transactionRecordGroupDTO.getGroupType();
         RequestHeader requestHeader = requestSynchronizationManager.getCurrentRequestHeader();
         ValidateUtils.validateOrgTransaction(transactionRecordGroupDTO, requestHeader);
@@ -244,8 +276,16 @@ public class GIROPaymentService {
                 jsonNodeList.add(objectMapper.convertValue(transactionRecordDTO,JsonNode.class));
             }
             ObjectNode objectNode = objectMapper.convertValue(transactionRecordGroupDTO.getGroupDetail(),ObjectNode.class);
-            if(!viewSensitiveService.checkViewSensitive(entitlementReqDTO,objectNode,userRoleEntitlementDTO)){
-                viewSensitiveService.updateSensitiveField(productCode,jsonNodeList,transactionRecordGroupDTO.getTransactionType(),giroSettings.getViewSensitive(),DETAIL);
+            boolean viewSensitive = viewSensitiveService.checkViewSensitive(entitlementReqDTO, objectNode, userRoleEntitlementDTO);
+            if (mobilePayroll) {
+                objectNode.put("viewSensitive", viewSensitive);
+            }
+            if (!viewSensitive) {
+                String transactionType = transactionRecordGroupDTO.getTransactionType();
+                if (mobilePayroll && !TransactionType.SINGLE.name().equals(transactionType)) {
+                    transactionType = TransactionType.BATCH.name();
+                }
+                viewSensitiveService.updateSensitiveField(productCode, jsonNodeList, transactionType, giroSettings.getViewSensitive(), DETAIL);
             }
             transactionRecordGroupDTO.setGroupDetail(objectMapper.convertValue(objectNode, GIRORequestDTO.class));
             filteredRecords.clear();
@@ -255,7 +295,8 @@ public class GIROPaymentService {
             recordDTOPage = new PageImpl<>(filteredRecords,pageable, recordDTOPage.getTotalElements());
         }
         log.info("return task detail to mfe");
-        return mapTransactionRecords(workflowTaskWithHistoryDTO,filteredRecords,transactionRecordGroupDTO,recordDTOPage,showAuthAmountBanner,sigSetList);
+        mapTransactionRecords(workflowTaskWithHistoryDTO, filteredRecords, transactionRecordGroupDTO,
+                recordDTOPage, showAuthAmountBanner, sigSetList, mobilePayroll);
     }
 
     private Page<TransactionRecordDTO> queryITSWithGrpIdAndSigSet(TransactionRecordGroupDTO transactionRecordGroupDTO,Pageable pageable,List<String> sigSetList,List<TransactionRecordDTO> filteredRecords){
@@ -272,19 +313,20 @@ public class GIROPaymentService {
         return trxnRecordsPage;
     }
 
-    private WorkflowTaskWithHistoryDTO mapTransactionRecords(WorkflowTaskWithHistoryDTO workflowTaskWithHistoryDTO, List<TransactionRecordDTO> filteredRecords, TransactionRecordGroupDTO transactionRecordGroupDTO,Page<TransactionRecordDTO> recordDTOPage, boolean showAuthAmountBanner,List<String> sigSetList){
+    private void mapTransactionRecords(WorkflowTaskWithHistoryDTO workflowTaskWithHistoryDTO,
+                                       List<TransactionRecordDTO> filteredRecords, TransactionRecordGroupDTO transactionRecordGroupDTO,
+                                       Page<TransactionRecordDTO> recordDTOPage, boolean showAuthAmountBanner,
+                                       List<String> sigSetList, boolean mobilePayroll) {
 
         transactionRecordGroupDTO.setTransactionRecords(filteredRecords);
         GIRORequestDTO trxnReq = objectMapper.convertValue(transactionRecordGroupDTO.getGroupDetail(),GIRORequestDTO.class);
         trxnReq.setViewAuthorizationAmount(showAuthAmountBanner);
-        trxnReq.setTotalAuthorizationAmount(getTotalAuthorizationAmount(transactionRecordGroupDTO,sigSetList,showAuthAmountBanner));
+        if (!mobilePayroll || showAuthAmountBanner) {
+            trxnReq.setTotalAuthorizationAmount(getTotalAuthorizationAmount(transactionRecordGroupDTO, sigSetList, showAuthAmountBanner));
+        }
         trxnReq.setDetailsPage(recordDTOPage.map(trxRecGrpDetlObjToGiroReqConverter::transformGIROTransactionRecordDTO));
         transactionRecordGroupDTO.setGroupDetail(trxnReq);
         workflowTaskWithHistoryDTO.setDetail(transactionRecordGroupDTO);
-        workflowTaskWithHistoryDTO.setFirstWorkflowTaskHistory(null);
-        workflowTaskWithHistoryDTO.setLastWorkflowTaskHistory(null);
-        workflowTaskWithHistoryDTO.setWorkflowTaskHistories(null);
-        return workflowTaskWithHistoryDTO;
     }
 
     public void sensitiveChecking(TransactionRecordGroupDTO transactionRecordGroupDTO){
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java
index 21eeaf7..1dd9089 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java
@@ -10,6 +10,7 @@ import org.springframework.stereotype.Component;
 import java.util.Comparator;
 import java.util.List;
 import java.util.Set;
+import java.util.function.Supplier;
 
 @Component
 @RequiredArgsConstructor
@@ -26,6 +27,17 @@ public class TaskDetailActionResolver {
     private final TaskDetailEntitlementReader entitlementReader;
 
     public List<TaskDetailAction> resolve(TaskDetailActionPolicy policy, TaskDetailContext ctx) {
+        return resolve(policy, ctx, () -> entitlementReader.getEntitledActions(
+                ctx.master().getProductCode(), ctx.master().getDebitAccountNo()));
+    }
+
+    public List<TaskDetailAction> resolveForFunction(TaskDetailActionPolicy policy, TaskDetailContext ctx, String functionCode) {
+        return resolve(policy, ctx, () -> entitlementReader.getEntitledActionsForFunction(
+                functionCode, ctx.master().getDebitAccountNo()));
+    }
+
+    private List<TaskDetailAction> resolve(TaskDetailActionPolicy policy, TaskDetailContext ctx,
+                                           Supplier<Set<String>> entitledActions) {
         List<ActionCandidate> candidates = policy.candidates(ctx.master(), ctx.workflowStateName());
         if (candidates.isEmpty()) {
             return List.of();
@@ -34,8 +46,7 @@ public class TaskDetailActionResolver {
         if (taskActions == null || taskActions.isEmpty()) {
             return List.of();
         }
-        Set<String> entitled = entitlementReader.getEntitledActions(
-                ctx.master().getProductCode(), ctx.master().getDebitAccountNo());
+        Set<String> entitled = entitledActions.get();
         if (entitled.isEmpty()) {
             return List.of();
         }
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailEntitlementReader.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailEntitlementReader.java
index f5725ad..e016c8d 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailEntitlementReader.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailEntitlementReader.java
@@ -22,7 +22,14 @@ public class TaskDetailEntitlementReader {
 
     public Set<String> getEntitledActions(String productCode, String debitAccountNo) {
         try {
-            String functionCode = LocalFundTransferTypeEnum.fromCode(productCode).getEntitlement();
+            return getEntitledActionsForFunction(LocalFundTransferTypeEnum.fromCode(productCode).getEntitlement(), debitAccountNo);
+        } catch (RuntimeException e) {
+            return Set.of();
+        }
+    }
+
+    public Set<String> getEntitledActionsForFunction(String functionCode, String debitAccountNo) {
+        try {
             EntitlementReqDTO request = EntitlementReqDTO.builder()
                     .functionCodes(List.of(functionCode))
                     .build();
@@ -40,7 +47,7 @@ public class TaskDetailEntitlementReader {
             // action resolver hide ALL footer buttons. Log at ERROR with the identifying
             // context so the "buttons disappeared" case is diagnosable in production.
             log.error("[taskdetail] entitlement lookup FAILED for productCode={}, debitAccountNo={}; "
-                    + "task-detail actions will be hidden (fail-closed)", productCode, debitAccountNo, e);
+                    + "task-detail actions will be hidden (fail-closed)", functionCode, debitAccountNo, e);
             return Set.of();
         }
     }
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
index d7104f6..072afb3 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
@@ -1,5 +1,6 @@
 package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core;
 
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusDTO;
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusInfoDTO;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
@@ -39,13 +40,22 @@ public class TaskDetailStatusDictionaryService {
         Locale locale = localeResolver.resolve();
         List<TaskDetailStatusInfoDTO> result = new ArrayList<>(TaskDetailStatusEnum.values().length);
         for (TaskDetailStatusEnum status : TaskDetailStatusEnum.values()) {
-            String base = KEY_PREFIX + status.name();
+            TaskDetailStatusDTO translated = describe(status, locale);
             result.add(TaskDetailStatusInfoDTO.builder()
-                    .code(status.name())
-                    .label(statusMessageSource.getMessage(base + ".label", null, locale))
-                    .description(statusMessageSource.getMessage(base + ".desc", null, locale))
+                    .code(translated.getCode())
+                    .label(translated.getLabel())
+                    .description(translated.getDescription())
                     .build());
         }
         return result;
     }
+
+    public TaskDetailStatusDTO describe(TaskDetailStatusEnum status, Locale locale) {
+        String base = KEY_PREFIX + status.name();
+        return TaskDetailStatusDTO.builder()
+                .code(status.name())
+                .label(statusMessageSource.getMessage(base + ".label", null, locale))
+                .description(statusMessageSource.getMessage(base + ".desc", null, locale))
+                .build();
+    }
 }
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailService.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailService.java
new file mode 100644
index 0000000..84c4914
--- /dev/null
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailService.java
@@ -0,0 +1,167 @@
+package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.payroll;
+
+import com.ocbc.ms.core.exception.GenericBadException;
+import com.ocbc.ms.fundtransfer.lib.corporate.entity.LocalFundTransfer;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.AccountDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRODetailDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRORequestDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAction;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFooter;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.GIROPaymentService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.enums.LocalFundTransferErrorCode;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailActionResolver;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailContext;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailStatusDictionaryService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.format.TaskDetailFormatter;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLabels;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.AbstractTaskDetailContent;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.DefaultTaskDetailActionPolicy;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.TaskDetailBody;
+import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
+import com.ocbc.ms.lib.its.model.enums.TransactionGroupStatusType;
+import com.ocbc.ms.lib.workflow.model.dto.WorkflowTaskWithHistoryDTO;
+import lombok.RequiredArgsConstructor;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.data.domain.Page;
+import org.springframework.data.domain.PageRequest;
+import org.springframework.data.domain.Pageable;
+import org.springframework.data.domain.Sort;
+import org.springframework.stereotype.Service;
+
+import java.time.ZoneId;
+import java.util.List;
+import java.util.Locale;
+import java.util.UUID;
+
+@Service
+@RequiredArgsConstructor
+public class PayrollMobileTaskDetailService {
+
+    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
+
+    private final GIROPaymentService giroPaymentService;
+    private final TaskDetailLabels labels;
+    private final TaskDetailFormatter formatter;
+    private final TaskDetailActionResolver actionResolver;
+    private final TaskDetailStatusDictionaryService statusDictionary;
+
+    public MobileTaskDetailResponseDTO getTaskDetail(UUID workflowId, String productCode) {
+        Pageable preview = PageRequest.of(0, AbstractTaskDetailContent.MAX_PAYEE_CARDS,
+                Sort.by(Sort.Direction.DESC, "createdTime"));
+        PayrollTask payroll = loadTask(workflowId, productCode, preview);
+        if (payroll.detail().getDetailsPage().isEmpty()) {
+            throw new GenericBadException(LocalFundTransferErrorCode.TRANSACTION_NOT_FOUND);
+        }
+
+        PayrollTaskDetailContent content = new PayrollTaskDetailContent(productCode, payroll.detail().isViewSensitive());
+        TaskDetailBody body = content.buildBody(payroll.context(), payroll.detail().getDetailsPage().getContent());
+        List<TaskDetailAction> actions = switch (payroll.status()) {
+            case NEW, SAVED, PENDING_AUTH, PENDING_VERIFICATION, REJECTED, REJECTED_BY_AUTHORISER, RECALLED ->
+                    actionResolver.resolveForFunction(DefaultTaskDetailActionPolicy.INSTANCE, payroll.context(), productCode);
+            default -> List.of();
+        };
+        return MobileTaskDetailResponseDTO.builder()
+                .transferType(productCode)
+                .transactionType(body.getTransactionType())
+                .header(body.getHeader())
+                .status(statusDictionary.describe(payroll.status(), payroll.context().labels().locale()))
+                .amount(body.getAmount())
+                .sections(body.getSections())
+                .footer(TaskDetailFooter.builder()
+                        .caption(payroll.context().labels().get("common.footer.caption"))
+                        .actions(actions)
+                        .build())
+                .build();
+    }
+
+    public Page<TaskDetailListItem> getPayees(UUID workflowId, String productCode, Pageable pageable) {
+        PayrollTask payroll = loadTask(workflowId, productCode, pageable);
+        PayrollTaskDetailContent content = new PayrollTaskDetailContent(productCode, payroll.detail().isViewSensitive());
+        return payroll.detail().getDetailsPage().map(row -> content.toPayeeItem(payroll.context(), row));
+    }
+
+    private PayrollTask loadTask(UUID workflowId, String productCode, Pageable pageable) {
+        WorkflowTaskWithHistoryDTO task = giroPaymentService.getPayrollMobileTaskDetails(workflowId, productCode, pageable);
+        TransactionRecordGroupDTO group = (TransactionRecordGroupDTO) task.getDetail();
+        GIRORequestDTO detail = (GIRORequestDTO) group.getGroupDetail();
+        TaskDetailStatusEnum status = resolveStatus(group, task, detail);
+        LocalFundTransfer display = toDisplayData(group, detail, status);
+        TaskDetailContext context = new TaskDetailContext(display, task, null, labels.bind(), formatter, null, null);
+        return new PayrollTask(detail, context, status);
+    }
+
+    private LocalFundTransfer toDisplayData(TransactionRecordGroupDTO group, GIRORequestDTO detail,
+                                             TaskDetailStatusEnum status) {
+        AccountDTO account = detail.getAccount();
+        LocalFundTransfer result = new LocalFundTransfer();
+        result.setProductCode(group.getGroupType());
+        result.setDebitAccountNo(StringUtils.firstNonBlank(account == null ? null : account.getAccountNo(), detail.getFromAccountNo()));
+        result.setDebitAccountName(StringUtils.firstNonBlank(account == null ? null : account.getAccountName(), detail.getFromAccountName()));
+        result.setDebitAccountCcy(StringUtils.firstNonBlank(account == null ? null : account.getCurrencyCode(), detail.getFromAccountCurrencyCode()));
+        result.setPaymentCurrency(result.getDebitAccountCcy());
+        result.setPaymentAmount(detail.isViewAuthorizationAmount() ? detail.getTotalAuthorizationAmount() : detail.getTotalAmount());
+        result.setTotalItems(Math.toIntExact(detail.getDetailsPage().getTotalElements()));
+        result.setBatchNo(StringUtils.defaultIfBlank(detail.getBatchNo(), null));
+        result.setClientRef(StringUtils.defaultIfBlank(detail.getCustomerReferenceNo(), null));
+        result.setBankRef(StringUtils.firstNonBlank(group.getReferenceNumber(), detail.getTrxnReferenceNo()));
+        result.setCreatedBy(StringUtils.defaultIfBlank(detail.getCreateBy(), null));
+        result.setDescription(detail.isViewSensitive() ? StringUtils.defaultIfBlank(detail.getRemarks(), null) : null);
+        result.setBusinessStatusId(switch (status) {
+            case PENDING_AUTH, PENDING_VERIFICATION -> "PENDING";
+            case REJECTED_BY_AUTHORISER -> "REJECTED";
+            default -> status.name();
+        });
+        if (status == TaskDetailStatusEnum.REJECTED || status == TaskDetailStatusEnum.REJECTED_BY_AUTHORISER) {
+            result.setRejectReason(StringUtils.defaultIfBlank(detail.getReasonForRejection(), null));
+        }
+        result.setIsSaveBeneficiary(detail.isAddPayee() ? "Y" : "N");
+        if (detail.getValueDate() != null) {
+            result.setEffectiveDate(detail.getValueDate().atStartOfDay(JAKARTA).toOffsetDateTime());
+        }
+        return result;
+    }
+
+    private TaskDetailStatusEnum resolveStatus(TransactionRecordGroupDTO group, WorkflowTaskWithHistoryDTO task,
+                                               GIRORequestDTO detail) {
+        TaskDetailStatusEnum current = mapStatus(group.getCustomizedStatus());
+        if (current != null) {
+            return current;
+        }
+        String workflowState = task.getState() == null ? detail.getWorkflowStatus() : task.getState().getStateName();
+        if (TransactionGroupStatusType.SUCCESSFUL.equals(group.getStatus())) {
+            return TaskDetailStatusEnum.SUCCESSFUL;
+        }
+        if (TransactionGroupStatusType.UNSUCCESSFUL.equals(group.getStatus()) && !"REJECTED".equals(workflowState)) {
+            return TaskDetailStatusEnum.UNSUCCESSFUL;
+        }
+        TaskDetailStatusEnum fallback = mapStatus(workflowState);
+        return fallback == null ? TaskDetailStatusEnum.NEW : fallback;
+    }
+
+    private TaskDetailStatusEnum mapStatus(String value) {
+        if (StringUtils.isBlank(value)) {
+            return null;
+        }
+        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
+        return switch (normalized) {
+            case "DRAFT", "SAVED" -> TaskDetailStatusEnum.SAVED;
+            case "PENDING", "PENDING_APPROVAL", "PENDING_AUTHORISATION" -> TaskDetailStatusEnum.PENDING_AUTH;
+            case "APPROVED", "APPROVAL_IN_PROGRESS" -> TaskDetailStatusEnum.AUTHORISED;
+            case "RETURNED_BY_AUTHORISER" -> TaskDetailStatusEnum.REJECTED_BY_AUTHORISER;
+            case "SUBMITTED_TO_BANK", "PENDING_CLEARANCE", "PROCESSING" -> TaskDetailStatusEnum.IN_PROGRESS;
+            default -> {
+                try {
+                    yield TaskDetailStatusEnum.valueOf(normalized);
+                } catch (IllegalArgumentException e) {
+                    yield null;
+                }
+            }
+        };
+    }
+
+    private record PayrollTask(GIRORequestDTO detail, TaskDetailContext context, TaskDetailStatusEnum status) {
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollTaskDetailContent.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollTaskDetailContent.java
new file mode 100644
index 0000000..02cf75f
--- /dev/null
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollTaskDetailContent.java
@@ -0,0 +1,96 @@
+package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.payroll;
+
+import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRODetailDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailContext;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.AbstractTaskDetailContent;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailFields;
+import org.apache.commons.lang3.StringUtils;
+
+import java.math.BigDecimal;
+import java.util.ArrayList;
+import java.util.Arrays;
+import java.util.List;
+
+final class PayrollTaskDetailContent extends AbstractTaskDetailContent<GIRODetailDTO> {
+
+    private final String productCode;
+    private final boolean viewSensitive;
+
+    PayrollTaskDetailContent(String productCode, boolean viewSensitive) {
+        this.productCode = productCode;
+        this.viewSensitive = viewSensitive;
+    }
+
+    @Override
+    protected String transactionTypeLabelKey() {
+        return GIROConstants.PAYROLL_PRODUCT_CODE.equals(productCode)
+                ? "payroll.transaction-type" : "payroll.management-transaction-type";
+    }
+
+    @Override
+    protected String payeeName(GIRODetailDTO row) {
+        return StringUtils.defaultIfBlank(row.getBeneficiaryName(), null);
+    }
+
+    @Override
+    protected String payeeBank(GIRODetailDTO row) {
+        return row.getBeneficiaryBankName();
+    }
+
+    @Override
+    protected String payeeAccount(GIRODetailDTO row) {
+        return row.getBeneficiaryAccountNo();
+    }
+
+    @Override
+    protected BigDecimal payeeAmount(GIRODetailDTO row) {
+        return row.getTransactionAmount();
+    }
+
+    @Override
+    protected String payeeCcy(GIRODetailDTO row) {
+        return row.getBeneficiaryAccountCurrencyCode();
+    }
+
+    @Override
+    protected TaskDetailFieldItem submittedBy(TaskDetailContext ctx) {
+        String creator = ctx.master().getCreatedBy();
+        return TaskDetailFields.text(TaskDetailFields.KEY_SUBMITTED_BY,
+                ctx.labels().get("common.label.submitted-by"), creator);
+    }
+
+    @Override
+    protected List<String> payeeDescLines(TaskDetailContext ctx, GIRODetailDTO row) {
+        List<String> lines = new ArrayList<>();
+        if (viewSensitive && Boolean.TRUE.equals(row.getNotifyBeneficiary())) {
+            lines.add(row.getBeneficiaryAdviceEmail());
+        }
+        lines.add(row.getOtherPaymentDetails());
+        return lines;
+    }
+
+    @Override
+    protected List<TaskDetailFieldItem> extraAdditionalFields(TaskDetailContext ctx, GIRODetailDTO row) {
+        String purpose = StringUtils.firstNonBlank(row.getPurposeOfpaymentDscp(), row.getPurposeOfpaymentCode());
+        String remarks = StringUtils.firstNonBlank(row.getOtherPaymentDetails(), ctx.master().getDescription());
+        List<TaskDetailFieldItem> fields = new ArrayList<>();
+        fields.add(TaskDetailFields.text(TaskDetailFields.KEY_PURPOSE_OF_TRANSFER,
+                ctx.labels().get("common.label.purpose-of-transfer"), purpose));
+        fields.add(TaskDetailFields.text(TaskDetailFields.KEY_REMARKS_FOR_PAYEE,
+                ctx.labels().get("common.label.remarks-for-payee"), remarks));
+        fields.add(rejectionReason(ctx));
+        return fields;
+    }
+
+    @Override
+    protected List<TaskDetailFieldItem> extraBatchAdditionalFields(TaskDetailContext ctx, List<GIRODetailDTO> rows) {
+        return Arrays.asList(TaskDetailFields.remarksForPayee(ctx), rejectionReason(ctx));
+    }
+
+    private TaskDetailFieldItem rejectionReason(TaskDetailContext ctx) {
+        return TaskDetailFields.text("rejection-reason", ctx.labels().get("payroll.label.rejection-reason"),
+                ctx.master().getRejectReason());
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContent.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContent.java
new file mode 100644
index 0000000..7ba2e86
--- /dev/null
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContent.java
@@ -0,0 +1,204 @@
+package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi;
+
+import com.ocbc.ms.fundtransfer.lib.corporate.entity.LocalFundTransfer;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmount;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmountItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailHeader;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailMoney;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.TransactionType;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailContext;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailFields;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailSections;
+import org.apache.commons.lang3.StringUtils;
+
+import java.math.BigDecimal;
+import java.util.ArrayList;
+import java.util.List;
+import java.util.Objects;
+
+public abstract class AbstractTaskDetailContent<D> {
+
+    public static final int MAX_PAYEE_CARDS = 5;
+
+    private static final String PAYEE_SEPARATOR = " \u2022 ";
+
+    public TaskDetailBody buildBody(TaskDetailContext ctx, List<D> rows) {
+        if (rows.size() > 1 && supportsBatch()) {
+            return buildBatchBody(ctx, rows);
+        }
+        return buildSingleBody(ctx, rows.get(0));
+    }
+
+    protected TaskDetailBody buildSingleBody(TaskDetailContext ctx, D row) {
+        LocalFundTransfer master = ctx.master();
+        TaskDetailHeader header = TaskDetailHeader.builder()
+                .label(ctx.labels().get("common.transfer-to"))
+                .title(payeeName(row))
+                .subtitle(TaskDetailFields.joinNonBlank(PAYEE_SEPARATOR, payeeBank(row), payeeAccount(row)))
+                .build();
+        TaskDetailAmount amount = TaskDetailAmount.builder()
+                .items(List.of(amountItem(ctx, ctx.labels().get("common.amount.single"),
+                        master.getPaymentAmount(), master.getPaymentCurrency())))
+                .build();
+
+        List<TaskDetailSection> sections = new ArrayList<>();
+        sections.add(TaskDetailSections.general(ctx, transactionTypeLabelKey(),
+                singleFeeField(ctx, row), extraGeneralFields(ctx, row)));
+        List<TaskDetailFieldItem> additionalFields = new ArrayList<>(extraAdditionalFields(ctx, row));
+        additionalFields.add(TaskDetailFields.yourReference(ctx));
+        sections.add(TaskDetailSections.additionalDetails(ctx, additionalFields));
+        sections.addAll(extraSingleSections(ctx, row));
+        sections.add(TaskDetailSections.savePayee(ctx));
+        sections.add(TaskDetailSections.reference(ctx, submittedBy(ctx)));
+
+        return TaskDetailBody.builder()
+                .transactionType(TransactionType.SINGLE.getCode())
+                .header(header)
+                .amount(amount)
+                .sections(dropEmptySections(sections))
+                .build();
+    }
+
+    protected TaskDetailBody buildBatchBody(TaskDetailContext ctx, List<D> rows) {
+        LocalFundTransfer master = ctx.master();
+        int total = master.getTotalItems() != null ? master.getTotalItems() : rows.size();
+        TaskDetailHeader header = TaskDetailHeader.builder()
+                .label(ctx.labels().get("common.transfer-to"))
+                .title(ctx.labels().get("common.payee-count", total))
+                .build();
+        TaskDetailAmount amount = TaskDetailAmount.builder()
+                .items(List.of(amountItem(ctx, ctx.labels().get("common.amount.total"),
+                        master.getPaymentAmount(), master.getDebitAccountCcy())))
+                .build();
+
+        List<TaskDetailSection> sections = new ArrayList<>();
+        List<TaskDetailFieldItem> generalExtra = new ArrayList<>();
+        generalExtra.add(TaskDetailFields.batchNo(ctx));
+        generalExtra.addAll(extraGeneralFields(ctx, rows.get(0)));
+        sections.add(TaskDetailSections.general(ctx, transactionTypeLabelKey(),
+                batchFeeField(ctx, rows), generalExtra));
+        List<TaskDetailFieldItem> additionalFields = new ArrayList<>(extraBatchAdditionalFields(ctx, rows));
+        additionalFields.add(TaskDetailFields.yourReference(ctx));
+        additionalFields.add(TaskDetailFields.ocbcReference(ctx));
+        additionalFields.add(submittedBy(ctx));
+        sections.add(TaskDetailSections.additionalDetails(ctx, additionalFields));
+        sections.add(TaskDetailSections.payeeList(ctx,
+                rows.stream().map(row -> toPayeeItem(ctx, row)).toList(), total));
+        sections.add(TaskDetailSections.savePayee(ctx));
+        sections.addAll(extraBatchSections(ctx, rows));
+
+        return TaskDetailBody.builder()
+                .transactionType(TransactionType.BATCH.getCode())
+                .header(header)
+                .amount(amount)
+                .sections(dropEmptySections(sections))
+                .build();
+    }
+
+    public TaskDetailListItem toPayeeItem(TaskDetailContext ctx, D row) {
+        String moneyValue = ctx.formatter().moneyWithCcy(payeeAmount(row), payeeCcy(row));
+        TaskDetailMoney amount = moneyValue == null ? null
+                : TaskDetailMoney.builder()
+                        .value(moneyValue)
+                        .ccy(StringUtils.isBlank(payeeCcy(row)) ? null : payeeCcy(row))
+                        .build();
+        List<String> desc = payeeDescLines(ctx, row).stream()
+                .filter(StringUtils::isNotBlank)
+                .toList();
+        return TaskDetailListItem.builder()
+                .title(payeeName(row))
+                .subtitle(TaskDetailFields.joinNonBlank(PAYEE_SEPARATOR, payeeBank(row), payeeAccount(row)))
+                .desc(desc.isEmpty() ? null : desc)
+                .amount(amount)
+                .build();
+    }
+
+    protected TaskDetailFieldItem singleFeeField(TaskDetailContext ctx, D row) {
+        LocalFundTransfer master = ctx.master();
+        if (master.getServiceCharges() == null) {
+            return null;
+        }
+        return TaskDetailFields.fee(ctx, master.getServiceCharges(), master.getDebitAccountCcy(), null);
+    }
+
+    protected TaskDetailFieldItem batchFeeField(TaskDetailContext ctx, List<D> rows) {
+        List<BigDecimal> fees = rows.stream().map(this::rowFee).filter(Objects::nonNull).toList();
+        if (fees.isEmpty()) {
+            return null;
+        }
+        BigDecimal sum = fees.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
+        String ccy = ctx.master().getDebitAccountCcy();
+        String desc = null;
+        BigDecimal firstFee = fees.get(0);
+        if (fees.stream().allMatch(fee -> fee.compareTo(firstFee) == 0)) {
+            desc = ctx.labels().get("common.fee.per-transaction", ctx.formatter().money(firstFee), ccy);
+        }
+        return TaskDetailFields.fee(ctx, sum, ccy, desc);
+    }
+
+    private TaskDetailAmountItem amountItem(TaskDetailContext ctx, String label, BigDecimal amount, String ccy) {
+        return TaskDetailAmountItem.builder()
+                .label(label)
+                .value(ctx.formatter().moneyWithCcy(amount, ccy))
+                .ccy(StringUtils.isBlank(ccy) ? null : ccy)
+                .build();
+    }
+
+    private List<TaskDetailSection> dropEmptySections(List<TaskDetailSection> sections) {
+        return sections.stream()
+                .filter(Objects::nonNull)
+                .filter(section -> !TaskDetailSections.isEmpty(section))
+                .toList();
+    }
+
+    protected abstract String payeeName(D row);
+
+    protected abstract String payeeBank(D row);
+
+    protected abstract String payeeAccount(D row);
+
+    protected abstract BigDecimal payeeAmount(D row);
+
+    protected abstract String payeeCcy(D row);
+
+    protected abstract String transactionTypeLabelKey();
+
+    protected TaskDetailFieldItem submittedBy(TaskDetailContext ctx) {
+        return TaskDetailFields.submittedBy(ctx);
+    }
+
+    protected boolean supportsBatch() {
+        return true;
+    }
+
+    protected BigDecimal rowFee(D row) {
+        return null;
+    }
+
+    protected List<String> payeeDescLines(TaskDetailContext ctx, D row) {
+        return List.of();
+    }
+
+    protected List<TaskDetailFieldItem> extraGeneralFields(TaskDetailContext ctx, D row) {
+        return List.of();
+    }
+
+    protected List<TaskDetailFieldItem> extraAdditionalFields(TaskDetailContext ctx, D row) {
+        return List.of();
+    }
+
+    protected List<TaskDetailFieldItem> extraBatchAdditionalFields(TaskDetailContext ctx, List<D> rows) {
+        return List.of();
+    }
+
+    protected List<TaskDetailSection> extraSingleSections(TaskDetailContext ctx, D row) {
+        return List.of();
+    }
+
+    protected List<TaskDetailSection> extraBatchSections(TaskDetailContext ctx, List<D> rows) {
+        return List.of();
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContentProvider.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContentProvider.java
index 967e577..dccbebc 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContentProvider.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/AbstractTaskDetailContentProvider.java
@@ -1,202 +1,5 @@
 package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi;
 
-import com.ocbc.ms.fundtransfer.lib.corporate.entity.LocalFundTransfer;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmount;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmountItem;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailHeader;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailMoney;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
-import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.TransactionType;
-import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailContext;
-import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailFields;
-import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailSections;
-import org.apache.commons.lang3.StringUtils;
-
-import java.math.BigDecimal;
-import java.util.ArrayList;
-import java.util.List;
-import java.util.Objects;
-
-public abstract class AbstractTaskDetailContentProvider<D> implements TaskDetailContentProvider<D> {
-
-    public static final int MAX_PAYEE_CARDS = 5;
-
-    private static final String PAYEE_SEPARATOR = " \u2022 ";
-
-    @Override
-    public TaskDetailBody buildBody(TaskDetailContext ctx, List<D> rows) {
-        if (rows.size() > 1 && supportsBatch()) {
-            return buildBatchBody(ctx, rows);
-        }
-        return buildSingleBody(ctx, rows.get(0));
-    }
-
-    protected TaskDetailBody buildSingleBody(TaskDetailContext ctx, D row) {
-        LocalFundTransfer master = ctx.master();
-        TaskDetailHeader header = TaskDetailHeader.builder()
-                .label(ctx.labels().get("common.transfer-to"))
-                .title(payeeName(row))
-                .subtitle(TaskDetailFields.joinNonBlank(PAYEE_SEPARATOR, payeeBank(row), payeeAccount(row)))
-                .build();
-        TaskDetailAmount amount = TaskDetailAmount.builder()
-                .items(List.of(amountItem(ctx, ctx.labels().get("common.amount.single"),
-                        master.getPaymentAmount(), master.getPaymentCurrency())))
-                .build();
-
-        List<TaskDetailSection> sections = new ArrayList<>();
-        sections.add(TaskDetailSections.general(ctx, transactionTypeLabelKey(),
-                singleFeeField(ctx, row), extraGeneralFields(ctx, row)));
-        List<TaskDetailFieldItem> additionalFields = new ArrayList<>(extraAdditionalFields(ctx, row));
-        additionalFields.add(TaskDetailFields.yourReference(ctx));
-        sections.add(TaskDetailSections.additionalDetails(ctx, additionalFields));
-        sections.addAll(extraSingleSections(ctx, row));
-        sections.add(TaskDetailSections.savePayee(ctx));
-        sections.add(TaskDetailSections.reference(ctx));
-
-        return TaskDetailBody.builder()
-                .transactionType(TransactionType.SINGLE.getCode())
-                .header(header)
-                .amount(amount)
-                .sections(dropEmptySections(sections))
-                .build();
-    }
-
-    protected TaskDetailBody buildBatchBody(TaskDetailContext ctx, List<D> rows) {
-        LocalFundTransfer master = ctx.master();
-        int total = master.getTotalItems() != null ? master.getTotalItems() : rows.size();
-        TaskDetailHeader header = TaskDetailHeader.builder()
-                .label(ctx.labels().get("common.transfer-to"))
-                .title(ctx.labels().get("common.payee-count", total))
-                .build();
-        TaskDetailAmount amount = TaskDetailAmount.builder()
-                .items(List.of(amountItem(ctx, ctx.labels().get("common.amount.total"),
-                        master.getPaymentAmount(), master.getDebitAccountCcy())))
-                .build();
-
-        List<TaskDetailSection> sections = new ArrayList<>();
-        List<TaskDetailFieldItem> generalExtra = new ArrayList<>();
-        generalExtra.add(TaskDetailFields.batchNo(ctx));
-        generalExtra.addAll(extraGeneralFields(ctx, rows.get(0)));
-        sections.add(TaskDetailSections.general(ctx, transactionTypeLabelKey(),
-                batchFeeField(ctx, rows), generalExtra));
-        List<TaskDetailFieldItem> additionalFields = new ArrayList<>(extraBatchAdditionalFields(ctx, rows));
-        additionalFields.add(TaskDetailFields.yourReference(ctx));
-        additionalFields.add(TaskDetailFields.ocbcReference(ctx));
-        additionalFields.add(TaskDetailFields.submittedBy(ctx));
-        sections.add(TaskDetailSections.additionalDetails(ctx, additionalFields));
-        sections.add(TaskDetailSections.payeeList(ctx,
-                rows.stream().map(row -> toPayeeItem(ctx, row)).toList(), total));
-        sections.add(TaskDetailSections.savePayee(ctx));
-        sections.addAll(extraBatchSections(ctx, rows));
-
-        return TaskDetailBody.builder()
-                .transactionType(TransactionType.BATCH.getCode())
-                .header(header)
-                .amount(amount)
-                .sections(dropEmptySections(sections))
-                .build();
-    }
-
-    @Override
-    public TaskDetailListItem toPayeeItem(TaskDetailContext ctx, D row) {
-        String moneyValue = ctx.formatter().moneyWithCcy(payeeAmount(row), payeeCcy(row));
-        TaskDetailMoney amount = moneyValue == null ? null
-                : TaskDetailMoney.builder()
-                        .value(moneyValue)
-                        .ccy(StringUtils.isBlank(payeeCcy(row)) ? null : payeeCcy(row))
-                        .build();
-        List<String> desc = payeeDescLines(ctx, row).stream()
-                .filter(StringUtils::isNotBlank)
-                .toList();
-        return TaskDetailListItem.builder()
-                .title(payeeName(row))
-                .subtitle(TaskDetailFields.joinNonBlank(PAYEE_SEPARATOR, payeeBank(row), payeeAccount(row)))
-                .desc(desc.isEmpty() ? null : desc)
-                .amount(amount)
-                .build();
-    }
-
-    protected TaskDetailFieldItem singleFeeField(TaskDetailContext ctx, D row) {
-        LocalFundTransfer master = ctx.master();
-        if (master.getServiceCharges() == null) {
-            return null;
-        }
-        return TaskDetailFields.fee(ctx, master.getServiceCharges(), master.getDebitAccountCcy(), null);
-    }
-
-    protected TaskDetailFieldItem batchFeeField(TaskDetailContext ctx, List<D> rows) {
-        List<BigDecimal> fees = rows.stream().map(this::rowFee).filter(Objects::nonNull).toList();
-        if (fees.isEmpty()) {
-            return null;
-        }
-        BigDecimal sum = fees.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
-        String ccy = ctx.master().getDebitAccountCcy();
-        String desc = null;
-        BigDecimal firstFee = fees.get(0);
-        if (fees.stream().allMatch(fee -> fee.compareTo(firstFee) == 0)) {
-            desc = ctx.labels().get("common.fee.per-transaction", ctx.formatter().money(firstFee), ccy);
-        }
-        return TaskDetailFields.fee(ctx, sum, ccy, desc);
-    }
-
-    private TaskDetailAmountItem amountItem(TaskDetailContext ctx, String label, BigDecimal amount, String ccy) {
-        return TaskDetailAmountItem.builder()
-                .label(label)
-                .value(ctx.formatter().moneyWithCcy(amount, ccy))
-                .ccy(StringUtils.isBlank(ccy) ? null : ccy)
-                .build();
-    }
-
-    private List<TaskDetailSection> dropEmptySections(List<TaskDetailSection> sections) {
-        return sections.stream()
-                .filter(Objects::nonNull)
-                .filter(section -> !TaskDetailSections.isEmpty(section))
-                .toList();
-    }
-
-    protected abstract String payeeName(D row);
-
-    protected abstract String payeeBank(D row);
-
-    protected abstract String payeeAccount(D row);
-
-    protected abstract BigDecimal payeeAmount(D row);
-
-    protected abstract String payeeCcy(D row);
-
-    protected abstract String transactionTypeLabelKey();
-
-    protected boolean supportsBatch() {
-        return true;
-    }
-
-    protected BigDecimal rowFee(D row) {
-        return null;
-    }
-
-    protected List<String> payeeDescLines(TaskDetailContext ctx, D row) {
-        return List.of();
-    }
-
-    protected List<TaskDetailFieldItem> extraGeneralFields(TaskDetailContext ctx, D row) {
-        return List.of();
-    }
-
-    protected List<TaskDetailFieldItem> extraAdditionalFields(TaskDetailContext ctx, D row) {
-        return List.of();
-    }
-
-    protected List<TaskDetailFieldItem> extraBatchAdditionalFields(TaskDetailContext ctx, List<D> rows) {
-        return List.of();
-    }
-
-    protected List<TaskDetailSection> extraSingleSections(TaskDetailContext ctx, D row) {
-        return List.of();
-    }
-
-    protected List<TaskDetailSection> extraBatchSections(TaskDetailContext ctx, List<D> rows) {
-        return List.of();
-    }
+public abstract class AbstractTaskDetailContentProvider<D> extends AbstractTaskDetailContent<D>
+        implements TaskDetailContentProvider<D> {
 }
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/TaskDetailSections.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/TaskDetailSections.java
index 6c05ce7..adefdaf 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/TaskDetailSections.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/TaskDetailSections.java
@@ -5,7 +5,7 @@ import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobi
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSectionType;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailContext;
-import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.AbstractTaskDetailContentProvider;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.spi.AbstractTaskDetailContent;
 
 import java.util.ArrayList;
 import java.util.Arrays;
@@ -48,13 +48,17 @@ public final class TaskDetailSections {
     }
 
     public static TaskDetailSection reference(TaskDetailContext ctx) {
+        return reference(ctx, TaskDetailFields.submittedBy(ctx));
+    }
+
+    public static TaskDetailSection reference(TaskDetailContext ctx, TaskDetailFieldItem submittedBy) {
         return fieldGroup(ctx, ID_REFERENCE, null,
-                Arrays.asList(TaskDetailFields.ocbcReference(ctx), TaskDetailFields.submittedBy(ctx)));
+                Arrays.asList(TaskDetailFields.ocbcReference(ctx), submittedBy));
     }
 
     public static TaskDetailSection payeeList(TaskDetailContext ctx, List<TaskDetailListItem> items, int total) {
         List<TaskDetailListItem> capped = items == null ? List.of()
-                : items.stream().limit(AbstractTaskDetailContentProvider.MAX_PAYEE_CARDS).toList();
+                : items.stream().limit(AbstractTaskDetailContent.MAX_PAYEE_CARDS).toList();
         return TaskDetailSection.builder()
                 .id(ID_PAYEE_DETAILS)
                 .type(TaskDetailSectionType.LIST)
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status.properties
index 9ad15ea..38ed1ff 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status.properties
@@ -36,3 +36,8 @@ lft.mobile.task-detail.status.SAVED.label=Saved
 lft.mobile.task-detail.status.SAVED.desc=This transaction has been saved but not yet submitted for verification or authorisation.
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.label=Waiting for Account Release
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.desc=This transaction is on hold because the debit account is being used for another transaction through a different channel.
+
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.label=Partially Successful
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.desc=Some payments in this batch were processed successfully.
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.label=Partially Rejected
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.desc=Some payments in this batch were rejected.
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_id.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_id.properties
index 556dce8..caf6958 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_id.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_id.properties
@@ -36,3 +36,8 @@ lft.mobile.task-detail.status.SAVED.label=Tersimpan
 lft.mobile.task-detail.status.SAVED.desc=Transaksi ini telah disimpan, tetapi belum diajukan untuk verifikasi atau otorisasi.
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.label=Menunggu Rekening Tersedia
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.desc=Transaksi ini tertunda karena rekening sumber dana sedang digunakan untuk transaksi lain melalui channel berbeda.
+
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.label=Berhasil Sebagian
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.desc=Sebagian pembayaran dalam batch ini berhasil diproses.
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.label=Ditolak Sebagian
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.desc=Sebagian pembayaran dalam batch ini ditolak.
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_zh_CN.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_zh_CN.properties
index 52bd1a1..df8f915 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_zh_CN.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail-status_zh_CN.properties
@@ -36,3 +36,8 @@ lft.mobile.task-detail.status.SAVED.label=已保存
 lft.mobile.task-detail.status.SAVED.desc=此交易已保存，但尚未提交核实或授权。
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.label=等待账户释放
 lft.mobile.task-detail.status.WAITING_FOR_ACCOUNT_RELEASE.desc=此交易已暂停，因为扣款账户正通过其他渠道用于另一笔交易。
+
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.label=部分成功
+lft.mobile.task-detail.status.PARTIALLY_SUCCESSFUL.desc=此批次中的部分付款已成功处理。
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.label=部分被拒绝
+lft.mobile.task-detail.status.PARTIALLY_REJECTED.desc=此批次中的部分付款被拒绝。
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
index e02ca0e..ea722c2 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
@@ -53,3 +53,7 @@ lft.mobile.task-detail.dtto.label.payee-category=Payee category
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Remitter country of residence
 lft.mobile.task-detail.dtto.label.remitter-category=Remitter category
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=The issuance date of Invoice/Commercial Invoice (either issued by foreign party or domestic party) as underlying\nTransaction shall be the due date; and
+
+lft.mobile.task-detail.payroll.transaction-type=Payroll
+lft.mobile.task-detail.payroll.management-transaction-type=Management Payroll
+lft.mobile.task-detail.payroll.label.rejection-reason=Rejection reason
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
index 486f15d..22d0380 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
@@ -53,3 +53,7 @@ lft.mobile.task-detail.dtto.label.payee-category=Kategori penerima
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Negara domisili pengirim
 lft.mobile.task-detail.dtto.label.remitter-category=Kategori pengirim
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=Tanggal penerbitan Invoice/Invoice Komersial (baik diterbitkan oleh pihak asing maupun domestik) sebagai transaksi yang mendasari\nTransaksi tersebut menjadi tanggal jatuh tempo; dan
+
+lft.mobile.task-detail.payroll.transaction-type=Payroll
+lft.mobile.task-detail.payroll.management-transaction-type=Management Payroll
+lft.mobile.task-detail.payroll.label.rejection-reason=Alasan penolakan
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
index 2cd5ced..71573f8 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
@@ -53,3 +53,7 @@ lft.mobile.task-detail.dtto.label.payee-category=收款人类别
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=汇款人居住国家/地区
 lft.mobile.task-detail.dtto.label.remitter-category=汇款人类别
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=发票/商业发票（由境外或境内一方开具）的签发日期作为基础交易的日期\n应为交易到期日；并且
+
+lft.mobile.task-detail.payroll.transaction-type=Payroll
+lft.mobile.task-detail.payroll.management-transaction-type=Management Payroll
+lft.mobile.task-detail.payroll.label.rejection-reason=拒绝原因
diff --git a/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentServiceTest.java b/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentServiceTest.java
index 85728cf..75a8f9a 100644
--- a/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentServiceTest.java
+++ b/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/GIROPaymentServiceTest.java
@@ -285,6 +285,29 @@ class GIROPaymentServiceTest {
         verify(transactionRecordGroupQueryService, times(1)).findById(groupId, false, false, false);
     }
 
+    @Test
+    void mobilePayrollRejectsAWorkflowForAnotherPayrollProduct() {
+        UUID workflowId = UUID.randomUUID();
+        UUID groupId = UUID.randomUUID();
+        TransactionRecordGroupDTO workflowGroup = new TransactionRecordGroupDTO();
+        workflowGroup.setTransactionRecordGroupId(groupId);
+        workflowGroup.setGroupType(GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE);
+        WorkflowTaskWithHistoryDTO task = new WorkflowTaskWithHistoryDTO();
+        task.setTransactionId(groupId.toString());
+        task.setDetail(workflowGroup);
+        WorkflowState state = new WorkflowState();
+        state.setStateName(WorkflowStateName.PENDING_APPROVAL.name());
+        state.setContext(new HashMap<>());
+        task.setState(state);
+        when(workflowClient.getTaskListDetail(workflowId)).thenReturn(task);
+        when(objectMapper.convertValue(workflowGroup, TransactionRecordGroupDTO.class)).thenReturn(workflowGroup);
+
+        assertThrows(GenericBadException.class, () -> giroPaymentService.getPayrollMobileTaskDetails(
+                workflowId, GIROConstants.PAYROLL_PRODUCT_CODE, PageRequest.of(0, 5)));
+
+        verifyNoInteractions(transactionRecordGroupQueryService, fundTransferRecordQueryService);
+    }
+
     @ParameterizedTest
     @ValueSource( strings = {GIROConstants.GIRO_PRODUCT_CODE,GIROConstants.IGIRO_PRODUCT_CODE,GIROConstants.FUNDS_COLLECTION_PRODUCT_CODE,GIROConstants.IGIRO_COLLECTION_PRODUCT_CODE,
             GIROConstants.PAYROLL_PRODUCT_CODE, GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE, GIROConstants.IGIRO_PAYROLL_PRODUCT_CODE, GIROConstants.IGIRO_MANAGEMENT_PAYROLL_PRODUCT_CODE})
diff --git a/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailServiceTest.java b/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailServiceTest.java
new file mode 100644
index 0000000..d492690
--- /dev/null
+++ b/ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/payroll/PayrollMobileTaskDetailServiceTest.java
@@ -0,0 +1,135 @@
+package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.payroll;
+
+import com.ocbc.ms.core.exception.GenericBadException;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRODetailDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRORequestDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.GIROPaymentService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.TaskDetailTestFixtures;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailActionResolver;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailStatusDictionaryService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLabels;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailMessageConfig;
+import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
+import com.ocbc.ms.lib.workflow.model.dto.WorkflowTaskWithHistoryDTO;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.params.ParameterizedTest;
+import org.junit.jupiter.params.provider.CsvSource;
+import org.springframework.data.domain.Page;
+import org.springframework.data.domain.PageImpl;
+import org.springframework.data.domain.PageRequest;
+import org.springframework.data.domain.Pageable;
+
+import java.math.BigDecimal;
+import java.time.LocalDate;
+import java.util.List;
+import java.util.UUID;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.junit.jupiter.api.Assertions.assertThrows;
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.ArgumentMatchers.eq;
+import static org.mockito.Mockito.mock;
+import static org.mockito.Mockito.verifyNoInteractions;
+import static org.mockito.Mockito.when;
+
+class PayrollMobileTaskDetailServiceTest {
+
+    private final UUID workflowId = UUID.randomUUID();
+    private final GIROPaymentService giro = mock(GIROPaymentService.class);
+    private final TaskDetailLabels labels = mock(TaskDetailLabels.class);
+    private final TaskDetailActionResolver actions = mock(TaskDetailActionResolver.class);
+    private final TaskDetailLocaleResolver localeResolver = new TaskDetailLocaleResolver();
+    private final PayrollMobileTaskDetailService service = new PayrollMobileTaskDetailService(
+            giro, labels, TaskDetailTestFixtures.formatter(), actions, new TaskDetailStatusDictionaryService(
+                    new TaskDetailMessageConfig().lftMobileTaskDetailStatusMessageSource(), localeResolver));
+
+    @ParameterizedTest
+    @CsvSource({"GS,en,Payroll,Rejected by Authoriser", "GM,id,Management Payroll,Ditolak oleh Pemberi Otorisasi",
+            "GM,zh-CN,Management Payroll,被授权人拒绝"})
+    void localizesStatusAndReusesSingleDetailLayout(String product, String language, String productName, String statusLabel) {
+        when(labels.bind()).thenReturn(TaskDetailTestFixtures.labels(localeResolver.resolve(language)));
+        when(giro.getPayrollMobileTaskDetails(eq(workflowId), eq(product), any(Pageable.class)))
+                .thenReturn(task(product, new PageImpl<>(List.of(payee("Payee 1"))), "RETURNED BY AUTHORISER"));
+
+        MobileTaskDetailResponseDTO result = service.getTaskDetail(workflowId, product);
+
+        assertEquals(product, result.getTransferType());
+        assertEquals("SINGLE", result.getTransactionType());
+        assertEquals("REJECTED_BY_AUTHORISER", result.getStatus().getCode());
+        assertEquals(statusLabel, result.getStatus().getLabel());
+        assertEquals(productName, field(result, "transaction-type"));
+        assertEquals("Maker 1", field(result, "submitted-by"));
+        assertEquals("Demo reason", field(result, "rejection-reason"));
+    }
+
+    @Test
+    void batchPreviewUsesVisibleCountAndPayeeInquiryPreservesBackendPage() {
+        String product = "GM";
+        when(labels.bind()).thenReturn(TaskDetailTestFixtures.labels());
+        Pageable preview = PageRequest.of(0, 5);
+        Page<GIRODetailDTO> previewPage = new PageImpl<>(List.of(payee("1"), payee("2"), payee("3"), payee("4"), payee("5")), preview, 7);
+        Pageable next = PageRequest.of(1, 5);
+        Page<GIRODetailDTO> nextPage = new PageImpl<>(List.of(payee("6"), payee("7")), next, 7);
+        when(giro.getPayrollMobileTaskDetails(eq(workflowId), eq(product), any(Pageable.class)))
+                .thenReturn(task(product, previewPage, "PARTIALLY SUCCESSFUL"), task(product, nextPage, "PARTIALLY SUCCESSFUL"));
+
+        MobileTaskDetailResponseDTO result = service.getTaskDetail(workflowId, product);
+        Page<TaskDetailListItem> payees = service.getPayees(workflowId, product, next);
+
+        assertEquals("BATCH", result.getTransactionType());
+        assertEquals("PARTIALLY_SUCCESSFUL", result.getStatus().getCode());
+        TaskDetailSection previewSection = result.getSections().stream().filter(s -> "payee-details".equals(s.getId())).findFirst().orElseThrow();
+        assertEquals("7", previewSection.getBadge());
+        assertEquals(5, previewSection.getItems().size());
+        assertEquals(7, payees.getTotalElements());
+        assertEquals(List.of("6", "7"), payees.getContent().stream().map(TaskDetailListItem::getTitle).toList());
+        verifyNoInteractions(actions);
+    }
+
+    @Test
+    void noVisibleRowsReturnsNoPayeesAndFailsTheDetailView() {
+        when(labels.bind()).thenReturn(TaskDetailTestFixtures.labels());
+        Pageable pageable = PageRequest.of(0, 20);
+        when(giro.getPayrollMobileTaskDetails(eq(workflowId), eq("GS"), any(Pageable.class)))
+                .thenReturn(task("GS", Page.empty(pageable), "PENDING AUTHORISATION"));
+
+        assertThrows(GenericBadException.class, () -> service.getTaskDetail(workflowId, "GS"));
+        assertEquals(0, service.getPayees(workflowId, "GS", pageable).getTotalElements());
+    }
+
+    private WorkflowTaskWithHistoryDTO task(String product, Page<GIRODetailDTO> page, String status) {
+        GIRORequestDTO detail = new GIRORequestDTO();
+        detail.setDetailsPage(page);
+        detail.setCreateBy("Maker 1");
+        detail.setReasonForRejection("Demo reason");
+        detail.setFromAccountCurrencyCode("IDR");
+        detail.setTotalAmount(new BigDecimal("2000"));
+        detail.setValueDate(LocalDate.of(2026, 11, 23));
+        TransactionRecordGroupDTO group = new TransactionRecordGroupDTO();
+        group.setGroupType(product);
+        group.setCustomizedStatus(status);
+        group.setGroupDetail(detail);
+        WorkflowTaskWithHistoryDTO task = new WorkflowTaskWithHistoryDTO();
+        task.setDetail(group);
+        return task;
+    }
+
+    private GIRODetailDTO payee(String name) {
+        GIRODetailDTO payee = new GIRODetailDTO();
+        payee.setBeneficiaryName(name);
+        payee.setTransactionAmount(new BigDecimal("1000"));
+        payee.setBeneficiaryAccountCurrencyCode("IDR");
+        return payee;
+    }
+
+    private String field(MobileTaskDetailResponseDTO result, String key) {
+        return result.getSections().stream().filter(section -> section.getFields() != null)
+                .flatMap(section -> section.getFields().stream()).filter(field -> key.equals(field.getKey()))
+                .map(TaskDetailFieldItem::getValue).findFirst().orElseThrow();
+    }
+}
````
