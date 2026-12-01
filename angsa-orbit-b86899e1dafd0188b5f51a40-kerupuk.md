# Diff eksekusi rollover setelah approval

Perubahan terbatas pada handler pasca-approval rollover, helper Core/Teller dan penyimpanan rollover, tiga konfigurasi ID yang berlaku, serta dokumentasi rollover. Teller memakai pool yang sama dengan download advice melalui transport JSON khusus rollover. Database lokal diperbarui setelah Core mengonfirmasi instruksi baru.

Pemeriksaan statis mencocokkan tujuh path dengan controller Core, menelusuri callback Kafka, dan memeriksa alur transaksi lokal serta release teller. Aplikasi, build, dan tes tidak dijalankan. DNS deployment dan respons Core aktual belum diverifikasi. Jika Core berubah sebelum audit lokal berhasil commit, eksekusi berikutnya memerlukan rekonsiliasi karena kode lama sudah berbeda. Listener Kafka tetap mencatat exception dengan perilaku yang sudah ada.

Diff dinormalisasi ke LF. Hunk file konfigurasi memakai konteks nol agar hanya menampilkan properti rollover yang ditambahkan.

## `src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
--- a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
+++ b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverWorkflowService.java
@@ -1,282 +1,214 @@
 package com.ocbc.ms.deposit.service.workflow;
 
-import com.fasterxml.jackson.annotation.JsonProperty;
 import com.fasterxml.jackson.databind.ObjectMapper;
 import com.ocbc.ms.core.bean.RequestHeader;
-import com.ocbc.ms.core.exception.GenericBadException;
-import com.ocbc.ms.deposit.client.AccountsCorpClientV2;
-import com.ocbc.ms.deposit.client.CreatePreTimeDepositClient;
-import com.ocbc.ms.deposit.client.LimitClient;
-import com.ocbc.ms.deposit.client.TimeDepositRolloverClient;
 import com.ocbc.ms.deposit.constant.TimeDepositConstants;
 import com.ocbc.ms.deposit.exception.BaseServiceException;
-import com.ocbc.ms.deposit.model.dto.AccountDTO;
-import com.ocbc.ms.deposit.model.dto.CreatePreTimeDepositRequestDTO;
-import com.ocbc.ms.deposit.model.dto.CreatePreTimeDepositResponseDTO;
-import com.ocbc.ms.deposit.model.dto.GeneralChargesDefaultResDTO;
-import com.ocbc.ms.deposit.model.dto.GeneralChargesResDTO;
-import com.ocbc.ms.deposit.model.dto.RolloverHandleApprovalDTO;
-import com.ocbc.ms.deposit.model.dto.StructureChargesInqDTO;
-import com.ocbc.ms.deposit.model.dto.TimeDepositRolloverDetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.AccountOpeningDetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.DetailDTO;
-import com.ocbc.ms.deposit.model.dto.specialrate.RelationAccountDTO;
-import com.ocbc.ms.deposit.model.enums.TimeDepositErrorCode;
+import com.ocbc.ms.deposit.model.dto.RateNumberDTO;
+import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
 import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
-import com.ocbc.ms.deposit.model.request.UpdateTimeDepositRateRequest;
 import com.ocbc.ms.deposit.model.request.specialrate.SearchSpecialRateRequest;
-import com.ocbc.ms.deposit.model.response.AccountInquiryListResponse;
-import com.ocbc.ms.deposit.model.response.CalendarCutOffTimeDTO;
-import com.ocbc.ms.deposit.model.response.TimeDepositDetailResponse;
-import com.ocbc.ms.deposit.model.dto.engine.AccountOpeningDetail;
-import com.ocbc.ms.deposit.model.dto.engine.AlternateAccountKeyDetail;
-import com.ocbc.ms.deposit.model.dto.engine.OtherDetail;
-import com.ocbc.ms.deposit.model.dto.engine.RolloverHandleBCDTO;
-import com.ocbc.ms.deposit.model.dto.engine.TimeDepositDetail;
-import com.ocbc.ms.deposit.model.enums.AccountType;
-import com.ocbc.ms.deposit.model.response.BaseResponse;
-import com.ocbc.ms.deposit.model.response.TimeDepositCreatePostResponse;
-import com.ocbc.ms.deposit.model.response.TimeDepositCreatePreResponse;
+import com.ocbc.ms.deposit.repository.RateNumberRepository;
 import com.ocbc.ms.deposit.repository.TDSpecialRateRepository;
 import com.ocbc.ms.deposit.repository.entity.TDSpecialRate;
-import com.ocbc.ms.deposit.service.CalendarCommandService;
-import com.ocbc.ms.deposit.service.impl.TimeDepositRolloverService;
 import com.ocbc.ms.deposit.specification.TDSpecialRateSpecification;
 import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
 import com.ocbc.ms.lib.workflow.model.dto.WorkflowTaskDTO;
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
 import lombok.RequiredArgsConstructor;
-import lombok.extern.slf4j.Slf4j;
-import org.apache.commons.lang3.ObjectUtils;
 import org.apache.commons.lang3.StringUtils;
-import org.apache.logging.log4j.spi.ObjectThreadContextMap;
-import org.springframework.data.jpa.domain.Specification;
+import org.springframework.core.ParameterizedTypeReference;
 import org.springframework.stereotype.Service;
-
-import java.math.BigDecimal;
-import java.time.ZoneId;
-import java.util.Date;
+import org.springframework.transaction.annotation.Transactional;
+
 import java.util.List;
-import java.util.Optional;
+import java.util.Objects;
 import java.util.UUID;
 
