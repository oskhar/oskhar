# Task detail mobile GIRO Payroll

`GET /v1/mobile/task-detail/{workflow-id}` menerima header `x-lang-id` dan parameter `page` (mulai 0) serta `size` (default 5). Halaman berikutnya menggunakan endpoint yang sama.

## Diff lengkap

````diff
diff --git a/docs/mobile-task-detail-translations.md b/docs/mobile-task-detail-translations.md
index 0875987..e7c8539 100644
--- a/docs/mobile-task-detail-translations.md
+++ b/docs/mobile-task-detail-translations.md
@@ -63,6 +63,8 @@ Rules:
 | common.label.payee-address | Address | Alamat | 地址 | approved |
 | common.label.remitter-category | Remitter category | Kategori pengirim | 汇款人类别 | draft |
 | common.label.payee-category | Payee category | Kategori penerima | 收款人类别 | draft |
+| payroll.transaction-type | Payroll | Penggajian | 工资发放 | draft |
+| payroll.management.transaction-type | Manage Payroll | Kelola Penggajian | 工资管理 | draft |
 | qp.transaction-type | Online Transfer | Transfer Online | 网上转账 | approved |
 | rtgs.transaction-type | RTGS | RTGS | RTGS | draft |
 | llg.transaction-type | LLG/SKN | LLG/SKN | LLG/SKN | draft |