-@Slf4j
 @Service
 @RequiredArgsConstructor
 public class RolloverWorkflowService {
-    private final AccountsCorpClientV2 accountsCorpClientV2;
-    private final LimitClient limitClient;
-    private final CalendarCommandService calendarCommandService;
-    private final TimeDepositRolloverClient timeDepositRolloverClient;
+
     private final ObjectMapper objectMapper;
-    private final TDSpecialRateRepository tdSpecialRateRepository;
-    private final CreatePreTimeDepositClient createPreTimeDepositClient;
-
-    // # ===================================================
-    // # Private Utilities
-    // # ===================================================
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
-        if (StringUtils.isNotBlank(tdData.getDealPromoCode())) {
-            Specification<TDSpecialRate> spec = TDSpecialRateSpecification.filter(
-                    new SearchSpecialRateRequest(
-                            tdData.getDealPromoCode(),
-                            tdData.getOrgId(),
-                            null,
-                            null,
-                            tdData.getTenorType(),
-                            null
-                    )
-            );
-
-            List<TDSpecialRate> candidates = tdSpecialRateRepository.findAll(spec);
-            TDSpecialRate specialRate = candidates.stream()
-                    .filter(r -> r.getTenor() != null
-                            && r.getTenor().equals(tdData.getTenor()))
-                    .filter(r -> r.getInterestTerm() != null
-                            && r.getInterestTerm().equals(tdData.getIntTerm()))
-                    .filter(r -> r.getPlacementAmount() != null
-                            && r.getPlacementAmount().compareTo(tdData.getSubsAmount()) == 0)
-                    .filter(r -> r.getTenorTypeOption() != null
-                            && r.getTenorTypeOption() == tdData.getTenorType())
-                    .findFirst()
-                    .orElse(null);
-
-            if (specialRate == null) throw new BaseServiceException(
-                    TimeDepositConstants.SPECIAL_RATE_TDO_NOT_FOUND,
-                    "Deal/Promo Code Not Found",
-                    "Deal/Promo Code Tidak Ditemukan");
-
-            if (specialRate.getNikApproval() != null)
-                tdData.setApprovalUserId(specialRate.getNikApproval());
-        }
-
-        return RolloverHandleBCDTO
-                .builder()
-                .renewalCode(tdData.getRolloverType().name())
-                .newRenewalCode(tdData.getNewRolloverType().name())
-                .tdAccount(AlternateAccountKeyDetail
-                        .builder()
-                        .accountNo(tdData.getDebitAcctNo())
-                        .accountType("T")
-                        .currencyType(tdData.getDebitAcctCcy())
-                        .cifNo(tdData.getOrgCifNo())
-                        .mcBit(tdData.getMcaFlag())
-                        .branchCode(tdData.getBranchCode())
-                        .prodCd(tdData.getProdCd())
-                        .accountName(tdData.getDebitAcctNm())
-                        .build())
-                .casaRelationAccount(AlternateAccountKeyDetail
-                        .builder()
-                        .accountNo(tdData.getRefAcctNo())
-                        .accountType("S")
-                        .currencyType(tdData.getDebitAcctCcy())
-                        .cifNo(tdData.getOrgCifNo())
-                        .mcBit(tdData.getMcaFlag())
-                        .branchCode(tdData.getBranchCode())
-                        .prodCd(tdData.getProdCd())
-                        .accountName(tdData.getDebitAcctNm())
-                        .build())
-                .otherDetail(OtherDetail
-                        .builder()
-                        .bankRefNo(tdData.getBankRef())
-                        .custRefNo(tdData.getCustomerReferenceNo())
-                        .processingFee(getProcessingFee(requestHeader, tdData.getDebitAcctNo(), tdData.getDebitAcctCcy()))
-                        .rateVariance(tdData.getVariantRate())
-                        .rateVarianceCode(tdData.getVariantRateCode())
-                        .approvalUserId(tdData.getApprovalUserId())
-                        .build())
-                .build();
-    }
-    private BigDecimal resolveStructureCharges(String feeId, RequestHeader requestHeader, Boolean isCot) {
-        StructureChargesInqDTO structureCharges = limitClient.getStructureCharges(feeId, requestHeader, requestHeader.getOrgId());
-        if (ObjectUtils.isEmpty(structureCharges.getContent())) {
-            log.warn("[postToFunding] No structure charge for feeId={}, falling back to default", feeId);
-            return resolveDefaultCharges(requestHeader, isCot);
-        }
-
-        String chargeId = structureCharges.getContent().getFirst().getId();
-
-        GeneralChargesResDTO tdoGeneralCharges = limitClient.getGeneralChargeById(UUID.fromString(chargeId), requestHeader)
+    private final RolloverCoreClient core;
+    private final RolloverMaintenanceStore store;
+    private final RateNumberRepository rateNumbers;
+    private final TDSpecialRateRepository specialRates;
+
+    @Transactional
+    public void handleApproval(RequestHeader header, WorkflowTaskDTO workflowTask) {
+        TransactionRecordGroupDTO group = objectMapper.convertValue(workflowTask.getDetail(), TransactionRecordGroupDTO.class);
+        UUID groupId = Objects.requireNonNull(group.getTransactionRecordGroupId(), "Missing rollover transaction group ID");
+        TDRolloverRequestDTO approved = objectMapper.convertValue(group.getGroupDetail(), TDRolloverRequestDTO.class);
+        String number = StringUtils.trimToNull(approved.getDebitAcctNo());
+        String currency = StringUtils.trimToNull(approved.getDebitAcctCcy());
+        String organization = StringUtils.trimToNull(approved.getOrgId());
+        RolloverType previous = approved.getRolloverType();
+        RolloverType target = approved.getNewRolloverType();
+        if (number == null || currency == null || organization == null || previous == null || target == null) {
+            throw new IllegalArgumentException("Incomplete rollover approval data");
+        }
+        if (!organization.equals(StringUtils.trim(group.getCustomerId()))) {
+            throw new IllegalArgumentException("Rollover approval organization differs from transaction group");
+        }
+        if (previous == target || store.isCompleted(groupId)) {
+            return;
+        }
+
+        UUID openingId = store.lockOpening(number, currency, organization);
+        if (store.isCompleted(groupId)) {
+            return;
+        }
+
+        BaseAccount account = new BaseAccount();
+        account.setAccountNo(number);
+        account.setAccountType("T");
+
+        String teller = core.acquireTeller();
+        try {
+            InquiryTimeDepositCoreData inquiry = readDeposit(header, teller, account, currency, previous);
+            InquiryTimeDepositAccountDetailCoreData detail = readDetail(header, teller, account, currency, previous);
+            RolloverCorePayloads.Relation relation = readRelation(header, teller, number, currency);
+            Object maintenance = maintenancePayload(account, currency, inquiry, detail, target, relation);
+            if (previous != RolloverType.N) {
+                updateRate(header, teller, account, currency, approved, detail);
+                inquiry = readDeposit(header, teller, account, currency, previous);
+                detail = readDetail(header, teller, account, currency, previous);
+                maintenance = maintenancePayload(account, currency, inquiry, detail, target, relation);
+            }
+
+            if (maintenance instanceof NewAccountMaintainChangeCoreRequest request) {
+                core.postCore(header, teller, "/account/new/maintain/03806", request,
+                        new ParameterizedTypeReference<Response<NewAccountMaintainChangeCoreData>>() {});
+            } else {
+                core.postCore(header, teller, "/file/maintain/change/03807", maintenance,
+                        new ParameterizedTypeReference<Response<FileMaintainChangeCoreData>>() {});
+            }
+            InquiryTimeDepositCoreData result = readDeposit(header, teller, account, currency, target);
+            if (!target.getInterestDisposition().equals(StringUtils.trim(result.getInterestDisposition()))) {
+                throw new IllegalStateException("Core did not confirm the approved interest disposition");
+            }
+            store.complete(openingId, groupId, approved, relation);
+        } finally {
+            core.releaseTeller(teller);
+        }
+    }
+
+    private InquiryTimeDepositCoreData readDeposit(RequestHeader header, String teller, BaseAccount account,
+                                                  String currency, RolloverType expected) {
+        InquiryTimeDepositCoreData data = core.postCore(header, teller, "/account/inquiry/03607", account,
+                new ParameterizedTypeReference<Response<InquiryTimeDepositCoreData>>() {});
+        validateSnapshot(currency, expected, data.getCurrencyType(), data.getAutorenewalCode());
+        return data;
+    }
+
+    private InquiryTimeDepositAccountDetailCoreData readDetail(RequestHeader header, String teller, BaseAccount account,
+                                                              String currency, RolloverType expected) {
+        InquiryTimeDepositAccountDetailCoreData detail = core.postCore(header, teller, "/account/detail/inquiry/03602", account,
+                new ParameterizedTypeReference<Response<InquiryTimeDepositAccountDetailCoreData>>() {});
+        validateSnapshot(currency, expected, detail.getCurrencyType(), detail.getAutorenewalCode());
+        return detail;
+    }
+
+    private void validateSnapshot(String currency, RolloverType expected, String coreCurrency, String coreRenewal) {
+        if (!currency.equals(StringUtils.trim(coreCurrency)) || !expected.name().equals(StringUtils.trim(coreRenewal))) {
+            throw new BaseServiceException("01556", "Core currency or renewal code differs from expected rollover state", null);
+        }
+    }
+
+    private RolloverCorePayloads.Relation readRelation(RequestHeader header, String teller, String number, String currency) {
+        var request = new InquiryRelationAccount02520CoreRequest();
+        request.setPrimaryAcctNo(number);
+        request.setPrimaryAcctType("T");
+        request.setRelationshipCode("");
+        request.setSequenceNo("");
+        InquiryRelationAccount02520Response response = core.postCore(header, teller, "/relation/inquiry/02520", request,
+                new ParameterizedTypeReference<Response<InquiryRelationAccount02520Response>>() {});
+        List<InquiryRelationAccount02520CoreData> relations = response.getRelation_list();
+        if (relations == null) {
+            throw new IllegalStateException("Core did not return a rollover relation");
+        }
+        List<RolloverCorePayloads.Relation> candidates = relations.stream()
+                .filter(relation -> currency.equals(StringUtils.trim(relation.getSecondaryAcctCcy())))
+                .filter(relation -> Objects.toString(relation.getSequenceNo(), "").trim().matches("0+"))
+                .map(relation -> new RolloverCorePayloads.Relation(
+                        StringUtils.trimToNull(relation.getSecondaryAcctNo()),
+                        StringUtils.trimToNull(relation.getSecondaryAcctType()),
+                        StringUtils.trimToNull(relation.getSecondaryAcctBranch()), currency))
+                .distinct()
+                .toList();
+        if (candidates.size() != 1 || candidates.getFirst().accountNo() == null
+                || candidates.getFirst().accountType() == null || candidates.getFirst().branch() == null) {
+            throw new IllegalStateException("Core did not identify one complete settlement account for rollover");
+        }
+        return candidates.getFirst();
+    }
+
+    private Object maintenancePayload(BaseAccount account, String currency, InquiryTimeDepositCoreData inquiry,
+                                      InquiryTimeDepositAccountDetailCoreData detail, RolloverType target,
+                                      RolloverCorePayloads.Relation relation) {
+        String status = StringUtils.trimToNull(inquiry.getStatus());
+        if (status == null || StringUtils.isBlank(inquiry.getCifNo())) {
+            throw new IllegalStateException("Core rollover inquiry is missing status or CIF");
+        }
+        if ("4".equals(status)) {
+            return RolloverCorePayloads.maintenance(new NewAccountMaintainChangeCoreRequest(),
+                    account, currency, inquiry, detail, target, relation);
+        }
+        return RolloverCorePayloads.maintenance(new FileMaintainChangeCoreData(),
+                account, currency, inquiry, detail, target, relation);
+    }
+
+    private void updateRate(RequestHeader header, String teller, BaseAccount account, String currency,
+                            TDRolloverRequestDTO approved, InquiryTimeDepositAccountDetailCoreData detail) {
+        if (StringUtils.isBlank(approved.getProdCd()) || approved.getSubsAmount() == null) {
+            throw new IllegalArgumentException("Rollover approval is missing product code or subscription amount");
+        }
+        RateNumberDTO rateNumber = rateNumbers.getRateNumber(approved.getProdCd(), currency, approved.getSubsAmount());
+        if (rateNumber == null || rateNumber.getRateNumber() == null || rateNumber.getRateNumber() <= 0) {
+            throw new IllegalStateException("No master rate number for rollover");
+        }
+
+        String approvalUser = resolveRateApproval(approved);
+        var request = new MasterRateCoreRequest();
+        request.setRateNumber(rateNumber.getRateNumber().toString());
+        request.setRateCurrency(currency);
+        MasterRateCoreResponse rates = core.postCore(header, teller, "/masterrate/inquiry/00650", request,
+                new ParameterizedTypeReference<Response<MasterRateCoreResponse>>() {});
+        var payload = RolloverCorePayloads.rate(account, currency, detail, rates, approved.getVariantRate(),
+                approved.getVariantRateCode(), approvalUser);
+        core.postCore(header, teller, "/file/maintain/specialrate/03803", payload,
+                new ParameterizedTypeReference<Response<FileMaintainSpecialRateCoreData>>() {});
+    }
+
+    private String resolveRateApproval(TDRolloverRequestDTO approved) {
+        if (StringUtils.isBlank(approved.getDealPromoCode())) {
+            return approved.getApprovalUserId();
+        }
+        TDSpecialRate rate = specialRates.findAll(TDSpecialRateSpecification.filter(new SearchSpecialRateRequest(
+                        approved.getDealPromoCode(), approved.getOrgId(), null, null, approved.getTenorType(), null)))
                 .stream()
-                .filter(charge -> "TDO".equals(charge.getProductCode()))
+                .filter(candidate -> candidate.getTenor() != null && candidate.getTenor().equals(approved.getTenor()))
+                .filter(candidate -> candidate.getInterestTerm() != null && candidate.getInterestTerm().equals(approved.getIntTerm()))
+                .filter(candidate -> candidate.getPlacementAmount() != null
+                        && candidate.getPlacementAmount().compareTo(approved.getSubsAmount()) == 0)
+                .filter(candidate -> candidate.getTenorTypeOption() != null
+                        && candidate.getTenorTypeOption() == approved.getTenorType())
                 .findFirst()
-                .orElseThrow(() -> new GenericBadException(TimeDepositErrorCode.GENERAL_CHARGES_TDO_NOT_FOUND));
-
-        BigDecimal charges;
-
-        if (isCot) {
-            charges = tdoGeneralCharges.getChargesAmount();
-        } else {
-            charges = tdoGeneralCharges.getChargesCotAmount();
-        }
-
-        return charges;
-    }
-    private BigDecimal resolveDefaultCharges(RequestHeader requestHeader, Boolean isCot) {
-        List<GeneralChargesDefaultResDTO> defaultCharges =
-                limitClient.getGeneralChargesDefault(requestHeader);
-
-        GeneralChargesDefaultResDTO tdoChargesList = defaultCharges.stream()
-                .filter(charge -> "TDO".equals(charge.getProductCode()))
-                .findFirst()
-                .orElseThrow(() -> new GenericBadException(TimeDepositErrorCode.GENERAL_CHARGES_TDO_NOT_FOUND));
-
-        BigDecimal charges;
-
-        if (isCot) {
-            charges = tdoChargesList.getChargesAmount();
-        } else {
-            charges = tdoChargesList.getChargesCotAmount();
-        }
-
-        return charges;
-    }
-    private BigDecimal getProcessingFee(RequestHeader requestHeader, String accountNo, String accountCcy) {
-        AccountInquiryListResponse.AccountInfo acct = accountsCorpClientV2.getAccountByAccountAndCurrencyAndOrg(
-                accountNo, accountCcy, UUID.fromString(requestHeader.getCustomerId()), requestHeader);
-        BaseResponse<CalendarCutOffTimeDTO> cotCheck = calendarCommandService.validateBboServiceAvailabilityCot(requestHeader);
-
-        Boolean isCot = cotCheck.getData().getAllowToPlaceTimeDeposit();
-        String feeId = null;
-        if (acct != null) feeId = acct.getFeeId();
-
-        BigDecimal charges;
-
-        if (StringUtils.isNotBlank(feeId)) charges = resolveStructureCharges(feeId, requestHeader, isCot);
-        else charges = resolveDefaultCharges(requestHeader, isCot);
-
-        return charges;
-    }
-
-    // # ===================================================
-    // # PUBLIC Workflow Listener Handler
-    // # ===================================================
-    public void handleApproval(RequestHeader header, WorkflowTaskDTO workflowTask) {
-        TransactionRecordGroupDTO transactionRecordGroupDTO = objectMapper.convertValue(workflowTask.getDetail(), TransactionRecordGroupDTO.class);
-        TDRolloverRequestDTO tdRolloverRequestDTO = objectMapper.convertValue(transactionRecordGroupDTO.getGroupDetail(), TDRolloverRequestDTO.class);
-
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
+                .orElseThrow(() -> new BaseServiceException(TimeDepositConstants.SPECIAL_RATE_TDO_NOT_FOUND,
+                        "Deal/Promo Code Not Found", "Deal/Promo Code Tidak Ditemukan"));
+        return StringUtils.defaultIfBlank(rate.getNikApproval(), approved.getApprovalUserId());
+    }
 }
```

## `src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCoreClient.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCoreClient.java b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCoreClient.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCoreClient.java
@@ -0,0 +1,113 @@
+package com.ocbc.ms.deposit.service.workflow;
+
+import com.ocbc.ms.core.bean.RequestHeader;
+import com.ocbc.ms.deposit.bc.factory.VelocityBCRequestFactory;
+import com.ocbc.ms.deposit.exception.BaseServiceException;
+import com.ocbcnisp.velocity.busconnect.common.beans.Response;
+import com.ocbcnisp.velocity.busconnect.common.constant.ApplicationConstants;
+import lombok.extern.slf4j.Slf4j;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.beans.factory.annotation.Value;
+import org.springframework.core.ParameterizedTypeReference;
+import org.springframework.http.MediaType;
+import org.springframework.http.client.JdkClientHttpRequestFactory;
+import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
+import org.springframework.stereotype.Component;
+import org.springframework.web.client.RestClient;
+
+import java.net.URI;
+import java.net.http.HttpClient;
+import java.time.Duration;
+import java.util.UUID;
+
+@Slf4j
+@Component
+class RolloverCoreClient {
+
+    private static final String TELLER_PATH = "/v1/internal/teller-resource";
+    private final String coreEndpoint;
+    private final String tellerEndpoint;
+    private final RestClient restClient;
+
+    RolloverCoreClient(
+            @Value("${com.ocbc.ms.deposit.rollover.direct-core.base-url:}") String coreEndpoint,
+            @Value("${com.ocbc.ms.endpoint.ms-reference-data-command-corp:}") String tellerEndpoint) {
+        this.coreEndpoint = coreEndpoint;
+        this.tellerEndpoint = tellerEndpoint;
+        var transport = HttpClient.newBuilder()
+                .connectTimeout(Duration.ofSeconds(5))
+                .followRedirects(HttpClient.Redirect.NEVER)
+                .build();
+        var factory = new JdkClientHttpRequestFactory(transport);
+        factory.setReadTimeout(Duration.ofSeconds(30));
+        this.restClient = RestClient.builder()
+                .requestFactory(factory)
+                .messageConverters(converters -> {
+                    converters.clear();
+                    converters.add(new MappingJackson2HttpMessageConverter());
+                })
+                .defaultStatusHandler(status -> !status.is2xxSuccessful(), (request, response) -> {
+                    throw new IllegalStateException("Rollover downstream HTTP status " + response.getStatusCode());
+                })
+                .build();
+    }
+
+    String acquireTeller() {
+        AcquireResponse response = post(endpoint(tellerEndpoint, TELLER_PATH + "/acquire"),
+                new AcquireRequest("tibco", 0), new ParameterizedTypeReference<AcquireResponse>() {});
+        String teller = response == null ? null : StringUtils.trimToNull(response.tellerId());
+        if (response == null || !Boolean.TRUE.equals(response.available())
+                || teller == null || "0000000".equals(teller)) {
+            throw new IllegalStateException("No teller ID available for rollover");
+        }
+        return teller;
+    }
+
+    void releaseTeller(String teller) {
+        try {
+            ReleaseResponse response = post(endpoint(tellerEndpoint, TELLER_PATH + "/release"),
+                    new ReleaseRequest(teller), new ParameterizedTypeReference<ReleaseResponse>() {});
+            if (response == null || !Boolean.TRUE.equals(response.released())) {
+                log.warn("Teller resource service did not confirm rollover lease release");
+            }
+        } catch (RuntimeException exception) {
+            log.error("Rollover teller release failed ({})", exception.getClass().getSimpleName());
+        }
+    }
+
+    <T> T postCore(RequestHeader header, String teller, String path, Object payload,
+               ParameterizedTypeReference<Response<T>> responseType) {
+        String transactionId = UUID.randomUUID().toString();
+        var request = VelocityBCRequestFactory.create(
+                header.getSessionId(), StringUtils.defaultIfBlank(header.getCorrelationId(), transactionId),
+                "IB", ApplicationConstants.APP_SUBSYSTEM_WEBSERVICE, teller, payload);
+        request.getRequestHeader().setTransactionId(transactionId);
+        Response<T> response = post(endpoint(coreEndpoint, path), request, responseType);
+        String code = response == null ? null : response.getResponseCode();
+        if (response == null || !ApplicationConstants.APP_RESPONS_CD_SUCCESS.equals(code) || response.getData() == null) {
+            throw new BaseServiceException(StringUtils.defaultIfBlank(code, "500"),
+                    "Core rollover operation failed: " + path, null);
+        }
+        return response.getData();
+    }
+
+    private static URI endpoint(String baseUrl, String path) {
+        if (StringUtils.isBlank(baseUrl)) {
+            throw new IllegalStateException("Missing endpoint for rollover operation " + path);
+        }
+        return URI.create(StringUtils.removeEnd(baseUrl.trim(), "/") + path);
+    }
+
+    private <T> T post(URI uri, Object request, ParameterizedTypeReference<T> responseType) {
+        return restClient.post().uri(uri)
+                .contentType(MediaType.APPLICATION_JSON)
+                .accept(MediaType.APPLICATION_JSON)
+                .body(request)
+                .retrieve().body(responseType);
+    }
+
+    private record AcquireRequest(String tellerGroup, int onfxBit) {}
+    private record AcquireResponse(Boolean available, String tellerId) {}
+    private record ReleaseRequest(String tellerId) {}
+    private record ReleaseResponse(Boolean released) {}
+}
```

## `src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCorePayloads.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCorePayloads.java b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCorePayloads.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverCorePayloads.java
@@ -0,0 +1,117 @@
+package com.ocbc.ms.deposit.service.workflow;
+
+import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
+import com.ocbcnisp.velocity.busconnect.common.beans.BaseAccount;
+import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainChangeCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.FileMaintainSpecialRateCoreRequest;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositAccountDetailCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.InquiryTimeDepositCoreData;
+import com.ocbcnisp.velocity.busconnect.common.beans.MasterRateCoreResponse;
+import com.ocbcnisp.velocity.busconnect.common.beans.NewAccountMaintainChangeCoreRequest;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.beans.BeanWrapper;
+import org.springframework.beans.PropertyAccessorFactory;
+
+import java.beans.PropertyDescriptor;
+import java.math.BigDecimal;
+import java.math.RoundingMode;
+import java.util.HashMap;
+import java.util.Locale;
+import java.util.Map;
+
+final class RolloverCorePayloads {
+
+    private RolloverCorePayloads() {}
+
+    record Relation(String accountNo, String accountType, String branch, String currency) {}
+
+    static <T> T maintenance(T target, BaseAccount account, String currency, InquiryTimeDepositCoreData inquiry,
+                             InquiryTimeDepositAccountDetailCoreData detail, RolloverType renewal, Relation relation) {
+        Map<String, Object> source = properties(detail);
+        source.putAll(properties(inquiry));
+        source.put("cifno", inquiry.getCifNo());
+        source.put("cifnumber", inquiry.getCifNo());
+        source.put("lokasii", source.get("lokasi"));
+        // 03607 spells collectedBalance differently. Prefer the corresponding 03602 field.
+        source.putIfAbsent("collectedbalance", source.get("collectebbalance"));
+
+        BeanWrapper request = PropertyAccessorFactory.forBeanPropertyAccess(target);
+        copy(source, request);
+        request.setPropertyValue("accountNo", account.getAccountNo());
+        request.setPropertyValue("accountType", account.getAccountType());
+        request.setPropertyValue("currencyType", currency);
+        request.setPropertyValue("autorenewalCode", renewal.name());
+        request.setPropertyValue("interestDisposition", renewal.getInterestDisposition());
+        request.setPropertyValue("secAccountNumber", relation.accountNo());
+        request.setPropertyValue("secAcType", relation.accountType());
+        request.setPropertyValue("secAcBranchNo", relation.branch());
+        request.setPropertyValue("secAcCurrency", relation.currency());
+
+        if (target instanceof FileMaintainChangeCoreData existing) {
+            // The legacy 03807 caller converts the inquiry variance to percentage units.
+            String variance = StringUtils.defaultIfBlank(existing.getRateVariance(), "0");
+            existing.setRateVariance(new BigDecimal(variance.trim()).movePointRight(2).toPlainString());
+        } else if (target instanceof NewAccountMaintainChangeCoreRequest) {
+            request.setPropertyValue("workstationId", "");
+            request.setPropertyValue("batchNumber", "");
+            request.setPropertyValue("overridesTaken", "");
+        }
+        return target;
+    }
+
+    static FileMaintainSpecialRateCoreRequest rate(BaseAccount account, String currency,
+            InquiryTimeDepositAccountDetailCoreData detail, MasterRateCoreResponse rates,
+            BigDecimal variance, String varianceCode, String approvalUserId) {
+        var request = new FileMaintainSpecialRateCoreRequest();
+        copy(properties(detail), PropertyAccessorFactory.forBeanPropertyAccess(request));
+        request.setAccountNo(account.getAccountNo());
+        request.setAccountType(account.getAccountType());
+        request.setCurrencyType(currency);
+        request.setInterestRate(rate(rates.getCurrentRate()));
+        request.setRateFloor(rate(rates.getMinimumRate()));
+        request.setRateCeiling(rate(rates.getMaximumRate()));
+        request.setRateVariance(variance == null ? null : variance.movePointRight(2).setScale(2, RoundingMode.HALF_UP));
+        request.setRateVarianceCode(StringUtils.defaultString(varianceCode));
+        request.setNikApproval(StringUtils.defaultString(approvalUserId));
+        request.setCustomerNumber002("");
+        request.setCustomerNumber003("");
+        request.setCustomerNumber004("");
+        request.setCustomerNumber005("");
+        return request;
+    }
+
+    private static BigDecimal rate(Object value) {
+        if (value == null) {
+            throw new IllegalStateException("Master rate response is incomplete");
+        }
+        return new BigDecimal(value.toString().trim()).setScale(4, RoundingMode.HALF_UP);
+    }
+
+    private static Map<String, Object> properties(Object bean) {
+        BeanWrapper source = PropertyAccessorFactory.forBeanPropertyAccess(bean);
+        Map<String, Object> values = new HashMap<>();
+        for (PropertyDescriptor property : source.getPropertyDescriptors()) {
+            String name = property.getName();
+            if (!"class".equals(name) && property.getReadMethod() != null) {
+                Object value = source.getPropertyValue(name);
+                if (value != null) {
+                    values.put(key(name), value);
+                }
+            }
+        }
+        return values;
+    }
+
+    private static void copy(Map<String, Object> source, BeanWrapper target) {
+        for (PropertyDescriptor property : target.getPropertyDescriptors()) {
+            Object value = source.get(key(property.getName()));
+            if (value != null && property.getWriteMethod() != null) {
+                target.setPropertyValue(property.getName(), value);
+            }
+        }
+    }
+
+    private static String key(String property) {
+        return property.replace("_", "").toLowerCase(Locale.ROOT);
+    }
+}
```

## `src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverMaintenanceStore.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverMaintenanceStore.java b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverMaintenanceStore.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/service/workflow/RolloverMaintenanceStore.java
@@ -0,0 +1,57 @@
+package com.ocbc.ms.deposit.service.workflow;
+
+import com.ocbc.ms.deposit.model.enums.DepositApprovalStatus;
+import com.ocbc.ms.deposit.model.request.TDRolloverRequestDTO;
+import lombok.RequiredArgsConstructor;
+import org.springframework.jdbc.core.JdbcTemplate;
+import org.springframework.stereotype.Repository;
+
+import java.util.List;
+import java.util.UUID;
+
+@Repository
+@RequiredArgsConstructor
+class RolloverMaintenanceStore {
+
+    private final JdbcTemplate jdbc;
+
+    UUID lockOpening(String account, String currency, String organization) {
+        List<UUID> openings = jdbc.queryForList("""
+                select id from t_deposit_opening
+                where td_acct_no = ? and debit_acct_ccy = ? and org_id = ? and approval_status = ?
+                for update
+                """, UUID.class, account, currency, organization, DepositApprovalStatus.COMPLETED.name());
+        if (openings.size() != 1) {
+            throw new IllegalStateException("Expected one completed opening record for rollover");
+        }
+        return openings.getFirst();
+    }
+
+    boolean isCompleted(UUID groupId) {
+        return Boolean.TRUE.equals(jdbc.queryForObject("""
+                select exists (select 1 from t_deposit_rollover_audit where group_id = ?)
+                """, Boolean.class, groupId));
+    }
+
+    void complete(UUID openingId, UUID groupId, TDRolloverRequestDTO approved,
+                  RolloverCorePayloads.Relation relation) {
+        int updated = jdbc.update("""
+                update t_deposit_opening
+                set rollover_type = ?, updated_at = current_timestamp, version = version + 1
+                where id = ?
+                """, approved.getNewRolloverType().name(), openingId);
+        if (updated != 1) {
+            throw new IllegalStateException("Rollover opening record could not be updated");
+        }
+        jdbc.update("""
+                insert into t_deposit_rollover_audit (
+                    group_id, completed_at, org_id, bank_ref, customer_ref, deposit_account_no,
+                    deposit_account_type, deposit_currency, relation_account_no, relation_account_type,
+                    relation_branch, relation_currency, old_renewal_code, new_renewal_code
+                ) values (?, current_timestamp, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
+                """, groupId, approved.getOrgId().trim(), approved.getBankRef(), approved.getCustomerReferenceNo(),
+                approved.getDebitAcctNo().trim(), "T", approved.getDebitAcctCcy().trim(), relation.accountNo(),
+                relation.accountType(), relation.branch(), relation.currency(), approved.getRolloverType().name(),
+                approved.getNewRolloverType().name());
+    }
+}
```

## `docs/deposit-rollover-direct-core-migration.md`

```diff
diff --git a/docs/deposit-rollover-direct-core-migration.md b/docs/deposit-rollover-direct-core-migration.md
--- a/docs/deposit-rollover-direct-core-migration.md
+++ b/docs/deposit-rollover-direct-core-migration.md
@@ -1,38 +1,32 @@
-# Rollover langsung ke Core Time Deposit
+# Eksekusi rollover langsung ke Core Time Deposit
 