diff --git a/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollMobileTaskDetailController.java b/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollMobileTaskDetailController.java
index 8688d30..791a3c6 100644
--- a/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollMobileTaskDetailController.java
+++ b/ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollMobileTaskDetailController.java
@@ -1,15 +1,52 @@
-package com.ocbc.ms.fundtransfer.svc.bv.corporate.controller;
-
-import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
-import lombok.RequiredArgsConstructor;
-import lombok.extern.slf4j.Slf4j;
-import org.springframework.stereotype.Controller;
-import org.springframework.web.bind.annotation.RequestMapping;
-
-@Controller
-@Slf4j
-@RequiredArgsConstructor
-@RequestMapping(value = GIROConstants.REQUEST_MAPPING_RESOURCE_VERSION + "/mobile/task-detail/")
-public class PayrollMobileTaskDetailController {
-    provate
-}
+package com.ocbc.ms.fundtransfer.svc.bv.corporate.controller;
+
+import com.ocbc.ms.core.exception.GenericBadException;
+import com.ocbc.ms.cust.entitlement.sdk.annotation.ValidatedCustEntitlementAction;
+import com.ocbc.ms.cust.entitlement.sdk.model.enums.ConditionEnum;
+import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.giro.mobile.PayrollMobileTaskDetailService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
+import com.ocbc.ms.fundtransfer.lib.model.enums.ResponseStatusEnum;
+import com.ocbc.ms.fundtransfer.svc.bv.corporate.model.BaseMobileResponse;
+import lombok.RequiredArgsConstructor;
+import org.springframework.data.domain.Pageable;
+import org.springframework.data.domain.Sort;
+import org.springframework.data.web.PageableDefault;
+import org.springframework.http.MediaType;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.PathVariable;
+import org.springframework.web.bind.annotation.RequestMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.UUID;
+
+@RestController
+@RequiredArgsConstructor
+@RequestMapping(GIROConstants.REQUEST_MAPPING_RESOURCE_VERSION + "/mobile/task-detail")
+public class PayrollMobileTaskDetailController {
+    private final PayrollMobileTaskDetailService payrollMobileTaskDetailService;
+    private final TaskDetailLocaleResolver localeResolver;
+
+    @GetMapping(value = "/{workflow-id}", produces = MediaType.APPLICATION_JSON_VALUE)
+    @ValidatedCustEntitlementAction(productCode = {GIROConstants.PAYROLL_PRODUCT_CODE,
+            GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE}, actionCode = GIROConstants.VIEW_ACTION,
+            productsCondition = ConditionEnum.OR)
+    public BaseMobileResponse<MobileTaskDetailResponseDTO> getTaskDetail(
+            @PathVariable("workflow-id") UUID workflowId,
+            @PageableDefault(size = 5, sort = "createdTime", direction = Sort.Direction.DESC) Pageable pageable) {
+        try {
+            return BaseMobileResponse.<MobileTaskDetailResponseDTO>builder()
+                    .status(ResponseStatusEnum.SUCCESS)
+                    .data(payrollMobileTaskDetailService.getTaskDetail(workflowId, pageable))
+                    .build();
+        } catch (GenericBadException ex) {
+            return BaseMobileResponse.<MobileTaskDetailResponseDTO>builder()
+                    .status(ResponseStatusEnum.FAILED)
+                    .errorCode(ex.getErrorCode().getLocalCode())
+                    .description(ex.getErrorCode().getDescription(localeResolver.resolve()))
+                    .errorInfo(ex.getErrorInfo())
+                    .build();
+        }
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/giro/mobile/PayrollMobileTaskDetailService.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/giro/mobile/PayrollMobileTaskDetailService.java
new file mode 100644
index 0000000..07b0663
--- /dev/null
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/giro/mobile/PayrollMobileTaskDetailService.java
@@ -0,0 +1,150 @@
+package com.ocbc.ms.fundtransfer.lib.corporate.service.giro.mobile;
+
+import com.ocbc.ms.core.exception.GenericBadException;
+import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRODetailDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRORequestDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmount;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmountItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFooter;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailHeader;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailMoney;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSectionType;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.FundTransferErrorCode;
+import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.TransactionType;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.EntitlementService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.GIROPaymentService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailStatusDictionaryService;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.format.TaskDetailFormatter;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLabels;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailFields;
+import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailSections;
+import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
+import lombok.RequiredArgsConstructor;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.data.domain.Page;
+import org.springframework.data.domain.Pageable;
+import org.springframework.stereotype.Service;
+
+import java.math.BigDecimal;
+import java.time.format.DateTimeFormatter;
+import java.util.ArrayList;
+import java.util.List;
+import java.util.UUID;
+
+@Service
+@RequiredArgsConstructor
+public class PayrollMobileTaskDetailService {
+    private final GIROPaymentService giroPaymentService;
+    private final EntitlementService entitlementService;
+    private final TaskDetailLabels taskDetailLabels;
+    private final TaskDetailFormatter formatter;
+    private final TaskDetailStatusDictionaryService statusDictionary;
+
+    public MobileTaskDetailResponseDTO getTaskDetail(UUID workflowId, Pageable pageable) {
+        var task = giroPaymentService.getBatchTaskDetailsByWorkFlowId(workflowId, pageable, true);
+        var group = (TransactionRecordGroupDTO) task.getDetail();
+        String product = group.getGroupType();
+        if (!GIROConstants.PAYROLL_PRODUCT_CODE.equals(product)
+                && !GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE.equals(product)) {
+            throw new GenericBadException(FundTransferErrorCode.TRANSACTION_RECORD_GROUP_NOT_FOUND,
+                    new Object[]{workflowId});
+        }
+        entitlementService.validateCustomerActionFunction(product, List.of(GIROConstants.VIEW_ACTION));
+
+        var payroll = (GIRORequestDTO) group.getGroupDetail();
+        var labels = taskDetailLabels.bind();
+        Page<GIRODetailDTO> payees = payroll.getDetailsPage();
+        boolean single = TransactionType.SINGLE.name().equals(group.getTransactionType());
+        String productName = labels.get(GIROConstants.PAYROLL_PRODUCT_CODE.equals(product)
+                ? "payroll.transaction-type" : "payroll.management.transaction-type");
+        boolean showPayees = payroll.isViewSensitive() || single || TransactionType.BATCH.name().equals(group.getTransactionType());
+        List<TaskDetailListItem> items = showPayees
+                ? payees.stream().map(row -> payee(row, payroll)).toList() : List.of();
+        String title = single && !items.isEmpty() ? items.get(0).getTitle()
+                : labels.get("common.payee-count", payees.getTotalElements());
+        List<TaskDetailSection> sections = new ArrayList<>();
+        sections.add(general(payroll, productName, labels));
+        if (!items.isEmpty()) {
+            sections.add(TaskDetailSection.builder().id(TaskDetailSections.ID_PAYEE_DETAILS)
+                    .type(TaskDetailSectionType.LIST).title(labels.get("common.section.payee-details"))
+                    .badge(String.valueOf(payees.getTotalElements())).items(items).build());
+        }
+        var status = status(task.getState().getStateName());
+        return MobileTaskDetailResponseDTO.builder().transferType(product)
+                .transactionType(single ? TransactionType.SINGLE.name() : TransactionType.BATCH.name())
+                .header(TaskDetailHeader.builder().label(labels.get("common.transfer-to")).title(title).build())
+                .amount(amount(payroll, single, labels)).sections(sections)
+                .status(status == null ? null : statusDictionary.localize(status, labels.locale()))
+                .footer(TaskDetailFooter.builder().caption(labels.get("common.footer.caption"))
+                        .actions(List.of()).build())
+                .build();
+    }
+
+    private TaskDetailSection general(GIRORequestDTO payroll, String productName, TaskDetailLabels.Bound labels) {
+        List<TaskDetailFieldItem> fields = new ArrayList<>();
+        addField(fields, labels, TaskDetailFields.KEY_FROM, payroll.getFromAccountNo());
+        if (payroll.getValueDate() != null) {
+            addField(fields, labels, TaskDetailFields.KEY_VALUE_DATE,
+                    payroll.getValueDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", labels.locale())));
+        }
+        addField(fields, labels, TaskDetailFields.KEY_TRANSACTION_TYPE, productName);
+        addField(fields, labels, TaskDetailFields.KEY_BATCH_NO, payroll.getBatchNo());
+        addField(fields, labels, TaskDetailFields.KEY_YOUR_REFERENCE, payroll.getCustomerReferenceNo());
+        addField(fields, labels, TaskDetailFields.KEY_OCBC_REFERENCE_NO, payroll.getTrxnReferenceNo());
+        addField(fields, labels, TaskDetailFields.KEY_SUBMITTED_BY, payroll.getCreateBy());
+        return TaskDetailSection.builder().id(TaskDetailSections.ID_GENERAL)
+                .type(TaskDetailSectionType.FIELD_GROUP).fields(fields).build();
+    }
+
+    private void addField(List<TaskDetailFieldItem> fields, TaskDetailLabels.Bound labels, String key, String value) {
+        if (StringUtils.isNotBlank(value)) {
+            fields.add(TaskDetailFields.text(key, labels.get("common.label." + key), value));
+        }
+    }
+
+    private TaskDetailListItem payee(GIRODetailDTO row, GIRORequestDTO payroll) {
+        String currency = StringUtils.defaultIfBlank(payroll.getFromAccountCurrencyCode(), payroll.getAccountCurrencyCode());
+        return TaskDetailListItem.builder()
+                .title(row.getBeneficiaryName())
+                .subtitle(TaskDetailFields.joinNonBlank(" – ", row.getBeneficiaryBankName(), row.getBeneficiaryAccountNo()))
+                .amount(!payroll.isViewSensitive() || row.getTransactionAmount() == null ? null
+                        : TaskDetailMoney.builder().value(formatter.moneyWithCcy(row.getTransactionAmount(), currency)).ccy(currency).build())
+                .build();
+    }
+
+    private TaskDetailAmount amount(GIRORequestDTO payroll, boolean single, TaskDetailLabels.Bound labels) {
+        if (!payroll.isViewSensitive()) {
+            return null;
+        }
+        BigDecimal value = payroll.isViewAuthorizationAmount() ? payroll.getTotalAuthorizationAmount() : payroll.getTotalAmount();
+        if (value == null) {
+            return null;
+        }
+        String currency = StringUtils.defaultIfBlank(payroll.getFromAccountCurrencyCode(), payroll.getAccountCurrencyCode());
+        var item = TaskDetailAmountItem.builder().label(labels.get(single ? "common.amount.single" : "common.amount.total"))
+                .value(formatter.moneyWithCcy(value, currency)).ccy(currency).build();
+        return TaskDetailAmount.builder().items(List.of(item)).build();
+    }
+
+    private TaskDetailStatusEnum status(String state) {
+        if (state == null) {
+            return null;
+        }
+        return switch (state) {
+            case "DRAFT" -> TaskDetailStatusEnum.SAVED;
+            case "PENDING_APPROVAL", "APPROVAL_IN_PROGRESS" -> TaskDetailStatusEnum.PENDING_AUTH;
+            case "PENDING_VERIFICATION" -> TaskDetailStatusEnum.PENDING_VERIFICATION;
+            case "APPROVED", "SUBMITTED_TO_BANK" -> TaskDetailStatusEnum.AUTHORISED;
+            case "RECALLED" -> TaskDetailStatusEnum.RECALLED;
+            case "REJECTED" -> TaskDetailStatusEnum.REJECTED;
+            case "CANCELLED", "STOPPED" -> TaskDetailStatusEnum.CANCELLED;
+            default -> null;
+        };
+    }
+}
diff --git a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
index 6b0baca..6dcd2db 100644
--- a/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
+++ b/ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java
@@ -1,5 +1,6 @@
 package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core;
 
+import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusDTO;
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
 import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusInfoDTO;
 import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
@@ -35,6 +36,15 @@ public class TaskDetailStatusDictionaryService {
         this.localeResolver = localeResolver;
     }
 
+    public TaskDetailStatusDTO localize(TaskDetailStatusEnum status, Locale locale) {
+        String base = KEY_PREFIX + status.name();
+        return TaskDetailStatusDTO.builder()
+                .code(status.name())
+                .label(statusMessageSource.getMessage(base + ".label", null, locale))
+                .description(statusMessageSource.getMessage(base + ".desc", null, locale))
+                .build();
+    }
+
     public List<TaskDetailStatusInfoDTO> statusInfo() {
         Locale locale = localeResolver.resolve();
         List<TaskDetailStatusInfoDTO> result = new ArrayList<>(TaskDetailStatusEnum.values().length);
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
index be2e5aa..68ed131 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties
@@ -65,3 +65,5 @@ lft.mobile.task-detail.dtto.label.payee-category=Payee category
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Remitter country of residence
 lft.mobile.task-detail.dtto.label.remitter-category=Remitter category
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=The issuance date of Invoice/Commercial Invoice (either issued by foreign party or domestic party) as underlying\nTransaction shall be the due date; and
+lft.mobile.task-detail.payroll.transaction-type=Payroll
+lft.mobile.task-detail.payroll.management.transaction-type=Manage Payroll
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
index a0f6ea3..2e36c3a 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties
@@ -65,3 +65,5 @@ lft.mobile.task-detail.dtto.label.payee-category=Kategori penerima
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Negara domisili pengirim
 lft.mobile.task-detail.dtto.label.remitter-category=Kategori pengirim
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=Tanggal penerbitan Invoice/Invoice Komersial (baik diterbitkan oleh pihak asing maupun domestik) sebagai transaksi yang mendasari\nTransaksi tersebut menjadi tanggal jatuh tempo; dan
+lft.mobile.task-detail.payroll.transaction-type=Penggajian
+lft.mobile.task-detail.payroll.management.transaction-type=Kelola Penggajian
diff --git a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
index 44b0de5..b2c22d3 100644
--- a/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
+++ b/ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties
@@ -65,3 +65,5 @@ lft.mobile.task-detail.dtto.label.payee-category=收款人类别
 lft.mobile.task-detail.dtto.label.remitter-country-of-residence=汇款人居住国家/地区
 lft.mobile.task-detail.dtto.label.remitter-category=汇款人类别
 lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=发票/商业发票（由境外或境内一方开具）的签发日期作为基础交易的日期\n应为交易到期日；并且
+lft.mobile.task-detail.payroll.transaction-type=工资发放
+lft.mobile.task-detail.payroll.management.transaction-type=工资管理
````

## Salin kode

Setiap blok berisi isi akhir file.

### `ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollMobileTaskDetailController.java`

```java
package com.ocbc.ms.fundtransfer.svc.bv.corporate.controller;

import com.ocbc.ms.core.exception.GenericBadException;
import com.ocbc.ms.cust.entitlement.sdk.annotation.ValidatedCustEntitlementAction;
import com.ocbc.ms.cust.entitlement.sdk.model.enums.ConditionEnum;
import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.service.giro.mobile.PayrollMobileTaskDetailService;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
import com.ocbc.ms.fundtransfer.lib.model.enums.ResponseStatusEnum;
import com.ocbc.ms.fundtransfer.svc.bv.corporate.model.BaseMobileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(GIROConstants.REQUEST_MAPPING_RESOURCE_VERSION + "/mobile/task-detail")
public class PayrollMobileTaskDetailController {
    private final PayrollMobileTaskDetailService payrollMobileTaskDetailService;
    private final TaskDetailLocaleResolver localeResolver;

    @GetMapping(value = "/{workflow-id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ValidatedCustEntitlementAction(productCode = {GIROConstants.PAYROLL_PRODUCT_CODE,
            GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE}, actionCode = GIROConstants.VIEW_ACTION,
            productsCondition = ConditionEnum.OR)
    public BaseMobileResponse<MobileTaskDetailResponseDTO> getTaskDetail(
            @PathVariable("workflow-id") UUID workflowId,
            @PageableDefault(size = 5, sort = "createdTime", direction = Sort.Direction.DESC) Pageable pageable) {
        try {
            return BaseMobileResponse.<MobileTaskDetailResponseDTO>builder()
                    .status(ResponseStatusEnum.SUCCESS)
                    .data(payrollMobileTaskDetailService.getTaskDetail(workflowId, pageable))
                    .build();
        } catch (GenericBadException ex) {
            return BaseMobileResponse.<MobileTaskDetailResponseDTO>builder()
                    .status(ResponseStatusEnum.FAILED)
                    .errorCode(ex.getErrorCode().getLocalCode())
                    .description(ex.getErrorCode().getDescription(localeResolver.resolve()))
                    .errorInfo(ex.getErrorInfo())
                    .build();
        }
    }
}
```

### `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties`

```properties
lft.mobile.task-detail.common.transfer-to=Transfer to
lft.mobile.task-detail.common.amount.single=Amount to be transferred
lft.mobile.task-detail.common.amount.total=Total amount to be transferred
lft.mobile.task-detail.common.payee-count={0} payee(s)
lft.mobile.task-detail.common.label.from=From
lft.mobile.task-detail.common.label.value-date=Value date
lft.mobile.task-detail.common.label.transaction-type=Transaction type
lft.mobile.task-detail.common.label.transaction-fee=Transaction fee
lft.mobile.task-detail.common.label.batch-no=Batch no.
lft.mobile.task-detail.common.label.purpose-of-transfer=Purpose of transfer
lft.mobile.task-detail.common.label.remarks-for-payee=Remarks for payee
lft.mobile.task-detail.common.label.your-reference=Your reference
lft.mobile.task-detail.common.label.ocbc-reference-no=OCBC reference no.
lft.mobile.task-detail.common.label.submitted-by=Submitted by
lft.mobile.task-detail.common.label.save-payee=Save payee
lft.mobile.task-detail.common.save-payee.desc=This payee will only be saved after your request has been authorised.
lft.mobile.task-detail.common.section.additional-details=Additional details
lft.mobile.task-detail.common.section.payee-details=Payee details
lft.mobile.task-detail.common.footer.caption=Please ensure that all details are correct before proceeding.
lft.mobile.task-detail.common.today=Today
lft.mobile.task-detail.common.fee.per-transaction={0} {1} /transaction
lft.mobile.task-detail.bifast.transaction-type=BI FAST
lft.mobile.task-detail.common.section.notify-payee=Notify payee of successful transfer
lft.mobile.task-detail.common.label.notify-email=Email
lft.mobile.task-detail.common.label.notify-remarks=Remarks
lft.mobile.task-detail.common.section.payee-residency=Payee's residency declaration
lft.mobile.task-detail.common.section.payee-address=Payee's address details
lft.mobile.task-detail.common.label.payee-is-a=Payee is a
lft.mobile.task-detail.common.label.payee-address=Address
lft.mobile.task-detail.common.label.remitter-category=Remitter category
lft.mobile.task-detail.common.label.payee-category=Payee category
lft.mobile.task-detail.qp.transaction-type=Online Transfer
lft.mobile.task-detail.rtgs.transaction-type=RTGS
lft.mobile.task-detail.llg.transaction-type=LLG/SKN
lft.mobile.task-detail.bifast.section.notify-payee=Notify payee of successful transfer
lft.mobile.task-detail.bifast.label.notify-email=Email
lft.mobile.task-detail.bifast.label.notify-remarks=Remarks
lft.mobile.task-detail.dtto.amount.transfer-amount=Amount to be transferred
lft.mobile.task-detail.dtto.rate.contract-no=Contract no.
lft.mobile.task-detail.dtto.rate.agreed-rate=Agreed rate
lft.mobile.task-detail.dtto.rate.dealer-name=Dealer name
lft.mobile.task-detail.dtto.rate.indicative-rate=Indicative rate
lft.mobile.task-detail.dtto.section.payee-bank-details=Payee bank details
lft.mobile.task-detail.dtto.section.payee-residency=Payee's residency declaration
lft.mobile.task-detail.dtto.section.payee-address=Payee's address details
lft.mobile.task-detail.dtto.section.underlying-document=Underlying Document
lft.mobile.task-detail.dtto.section.customer-declarations=Customer Declarations
lft.mobile.task-detail.dtto.section.regulatory-info=Regulatory Info
lft.mobile.task-detail.dtto.label.fees-to-be-paid-by=Fees to be paid by
lft.mobile.task-detail.dtto.label.swift-code=SWIFT code
lft.mobile.task-detail.dtto.label.payee-bank-and-address=Payee bank and address
lft.mobile.task-detail.dtto.label.payee-is-a=Payee is a
lft.mobile.task-detail.dtto.label.payee-address=Payee address
lft.mobile.task-detail.dtto.label.underlying-document=Underlying document
lft.mobile.task-detail.dtto.label.type-of-transaction=Type of Transaction (Mandatory for Domestic Customer)
lft.mobile.task-detail.dtto.label.aggregate-amount=Aggregate Amount of Foreign Transaction
lft.mobile.task-detail.dtto.label.purpose-of-use=Purpose of the Use of Foreign Currency
lft.mobile.task-detail.dtto.label.date-of-request=Date of Request of Foreign Currency
lft.mobile.task-detail.dtto.label.underlying-transaction-document=Underlying Transaction Document and/or Other Information
lft.mobile.task-detail.dtto.label.affiliation-status=Affiliation status
lft.mobile.task-detail.dtto.label.invoice-without-due-date=For Invoice/Commercial Invoice Without Due Date
lft.mobile.task-detail.dtto.label.payment-purpose=Payment purpose
lft.mobile.task-detail.dtto.label.payee-country-of-residence=Payee country of residence
lft.mobile.task-detail.dtto.label.payee-category=Payee category
lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Remitter country of residence
lft.mobile.task-detail.dtto.label.remitter-category=Remitter category
lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=The issuance date of Invoice/Commercial Invoice (either issued by foreign party or domestic party) as underlying\nTransaction shall be the due date; and
lft.mobile.task-detail.payroll.transaction-type=Payroll
lft.mobile.task-detail.payroll.management.transaction-type=Manage Payroll
```

### `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties`

```properties
lft.mobile.task-detail.common.transfer-to=Transfer ke
lft.mobile.task-detail.common.amount.single=Jumlah yang akan ditransfer
lft.mobile.task-detail.common.amount.total=Total jumlah yang akan ditransfer
lft.mobile.task-detail.common.payee-count={0} penerima
lft.mobile.task-detail.common.label.from=Dari
lft.mobile.task-detail.common.label.value-date=Tanggal efektif
lft.mobile.task-detail.common.label.transaction-type=Jenis transaksi
lft.mobile.task-detail.common.label.transaction-fee=Biaya transaksi
lft.mobile.task-detail.common.label.batch-no=No. batch
lft.mobile.task-detail.common.label.purpose-of-transfer=Tujuan transfer
lft.mobile.task-detail.common.label.remarks-for-payee=Catatan untuk penerima
lft.mobile.task-detail.common.label.your-reference=Referensi Anda
lft.mobile.task-detail.common.label.ocbc-reference-no=No. referensi OCBC
lft.mobile.task-detail.common.label.submitted-by=Diajukan oleh
lft.mobile.task-detail.common.label.save-payee=Simpan penerima
lft.mobile.task-detail.common.save-payee.desc=Penerima ini hanya akan disimpan setelah permintaan Anda diotorisasi.
lft.mobile.task-detail.common.section.additional-details=Rincian tambahan
lft.mobile.task-detail.common.section.payee-details=Rincian penerima
lft.mobile.task-detail.common.footer.caption=Pastikan semua rincian sudah benar sebelum melanjutkan.
lft.mobile.task-detail.common.today=Hari ini
lft.mobile.task-detail.common.fee.per-transaction={0} {1} /transaksi
lft.mobile.task-detail.bifast.transaction-type=BI FAST
lft.mobile.task-detail.common.section.notify-payee=Beri tahu penerima tentang transfer yang berhasil
lft.mobile.task-detail.common.label.notify-email=Email
lft.mobile.task-detail.common.label.notify-remarks=Catatan
lft.mobile.task-detail.common.section.payee-residency=Pernyataan domisili penerima
lft.mobile.task-detail.common.section.payee-address=Rincian alamat penerima
lft.mobile.task-detail.common.label.payee-is-a=Penerima adalah
lft.mobile.task-detail.common.label.payee-address=Alamat
lft.mobile.task-detail.common.label.remitter-category=Kategori pengirim
lft.mobile.task-detail.common.label.payee-category=Kategori penerima
lft.mobile.task-detail.qp.transaction-type=Transfer Online
lft.mobile.task-detail.rtgs.transaction-type=RTGS
lft.mobile.task-detail.llg.transaction-type=LLG/SKN
lft.mobile.task-detail.bifast.section.notify-payee=Beri tahu penerima tentang transfer yang berhasil
lft.mobile.task-detail.bifast.label.notify-email=Email
lft.mobile.task-detail.bifast.label.notify-remarks=Catatan
lft.mobile.task-detail.dtto.amount.transfer-amount=Jumlah yang akan ditransfer
lft.mobile.task-detail.dtto.rate.contract-no=No. kontrak
lft.mobile.task-detail.dtto.rate.agreed-rate=Kurs yang disepakati
lft.mobile.task-detail.dtto.rate.dealer-name=Nama dealer
lft.mobile.task-detail.dtto.rate.indicative-rate=Kurs indikatif
lft.mobile.task-detail.dtto.section.payee-bank-details=Rincian bank penerima
lft.mobile.task-detail.dtto.section.payee-residency=Pernyataan domisili penerima
lft.mobile.task-detail.dtto.section.payee-address=Rincian alamat penerima
lft.mobile.task-detail.dtto.section.underlying-document=Dokumen yang Mendasari
lft.mobile.task-detail.dtto.section.customer-declarations=Pernyataan Nasabah
lft.mobile.task-detail.dtto.section.regulatory-info=Informasi Regulasi
lft.mobile.task-detail.dtto.label.fees-to-be-paid-by=Biaya dibayar oleh
lft.mobile.task-detail.dtto.label.swift-code=Kode SWIFT
lft.mobile.task-detail.dtto.label.payee-bank-and-address=Bank dan alamat penerima
lft.mobile.task-detail.dtto.label.payee-is-a=Penerima adalah
lft.mobile.task-detail.dtto.label.payee-address=Alamat penerima
lft.mobile.task-detail.dtto.label.underlying-document=Dokumen pendukung
lft.mobile.task-detail.dtto.label.type-of-transaction=Jenis Transaksi (Wajib bagi Nasabah Domestik)
lft.mobile.task-detail.dtto.label.aggregate-amount=Jumlah Agregat Transaksi Valuta Asing
lft.mobile.task-detail.dtto.label.purpose-of-use=Tujuan Penggunaan Valuta Asing
lft.mobile.task-detail.dtto.label.date-of-request=Tanggal Permohonan Valuta Asing
lft.mobile.task-detail.dtto.label.underlying-transaction-document=Dokumen Transaksi yang Mendasari dan/atau Informasi Lainnya
lft.mobile.task-detail.dtto.label.affiliation-status=Status afiliasi
lft.mobile.task-detail.dtto.label.invoice-without-due-date=Untuk Invoice/Invoice Komersial Tanpa Tanggal Jatuh Tempo
lft.mobile.task-detail.dtto.label.payment-purpose=Tujuan pembayaran
lft.mobile.task-detail.dtto.label.payee-country-of-residence=Negara domisili penerima
lft.mobile.task-detail.dtto.label.payee-category=Kategori penerima
lft.mobile.task-detail.dtto.label.remitter-country-of-residence=Negara domisili pengirim
lft.mobile.task-detail.dtto.label.remitter-category=Kategori pengirim
lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=Tanggal penerbitan Invoice/Invoice Komersial (baik diterbitkan oleh pihak asing maupun domestik) sebagai transaksi yang mendasari\nTransaksi tersebut menjadi tanggal jatuh tempo; dan
lft.mobile.task-detail.payroll.transaction-type=Penggajian
lft.mobile.task-detail.payroll.management.transaction-type=Kelola Penggajian
```

### `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties`

```properties
lft.mobile.task-detail.common.transfer-to=转账至
lft.mobile.task-detail.common.amount.single=转账金额
lft.mobile.task-detail.common.amount.total=转账总金额
lft.mobile.task-detail.common.payee-count={0} 位收款人
lft.mobile.task-detail.common.label.from=转出账户
lft.mobile.task-detail.common.label.value-date=生效日期
lft.mobile.task-detail.common.label.transaction-type=交易类型
lft.mobile.task-detail.common.label.transaction-fee=交易手续费
lft.mobile.task-detail.common.label.batch-no=批次号
lft.mobile.task-detail.common.label.purpose-of-transfer=转账目的
lft.mobile.task-detail.common.label.remarks-for-payee=给收款人的备注
lft.mobile.task-detail.common.label.your-reference=您的参考号
lft.mobile.task-detail.common.label.ocbc-reference-no=OCBC参考号
lft.mobile.task-detail.common.label.submitted-by=提交人
lft.mobile.task-detail.common.label.save-payee=保存收款人
lft.mobile.task-detail.common.save-payee.desc=此收款人将在您的请求获得授权后才会被保存。
lft.mobile.task-detail.common.section.additional-details=其他详情
lft.mobile.task-detail.common.section.payee-details=收款人详情
lft.mobile.task-detail.common.footer.caption=请在继续之前确认所有详情均正确无误。
lft.mobile.task-detail.common.today=今天
lft.mobile.task-detail.common.fee.per-transaction={0} {1} /笔交易
lft.mobile.task-detail.bifast.transaction-type=BI FAST
lft.mobile.task-detail.common.section.notify-payee=通知收款人转账成功
lft.mobile.task-detail.common.label.notify-email=电子邮件
lft.mobile.task-detail.common.label.notify-remarks=备注
lft.mobile.task-detail.common.section.payee-residency=收款人居住地声明
lft.mobile.task-detail.common.section.payee-address=收款人地址详情
lft.mobile.task-detail.common.label.payee-is-a=收款人属于
lft.mobile.task-detail.common.label.payee-address=地址
lft.mobile.task-detail.common.label.remitter-category=汇款人类别
lft.mobile.task-detail.common.label.payee-category=收款人类别
lft.mobile.task-detail.qp.transaction-type=网上转账
lft.mobile.task-detail.rtgs.transaction-type=RTGS
lft.mobile.task-detail.llg.transaction-type=LLG/SKN
lft.mobile.task-detail.bifast.section.notify-payee=通知收款人转账成功
lft.mobile.task-detail.bifast.label.notify-email=电子邮件
lft.mobile.task-detail.bifast.label.notify-remarks=备注
lft.mobile.task-detail.dtto.amount.transfer-amount=待汇款金额
lft.mobile.task-detail.dtto.rate.contract-no=合同编号
lft.mobile.task-detail.dtto.rate.agreed-rate=约定汇率
lft.mobile.task-detail.dtto.rate.dealer-name=交易员姓名
lft.mobile.task-detail.dtto.rate.indicative-rate=参考汇率
lft.mobile.task-detail.dtto.section.payee-bank-details=收款银行详情
lft.mobile.task-detail.dtto.section.payee-residency=收款人居住地声明
lft.mobile.task-detail.dtto.section.payee-address=收款人地址详情
lft.mobile.task-detail.dtto.section.underlying-document=基础交易文件
lft.mobile.task-detail.dtto.section.customer-declarations=客户声明
lft.mobile.task-detail.dtto.section.regulatory-info=监管信息
lft.mobile.task-detail.dtto.label.fees-to-be-paid-by=费用承担方
lft.mobile.task-detail.dtto.label.swift-code=SWIFT代码
lft.mobile.task-detail.dtto.label.payee-bank-and-address=收款银行及地址
lft.mobile.task-detail.dtto.label.payee-is-a=收款人属于
lft.mobile.task-detail.dtto.label.payee-address=收款人地址
lft.mobile.task-detail.dtto.label.underlying-document=相关文件
lft.mobile.task-detail.dtto.label.type-of-transaction=交易类型（境内客户必填）
lft.mobile.task-detail.dtto.label.aggregate-amount=外汇交易总金额
lft.mobile.task-detail.dtto.label.purpose-of-use=外币使用目的
lft.mobile.task-detail.dtto.label.date-of-request=外币申请日期
lft.mobile.task-detail.dtto.label.underlying-transaction-document=基础交易文件和/或其他信息
lft.mobile.task-detail.dtto.label.affiliation-status=关联关系
lft.mobile.task-detail.dtto.label.invoice-without-due-date=适用于无到期日的发票/商业发票
lft.mobile.task-detail.dtto.label.payment-purpose=付款用途
lft.mobile.task-detail.dtto.label.payee-country-of-residence=收款人居住国家/地区
lft.mobile.task-detail.dtto.label.payee-category=收款人类别
lft.mobile.task-detail.dtto.label.remitter-country-of-residence=汇款人居住国家/地区
lft.mobile.task-detail.dtto.label.remitter-category=汇款人类别
lft.mobile.task-detail.dtto.common.invoice-without-due-date.desc=发票/商业发票（由境外或境内一方开具）的签发日期作为基础交易的日期\n应为交易到期日；并且
lft.mobile.task-detail.payroll.transaction-type=工资发放
lft.mobile.task-detail.payroll.management.transaction-type=工资管理
```

### `docs/mobile-task-detail-translations.md`

```md
# Mobile Task Detail – Translation Drafts

The labels for the mobile task-detail screen are kept here and reviewed here.

## Purpose and status

- Supported languages: English (`en`, also the fallback), Indonesian (`id`) and Simplified Chinese (`zh_CN`).
- **Indonesian and Chinese texts are drafts and need business/UX review.**
- The app picks the language with the `x-lang-id` request header (see `mobile-task-detail-api.md` §7). Any value the backend does not recognise falls back to English.

## Source of truth

The backend reads the labels from these three files:

| Language | File |
|---|---|
| English (fallback) | `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail.properties` |
| Indonesian | `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_id.properties` |
| Simplified Chinese | `ms-lib-fund-transfer-core/src/main/resources/i18n/lft-mobile-task-detail_zh_CN.properties` |

Rules:
- Every key in the bundle files starts with `lft.mobile.task-detail.`. The tables below leave that prefix out.
- **Change this file and the three bundle files together.** This file is where wording is reviewed; the bundles are what the app actually gets.
- `TaskDetailLabelsTest` fails if the three bundles do not have the same keys.
- The bundles are UTF-8, so write Indonesian and Chinese text directly (no `\uXXXX` escapes).
- In any message that has placeholders, a straight apostrophe `'` must be written as `''`.

## Section A – Task-detail labels (in use)

`{0}` and `{1}` are placeholders the backend fills in at runtime:
- `common.payee-count`: `{0}` = number of payees.
- `common.fee.per-transaction`: `{0}` = fee amount (e.g. `6,000.00`), `{1}` = currency (e.g. `IDR`).

| Key | English | Indonesian | Chinese | Review status |
|---|---|---|---|---|
| common.transfer-to | Transfer to | Transfer ke | 转账至 | draft |
| common.amount.single | Amount to be transferred | Jumlah yang akan ditransfer | 转账金额 | draft |
| common.amount.total | Total amount to be transferred | Total jumlah yang akan ditransfer | 转账总金额 | draft |
| common.payee-count | {0} payee(s) | {0} penerima | {0} 位收款人 | draft |
| common.label.from | From | Dari | 转出账户 | draft |
| common.label.value-date | Value date | Tanggal efektif | 生效日期 | draft |
| common.label.transaction-type | Transaction type | Jenis transaksi | 交易类型 | draft |
| common.label.transaction-fee | Transaction fee | Biaya transaksi | 交易手续费 | draft |
| common.label.batch-no | Batch no. | No. batch | 批次号 | draft |
| common.label.purpose-of-transfer | Purpose of transfer | Tujuan transfer | 转账目的 | draft |
| common.label.remarks-for-payee | Remarks for payee | Catatan untuk penerima | 给收款人的备注 | draft |
| common.label.your-reference | Your reference | Referensi Anda | 您的参考号 | draft |
| common.label.ocbc-reference-no | OCBC reference no. | No. referensi OCBC | OCBC参考号 | draft |
| common.label.submitted-by | Submitted by | Diajukan oleh | 提交人 | draft |
| common.label.save-payee | Save payee | Simpan penerima | 保存收款人 | draft |
| common.save-payee.desc | This payee will only be saved after your request has been authorised. | Penerima ini hanya akan disimpan setelah permintaan Anda diotorisasi. | 此收款人将在您的请求获得授权后才会被保存。 | draft |
| common.section.additional-details | Additional details | Rincian tambahan | 其他详情 | draft |
| common.section.payee-details | Payee details | Rincian penerima | 收款人详情 | draft |
| common.footer.caption | Please ensure that all details are correct before proceeding. | Pastikan semua rincian sudah benar sebelum melanjutkan. | 请在继续之前确认所有详情均正确无误。 | draft |
| common.today | Today | Hari ini | 今天 | draft |
| common.fee.per-transaction | {0} {1} /transaction | {0} {1} /transaksi | {0} {1} /笔交易 | draft |
| common.section.notify-payee | Notify payee of successful transfer | Beri tahu penerima tentang transfer yang berhasil | 通知收款人转账成功 | draft |
| common.label.notify-email | Email | Email | 电子邮件 | draft |
| common.label.notify-remarks | Remarks | Catatan | 备注 | draft |
| common.section.payee-residency | Payee's residency declaration | Pernyataan domisili penerima | 收款人居住地声明 | approved |
| common.section.payee-address | Payee's address details | Rincian alamat penerima | 收款人地址详情 | approved |
| common.label.payee-is-a | Payee is a | Penerima adalah | 收款人属于 | approved |
| common.label.payee-address | Address | Alamat | 地址 | approved |
| common.label.remitter-category | Remitter category | Kategori pengirim | 汇款人类别 | draft |
| common.label.payee-category | Payee category | Kategori penerima | 收款人类别 | draft |
| payroll.transaction-type | Payroll | Penggajian | 工资发放 | draft |
| payroll.management.transaction-type | Manage Payroll | Kelola Penggajian | 工资管理 | draft |
| qp.transaction-type | Online Transfer | Transfer Online | 网上转账 | approved |
| rtgs.transaction-type | RTGS | RTGS | RTGS | draft |
| llg.transaction-type | LLG/SKN | LLG/SKN | LLG/SKN | draft |
| dtto.amount.transfer-amount | Amount to be transferred | Jumlah yang akan ditransfer | 待汇款金额 | approved |
| dtto.rate.contract-no | Contract no. | No. kontrak | 合同编号 | draft |
| dtto.rate.agreed-rate | Agreed rate | Kurs yang disepakati | 约定汇率 | draft |
| dtto.rate.dealer-name | Dealer name | Nama dealer | 交易员姓名 | draft |
| dtto.rate.indicative-rate | Indicative rate | Kurs indikatif | 参考汇率 | draft |
| dtto.section.payee-bank-details | Payee bank details | Rincian bank penerima | 收款银行详情 | approved |
| dtto.section.payee-residency | Payee's residency declaration | Pernyataan domisili penerima | 收款人居住地声明 | approved |
| dtto.section.payee-address | Payee's address details | Rincian alamat penerima | 收款人地址详情 | approved |
| dtto.section.underlying-document | Underlying Document | Dokumen yang Mendasari | 基础交易文件 | approved |
| dtto.section.customer-declarations | Customer Declarations | Pernyataan Nasabah | 客户声明 | approved |
| dtto.section.regulatory-info | Regulatory Info | Informasi Regulasi | 监管信息 | approved |
| dtto.label.fees-to-be-paid-by | Fees to be paid by | Biaya dibayar oleh | 费用承担方 | approved |
| dtto.label.swift-code | SWIFT code | Kode SWIFT | SWIFT代码 | approved |
| dtto.label.payee-bank-and-address | Payee bank and address | Bank dan alamat penerima | 收款银行及地址 | approved |
| dtto.label.payee-is-a | Payee is a | Penerima adalah | 收款人属于 | approved |
| dtto.label.payee-address | Payee address | Alamat penerima | 收款人地址 | approved |
| dtto.label.underlying-document | Underlying document | Dokumen pendukung | 相关文件 | approved |
| dtto.label.type-of-transaction | Type of Transaction (Mandatory for Domestic Customer) | Jenis Transaksi (Wajib bagi Nasabah Domestik) | 交易类型（境内客户必填） | approved |
| dtto.label.aggregate-amount | Aggregate Amount of Foreign Transaction | Jumlah Agregat Transaksi Valuta Asing | 外汇交易总金额 | approved |
| dtto.label.purpose-of-use | Purpose of the Use of Foreign Currency | Tujuan Penggunaan Valuta Asing | 外币使用目的 | approved |
| dtto.label.date-of-request | Date of Request of Foreign Currency | Tanggal Permohonan Valuta Asing | 外币申请日期 | approved |
| dtto.label.underlying-transaction-document | Underlying Transaction Document and/or Other Information | Dokumen Transaksi yang Mendasari dan/atau Informasi Lainnya | 基础交易文件和/或其他信息 | approved |
| dtto.label.affiliation-status | Affiliation status | Status afiliasi | 关联关系 | approved |
| dtto.label.invoice-without-due-date | For Invoice/Commercial Invoice Without Due Date | Untuk Invoice/Invoice Komersial Tanpa Tanggal Jatuh Tempo | 适用于无到期日的发票/商业发票 | approved |
| dtto.label.payment-purpose | Payment purpose | Tujuan pembayaran | 付款用途 | approved |
| dtto.label.payee-country-of-residence | Payee country of residence | Negara domisili penerima | 收款人居住国家/地区 | approved |
| dtto.label.payee-category | Payee category | Kategori penerima | 收款人类别 | approved |
| dtto.label.remitter-country-of-residence | Remitter country of residence | Negara domisili pengirim | 汇款人居住国家/地区 | approved |
| dtto.label.remitter-category | Remitter category | Kategori pengirim | 汇款人类别 | approved |
| dtto.common.invoice-without-due-date.desc | The issuance date of Invoice/Commercial Invoice (either issued by foreign party or domestic party) as underlying\nTransaction shall be the due date; and | Tanggal penerbitan Invoice/Invoice Komersial (baik diterbitkan oleh pihak asing maupun domestik) sebagai transaksi yang mendasari\nTransaksi tersebut menjadi tanggal jatuh tempo; dan | 发票/商业发票（由境外或境内一方开具）的签发日期作为基础交易的日期\n应为交易到期日；并且 | approved |
| bifast.transaction-type | BI FAST | BI FAST | BI FAST | draft |
| bifast.section.notify-payee | Notify payee of successful transfer | Beri tahu penerima tentang transfer yang berhasil | 通知收款人转账成功 | draft |
| bifast.label.notify-email | Email | Email | 电子邮件 | draft |
| bifast.label.notify-remarks | Remarks | Catatan | 备注 | draft |

Review status values: `draft` (not reviewed yet), `in-review`, `approved`.

## Section B – Drafts not in use yet

Add new wording here before it goes into code, for example labels for a new product or a future feature. Follow the key conventions below.

| Key | English | Indonesian | Chinese | Target feature | Review status |
|---|---|---|---|---|---|
| | | | | | |

## Workflow

1. Add or update the row in this file: Section B for new keys, Section A for keys already in use.
2. Have business/UX review the wording and set the status to `in-review`, then `approved`.
3. Copy the approved text into **all three** `.properties` files under the same key, with the `lft.mobile.task-detail.` prefix.
4. When the key is used in code, move the row from Section B to Section A.
5. If the change adds a new key, update the backend test fixtures if needed (see `docs/mobile-task-detail-dev-guide.md` §6).

## Key conventions

- `common.*`: labels shared by all products (e.g. `common.label.from`).
- `<product>.*`: labels for one product only (e.g. `bifast.section.notify-payee`, `rtgs.transaction-type`).
- Use lowercase, `.`-separated groups and kebab-case names: `group.sub-group.name`.
- Once a key is in use, don't rename it. Add a new key instead.

## Terminology conventions

| English | Indonesian | Chinese |
|---|---|---|
| Authoriser | pemberi otorisasi | 授权员 |
| Transaction | transaksi | 交易 |
| Payee | penerima | 收款人 |
| Bank | Bank (always capitalised) | 银行 |

- Product names such as "BI FAST", "RTGS" and "OCBC" are never translated.
- Data values (names, references, remarks), codes, amounts and dates are never translated. Only display text is.
```

### `ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailStatusDictionaryService.java`

```java
package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core;

import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusInfoDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLocaleResolver;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailMessageConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the mobile task-detail status dictionary
 * (GET /v1/local-fund-transfer/mobile/task-detail/status-info).
 *
 * <p>Static reference data: one entry per {@link TaskDetailStatusEnum}, with the label and
 * description localized to the request language. The {@code code} is the enum name, which is
 * the same value the task-detail response emits in its {@code status} field.
 */
@Service
public class TaskDetailStatusDictionaryService {

    private static final String KEY_PREFIX = "lft.mobile.task-detail.status.";

    private final MessageSource statusMessageSource;
    private final TaskDetailLocaleResolver localeResolver;

    public TaskDetailStatusDictionaryService(
            @Qualifier(TaskDetailMessageConfig.STATUS_MESSAGE_SOURCE_BEAN) MessageSource statusMessageSource,
            TaskDetailLocaleResolver localeResolver) {
        this.statusMessageSource = statusMessageSource;
        this.localeResolver = localeResolver;
    }

    public TaskDetailStatusDTO localize(TaskDetailStatusEnum status, Locale locale) {
        String base = KEY_PREFIX + status.name();
        return TaskDetailStatusDTO.builder()
                .code(status.name())
                .label(statusMessageSource.getMessage(base + ".label", null, locale))
                .description(statusMessageSource.getMessage(base + ".desc", null, locale))
                .build();
    }

    public List<TaskDetailStatusInfoDTO> statusInfo() {
        Locale locale = localeResolver.resolve();
        List<TaskDetailStatusInfoDTO> result = new ArrayList<>(TaskDetailStatusEnum.values().length);
        for (TaskDetailStatusEnum status : TaskDetailStatusEnum.values()) {
            String base = KEY_PREFIX + status.name();
            result.add(TaskDetailStatusInfoDTO.builder()
                    .code(status.name())
                    .label(statusMessageSource.getMessage(base + ".label", null, locale))
                    .description(statusMessageSource.getMessage(base + ".desc", null, locale))
                    .build());
        }
        return result;
    }
}
```

### `ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/giro/mobile/PayrollMobileTaskDetailService.java`

```java
package com.ocbc.ms.fundtransfer.lib.corporate.service.giro.mobile;

import com.ocbc.ms.core.exception.GenericBadException;
import com.ocbc.ms.fundtransfer.lib.corporate.constant.GIROConstants;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRODetailDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.GIRORequestDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.MobileTaskDetailResponseDTO;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmount;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailAmountItem;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFieldItem;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailFooter;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailHeader;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailListItem;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailMoney;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSection;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailSectionType;
import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.mobile.taskdetail.TaskDetailStatusEnum;
import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.FundTransferErrorCode;
import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.TransactionType;
import com.ocbc.ms.fundtransfer.lib.corporate.service.EntitlementService;
import com.ocbc.ms.fundtransfer.lib.corporate.service.GIROPaymentService;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.core.TaskDetailStatusDictionaryService;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.format.TaskDetailFormatter;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.i18n.TaskDetailLabels;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailFields;
import com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.mobile.taskdetail.support.TaskDetailSections;
import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PayrollMobileTaskDetailService {
    private final GIROPaymentService giroPaymentService;
    private final EntitlementService entitlementService;
    private final TaskDetailLabels taskDetailLabels;
    private final TaskDetailFormatter formatter;
    private final TaskDetailStatusDictionaryService statusDictionary;

    public MobileTaskDetailResponseDTO getTaskDetail(UUID workflowId, Pageable pageable) {
        var task = giroPaymentService.getBatchTaskDetailsByWorkFlowId(workflowId, pageable, true);
        var group = (TransactionRecordGroupDTO) task.getDetail();
        String product = group.getGroupType();
        if (!GIROConstants.PAYROLL_PRODUCT_CODE.equals(product)
                && !GIROConstants.MANAGEMENT_PAYROLL_PRODUCT_CODE.equals(product)) {
            throw new GenericBadException(FundTransferErrorCode.TRANSACTION_RECORD_GROUP_NOT_FOUND,
                    new Object[]{workflowId});
        }
        entitlementService.validateCustomerActionFunction(product, List.of(GIROConstants.VIEW_ACTION));

        var payroll = (GIRORequestDTO) group.getGroupDetail();
        var labels = taskDetailLabels.bind();
        Page<GIRODetailDTO> payees = payroll.getDetailsPage();
        boolean single = TransactionType.SINGLE.name().equals(group.getTransactionType());
        String productName = labels.get(GIROConstants.PAYROLL_PRODUCT_CODE.equals(product)
                ? "payroll.transaction-type" : "payroll.management.transaction-type");
        boolean showPayees = payroll.isViewSensitive() || single || TransactionType.BATCH.name().equals(group.getTransactionType());
        List<TaskDetailListItem> items = showPayees
                ? payees.stream().map(row -> payee(row, payroll)).toList() : List.of();
        String title = single && !items.isEmpty() ? items.get(0).getTitle()
                : labels.get("common.payee-count", payees.getTotalElements());
        List<TaskDetailSection> sections = new ArrayList<>();
        sections.add(general(payroll, productName, labels));
        if (!items.isEmpty()) {
            sections.add(TaskDetailSection.builder().id(TaskDetailSections.ID_PAYEE_DETAILS)
                    .type(TaskDetailSectionType.LIST).title(labels.get("common.section.payee-details"))
                    .badge(String.valueOf(payees.getTotalElements())).items(items).build());
        }
        var status = status(task.getState().getStateName());
        return MobileTaskDetailResponseDTO.builder().transferType(product)
                .transactionType(single ? TransactionType.SINGLE.name() : TransactionType.BATCH.name())
                .header(TaskDetailHeader.builder().label(labels.get("common.transfer-to")).title(title).build())
                .amount(amount(payroll, single, labels)).sections(sections)
                .status(status == null ? null : statusDictionary.localize(status, labels.locale()))
                .footer(TaskDetailFooter.builder().caption(labels.get("common.footer.caption"))
                        .actions(List.of()).build())
                .build();
    }

    private TaskDetailSection general(GIRORequestDTO payroll, String productName, TaskDetailLabels.Bound labels) {
        List<TaskDetailFieldItem> fields = new ArrayList<>();
        addField(fields, labels, TaskDetailFields.KEY_FROM, payroll.getFromAccountNo());
        if (payroll.getValueDate() != null) {
            addField(fields, labels, TaskDetailFields.KEY_VALUE_DATE,
                    payroll.getValueDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", labels.locale())));
        }
        addField(fields, labels, TaskDetailFields.KEY_TRANSACTION_TYPE, productName);
        addField(fields, labels, TaskDetailFields.KEY_BATCH_NO, payroll.getBatchNo());
        addField(fields, labels, TaskDetailFields.KEY_YOUR_REFERENCE, payroll.getCustomerReferenceNo());
        addField(fields, labels, TaskDetailFields.KEY_OCBC_REFERENCE_NO, payroll.getTrxnReferenceNo());
        addField(fields, labels, TaskDetailFields.KEY_SUBMITTED_BY, payroll.getCreateBy());
        return TaskDetailSection.builder().id(TaskDetailSections.ID_GENERAL)
                .type(TaskDetailSectionType.FIELD_GROUP).fields(fields).build();
    }

    private void addField(List<TaskDetailFieldItem> fields, TaskDetailLabels.Bound labels, String key, String value) {
        if (StringUtils.isNotBlank(value)) {
            fields.add(TaskDetailFields.text(key, labels.get("common.label." + key), value));
        }
    }

    private TaskDetailListItem payee(GIRODetailDTO row, GIRORequestDTO payroll) {
        String currency = StringUtils.defaultIfBlank(payroll.getFromAccountCurrencyCode(), payroll.getAccountCurrencyCode());
        return TaskDetailListItem.builder()
                .title(row.getBeneficiaryName())
                .subtitle(TaskDetailFields.joinNonBlank(" – ", row.getBeneficiaryBankName(), row.getBeneficiaryAccountNo()))
                .amount(!payroll.isViewSensitive() || row.getTransactionAmount() == null ? null
                        : TaskDetailMoney.builder().value(formatter.moneyWithCcy(row.getTransactionAmount(), currency)).ccy(currency).build())
                .build();
    }

    private TaskDetailAmount amount(GIRORequestDTO payroll, boolean single, TaskDetailLabels.Bound labels) {
        if (!payroll.isViewSensitive()) {
            return null;
        }
        BigDecimal value = payroll.isViewAuthorizationAmount() ? payroll.getTotalAuthorizationAmount() : payroll.getTotalAmount();
        if (value == null) {
            return null;
        }
        String currency = StringUtils.defaultIfBlank(payroll.getFromAccountCurrencyCode(), payroll.getAccountCurrencyCode());
        var item = TaskDetailAmountItem.builder().label(labels.get(single ? "common.amount.single" : "common.amount.total"))
                .value(formatter.moneyWithCcy(value, currency)).ccy(currency).build();
        return TaskDetailAmount.builder().items(List.of(item)).build();
    }

    private TaskDetailStatusEnum status(String state) {
        if (state == null) {
            return null;
        }
        return switch (state) {
            case "DRAFT" -> TaskDetailStatusEnum.SAVED;
            case "PENDING_APPROVAL", "APPROVAL_IN_PROGRESS" -> TaskDetailStatusEnum.PENDING_AUTH;
            case "PENDING_VERIFICATION" -> TaskDetailStatusEnum.PENDING_VERIFICATION;
            case "APPROVED", "SUBMITTED_TO_BANK" -> TaskDetailStatusEnum.AUTHORISED;
            case "RECALLED" -> TaskDetailStatusEnum.RECALLED;
            case "REJECTED" -> TaskDetailStatusEnum.REJECTED;
            case "CANCELLED", "STOPPED" -> TaskDetailStatusEnum.CANCELLED;
            default -> null;
        };
    }
}
```