-Inquiry dan submit memvalidasi entitlement rekening deposito. Saat snapshot lokal belum tersedia, fallback mengambil detail langsung dari `03607` setelah validasi entitlement, lalu melengkapi data produk melalui resolver existing. Persiapan approval tetap memakai data approval, termasuk promo dan biaya, dari workflow.
-
-Submit dan transit memeriksa kepemilikan grup terhadap organisasi pada request. Submit ulang mencocokkan rekening dan instruksi dengan data grup yang tersimpan. Mode single access hanya berlaku jika aksi tersebut diberikan pada item entitlement rekening deposito yang dipilih. Edit menolak instruksi baru yang sama dengan instruksi awal atau pilihan yang sudah tersimpan.
+Alur ini mulai setelah listener rollover menerima event Kafka `APPROVED`. Payload approval menyediakan organisasi, rekening deposito, mata uang, dan tipe rollover lama serta baru. ID transaction group dipakai untuk deduplikasi. Alur maker, checker, dan penerimaan event mengikuti implementasi yang sudah ada.
 
 ## Approval dan penyimpanan
 
-1. Ambil transaction lock per rekening PostgreSQL dan cek UUID grup di `t_deposit_rollover_audit`.
-2. Ambil teller dari repository yang sudah dimiliki aplikasi. `03607` dan `03602` harus mengembalikan mata uang serta kode renewal sesuai approval sebelum mutasi. Ambil rekening relasi dari `02520`. Pilih satu rekening relasi unik dengan currency deposito yang cocok dan sequence nol. Gunakan nomor rekening sekunder yang diberikan core.
-3. Susun payload maintenance dari snapshot deposito `03607` dan `03602`. `03602` memasok data seperti `additionalName1` dan `customerNumber`, sedangkan data `03607` yang tersedia diprioritaskan. CIF berasal dari `03607`. Instruksi renewal, interest disposition, dan rekening relasi ditetapkan eksplisit. Alur ini tidak memanggil `01605` atau layanan profil nasabah.
-4. Untuk kode lama A atau Y, cari rate number dari database aplikasi, panggil `00650`, kirim `03803`, lalu baca ulang `03607`. Jika kode lama N, maintenance rate tidak berlaku dan alur langsung melanjutkan perubahan rollover.
-5. Kirim `03806` untuk status deposito `4` atau `03807` untuk status lain. Baca kembali `03607` untuk memastikan instruksi baru diterapkan.
-6. Catat audit dengan UUID grup sebagai primary key dan perbarui snapshot `t_deposit_opening` yang cocok dengan organisasi serta mata uang. Lepaskan teller. Listener mengakui event setelah transaksi lokal selesai. Error runtime diteruskan ke Kafka container.
+1. Validasi data approval dan organisasi pada transaction group. Lewati grup yang sudah selesai. Kunci satu baris `t_deposit_opening` berstatus `COMPLETED` berdasarkan nomor deposito, mata uang, dan organisasi. Jika jumlah baris berbeda dari satu, hentikan sebelum mengirim mutasi ke Core.
+2. Acquire teller grup `tibco` dengan `onfxBit=0` dari Reference Data Command, memakai pola acquire/release yang sama dengan download advice. Rollover memakai converter JSON sendiri dan melepas teller di blok `finally`.
+3. Panggil `03607` dan `03602` untuk mencocokkan mata uang dan renewal code lama. Ambil satu rekening relasi unik dengan mata uang yang cocok dan sequence nol dari `02520`. Gunakan nomor rekening sekunder dari Core.
+4. Jika kode lama A atau Y, cari rate number dari database aplikasi, ambil rate dari `00650`, lalu kirim `03803` dengan variance dan NIK approval yang berlaku. Baca ulang `03607` dan `03602` untuk menyusun payload dari data terbaru. Kode lama N langsung lanjut ke maintenance rollover.
+5. Kirim `03806` untuk status deposito `4` atau `03807` untuk status lain. Baca ulang `03607` untuk memastikan renewal code dan interest disposition yang disetujui sudah berlaku.
+6. Perbarui `rollover_type`, `updated_at`, dan `version` pada baris opening yang dikunci. Catat audit memakai ID grup dalam transaksi database yang sama. Flyway ID `V4.7` menyediakan tabel audit.
 
-Flyway ID `V4.7` membuat `t_deposit_rollover_audit` di schema aplikasi. Rekening relasi dibaca dari core sehingga alur ini tidak memerlukan opening log atau audit di schema legacy. Lookup rate number dan alokasi teller memakai repository dan Flyway ID yang sudah ada. Keduanya membutuhkan data master pada database aplikasi. [Flyway audit](../src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql) · [Diagram Mermaid](deposit-rollover-direct-core.mmd)
+Core dan database aplikasi memiliki transaksi terpisah. Jika Core sudah berubah tetapi audit belum tercatat, eksekusi berikutnya berhenti pada validasi kode lama. Kondisi itu memerlukan rekonsiliasi. Callback Kafka tetap mengikuti penanganan error listener yang sudah ada.
 
-Transaksi core dan transaksi database bersifat terpisah. Timeout setelah core melakukan perubahan atau kegagalan sebelum commit audit dapat meninggalkan perubahan di core tanpa audit. Redelivery menghentikan eksekusi jika instruksi lama berbeda dan audit belum tercatat.
+## Endpoint
 
-## Konfigurasi endpoint dan deployment
+Profil ID local, SIT, dan UAT menetapkan `com.ocbc.ms.deposit.rollover.direct-core.base-url` di `config/id/<profil>/application.properties`. Variabel `ROLLOVER_CORE_BASE_URL` dapat mengisi URL deployment, termasuk prefix path jika ada. Default local adalah `http://127.0.0.1:8082`. Default SIT dan UAT adalah `http://core-timedeposit:8080` dan bergantung pada resolusi DNS dari namespace aplikasi. Teller memakai properti `com.ocbc.ms.endpoint.ms-reference-data-command-corp` yang sudah tersedia.
 
-Profil ID Local, SIT, dan UAT menetapkan tujuh URL penuh di `com.ocbc.ms.deposit.rollover.directCore.<kode>.uri`.
-
-| Kode | Path pada Core Time Deposit |
+| Kode | Path Core Time Deposit |
 | --- | --- |
-| `3607` | `/account/inquiry/03607` |
-| `3602` | `/account/detail/inquiry/03602` |
+| `03607` | `/account/inquiry/03607` |
+| `03602` | `/account/detail/inquiry/03602` |
 | `02520` | `/relation/inquiry/02520` |
 | `00650` | `/masterrate/inquiry/00650` |
-| `3803` | `/file/maintain/specialrate/03803` |
-| `3806` | `/account/new/maintain/03806` |
-| `3807` | `/file/maintain/change/03807` |
+| `03803` | `/file/maintain/specialrate/03803` |
+| `03806` | `/account/new/maintain/03806` |
+| `03807` | `/file/maintain/change/03807` |
 
-Local memakai `http://127.0.0.1:8082`. SIT dan UAT memakai `http://core-timedeposit:8080` dengan asumsi nama tersebut dapat di-resolve dari namespace aplikasi. [Controller core](../../core-timedeposit/src/main/java/com/ocbcnisp/velocity/busconnect/core/timedeposit/controller/CoreTimeDepositController.java)
+Verifikasi dilakukan secara statis terhadap controller Core, data dari inquiry, wiring callback, dan skema database. Konektivitas deployment, respons Core aktual, dan eksekusi database belum diverifikasi.
 
-## Verifikasi
-
-DDL audit, advisory lock, dan deduplikasi UUID diuji pada PostgreSQL lokal. Maven offline terhenti pada resolusi beberapa dependensi, termasuk `commonlib:3.0.1-u1`. Verifikasi SIT mencakup payload `03806` dan `03807` untuk status masing-masing, format nomor dan sequence relasi `02520`, skala rate setelah `03803`, keenam transisi kode renewal, dan baca ulang `03607`. [HTML review](review/deposit-rollover-direct-core-diff.html) · [Unified diff](review/deposit-rollover-direct-core.diff)
+[Controller Core](../../core-timedeposit/src/main/java/com/ocbcnisp/velocity/busconnect/core/timedeposit/controller/CoreTimeDepositController.java) · [Flyway audit](../src/main/resources/db/migration/id/V4.7__create_time_deposit_rollover_audit.sql)
```

## `config/id/local/application.properties`

```diff
diff --git a/config/id/local/application.properties b/config/id/local/application.properties
--- a/config/id/local/application.properties
+++ b/config/id/local/application.properties
@@ -670,0 +671 @@
+com.ocbc.ms.deposit.rollover.direct-core.base-url=${ROLLOVER_CORE_BASE_URL:http://127.0.0.1:8082}
```

## `config/id/sit/application.properties`

```diff
diff --git a/config/id/sit/application.properties b/config/id/sit/application.properties
--- a/config/id/sit/application.properties
+++ b/config/id/sit/application.properties
@@ -668,0 +669 @@
+com.ocbc.ms.deposit.rollover.direct-core.base-url=${ROLLOVER_CORE_BASE_URL:http://core-timedeposit:8080}
```

## `config/id/uat/application.properties`

```diff
diff --git a/config/id/uat/application.properties b/config/id/uat/application.properties
--- a/config/id/uat/application.properties
+++ b/config/id/uat/application.properties
@@ -640,0 +641 @@
+com.ocbc.ms.deposit.rollover.direct-core.base-url=${ROLLOVER_CORE_BASE_URL:http://core-timedeposit:8080}
```
