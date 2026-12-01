package com.ocbc.ms.deposit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocbc.ms.core.bean.RequestHeader;
import com.ocbc.ms.core.exception.GenericBadException;
import com.ocbc.ms.deposit.bc.factory.VelocityBCRequestFactory;
import com.ocbc.ms.deposit.bc.model.dto.VelocityBCResponse;
import com.ocbc.ms.deposit.client.*;
import com.ocbc.ms.deposit.constant.AppConstant;
import com.ocbc.ms.deposit.constant.HeaderConstants;
import com.ocbc.ms.deposit.client.TellerResourceClient;
import com.ocbc.ms.deposit.constant.TimeDepositConstants;
import com.ocbc.ms.deposit.exception.TDValidationException;
import com.ocbc.ms.deposit.model.dto.*;
import com.ocbc.ms.deposit.model.enums.*;
import com.ocbc.ms.deposit.model.enums.specialrate.TenorTypeOption;
import com.ocbc.ms.deposit.model.request.CoreTimeDepositAccountInquiryRequest;
import com.ocbc.ms.deposit.model.response.AccountInquiryListResponse;
import com.ocbc.ms.deposit.model.response.CoreTimeDepositAccountInquiryResponse;
import com.ocbc.ms.deposit.util.Constants;
import com.ocbc.ms.lib.alerts.core.service.cfoflow.utils.ValidateUtils;
import com.ocbc.ms.lib.audit.model.dto.AuditLogDTO;
import com.ocbc.ms.lib.bei.model.dto.OutputDTO;
import com.ocbc.ms.lib.its.core.service.query.TransactionRecordGroupQueryService;
import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.ocbc.ms.deposit.exception.TDValidationException.ErrorCode.TRANSACTION_RECORD_GROUP_NOT_FOUND;

@Service
@Slf4j
@RequiredArgsConstructor
public class TimeDepositDownloadAdviceService {

    private final TellerResourceClient tellerResourceClient;

    private static final String P_USER_ID = "P_USER_ID";
    private static final String P_COUNTRY = "P_COUNTRY";
    private static final String P_PRINTED_BY = "P_PRINTED_BY";
    private static final String P_SUBSCRIBER_ID = "P_SUBSCRIBER_ID";
    private static final String P_SUBSCRIBER_NAME = "P_SUBSCRIBER_NAME";
    private static final String P_PROCESS_ID = "P_PROCESS_ID";
    private static final String P_USER_CD = "P_USER_CD";

    private final TransactionRecordGroupQueryService transactionRecordGroupQueryService;
    private final BCTimeDepositAdviceClient bcTimeDepositAdviceClient;
    private final BCAccountDetailClient bcAccountDetailClient;
    private final ReportClient reportClient;
    private final ObjectMapper objectMapper;
    private final AuditLogClient auditLogClient;

    public DownloadRespDto generateReportFile(HttpServletRequest servletRequest, UUID trxRecordGroupId) {

        RequestHeader requestHeader = (RequestHeader) servletRequest.getAttribute(RequestHeader.HEADERS);
        TransactionRecordGroupDTO transactionRecordGroupDTO = loadExistingGroup(trxRecordGroupId.toString());
        DownloadRespDto downloadRespDto = new DownloadRespDto();

        ValidateUtils.validateOrgTransaction(transactionRecordGroupDTO, requestHeader);

        if (transactionRecordGroupDTO.getGroupDetail() == null) {
            throw new GenericBadException(TimeDepositErrorCode.TRANSACTION_RECORD_GROUP_DETAIL_NOT_FOUND);
        }

        TimeDepositOpeningDTO timeDepositOpeningDTO = objectMapper.convertValue(
                transactionRecordGroupDTO.getGroupDetail(),
                TimeDepositOpeningDTO.class
        );

        if (timeDepositOpeningDTO == null) {
            throw new GenericBadException(TimeDepositErrorCode.GROUP_DETAIL_TO_TDO_FAIL);
        }
        log.info("TDO DATA = {}", timeDepositOpeningDTO);

        List<AuditLogDTO> auditLogByTrxGroup = auditLogClient.getAuditLogsByTransactionGroupId(transactionRecordGroupDTO.getTransactionRecordGroupId(), requestHeader);
        log.info("[generateReportFile] audit log: {}", auditLogByTrxGroup);

        String lang = Objects.requireNonNull(requestHeader.getHttpHeaders().get(HeaderConstants.X_LANGUAGE)).getFirst().toUpperCase().split("_")[0];

        TimeDepositAdviceDto data = populateData(timeDepositOpeningDTO, auditLogByTrxGroup, requestHeader);

        GenericReportRequestDTO<TimeDepositAdviceDto> request =
                GenericReportRequestDTO.<TimeDepositAdviceDto>builder()
                        .id(UUID.randomUUID())
                        .templateKey(TimeDepositConstants.TDO_ADVICE_TEMPLATE_KEY)
                        .data(data)
                        .lang(lang)
                        .parameters(getBaseParam(requestHeader))
                        .build();

        OutputDTO<byte[]> outputDTO = reportClient.retrieveByteReport(requestHeader, request);

        // set report result
        downloadRespDto.setBase64Binary(
                Base64.getEncoder().encodeToString(outputDTO.getResult())
        );
        downloadRespDto.setFilename(generateFilename(requestHeader) + "." + TimeDepositConstants.REPORT_FORMAT_PDF);

        return downloadRespDto;

    }

    private TransactionRecordGroupDTO loadExistingGroup(String transactionRecordGroupId) {
        UUID groupId = UUID.fromString(transactionRecordGroupId);
        TransactionRecordGroupDTO group = transactionRecordGroupQueryService.findById(groupId);
        if (group == null) {
            throw new TDValidationException(TRANSACTION_RECORD_GROUP_NOT_FOUND);
        }
        return group;
    }

    private TimeDepositAdviceDto populateData(
            TimeDepositOpeningDTO timeDepositOpeningDTO,
            List<AuditLogDTO> auditLogDTOList,
            RequestHeader requestHeader) {

        TimeDepositAdviceDto timeDepositAdviceDto;

        if (DepositApprovalStatus.COMPLETED.equals(timeDepositOpeningDTO.getApprovalStatus()) && StringUtils.isNotBlank(timeDepositOpeningDTO.getTdAcctNo())){
            timeDepositAdviceDto = getTimeDepositSummary(timeDepositOpeningDTO, requestHeader);
            timeDepositAdviceDto.setAuditLogDTOList(auditLogDTOList);
            timeDepositAdviceDto.setFromStatuses(true);
        } else {

            String tellerId = tellerResourceClient.acquireTeller(0)
                    .orElseThrow(() -> new IllegalStateException("No teller ID available"));

            CoreTimeDepositAccountInquiryResponse coreTimeDepositAccountInquiryResponse;

            try {
                CoreTimeDepositAccountInquiryRequest requestToBc= CoreTimeDepositAccountInquiryRequest.builder().accountNoComp(timeDepositOpeningDTO.getDebitAcctNo()).accountType(AccountType.valueOf(timeDepositOpeningDTO.getDebitAcctType()).getOtsAccountType()).build();
                coreTimeDepositAccountInquiryResponse =  bcAccountDetailClient.getCoreDepositAccountInquiry(requestToBc, tellerId, requestHeader);
            } finally {
                tellerResourceClient.releaseTeller(tellerId);
            }


            if (ObjectUtils.isEmpty(coreTimeDepositAccountInquiryResponse))
                throw new GenericBadException(TimeDepositErrorCode.EXTERNAL_API_DATA_IS_NULL);

            timeDepositAdviceDto = TimeDepositAdviceDto.builder()
                    .shortName(coreTimeDepositAccountInquiryResponse.getShortName())
                    .fullName(coreTimeDepositAccountInquiryResponse.getFullName())
                    .address1(coreTimeDepositAccountInquiryResponse.getCifAddress1())
                    .address2(coreTimeDepositAccountInquiryResponse.getCifAddress2())
                    .address3(coreTimeDepositAccountInquiryResponse.getCifAddress3())
                    .address4(coreTimeDepositAccountInquiryResponse.getCifAddress4())
                    .currencyType(timeDepositOpeningDTO.getSubsCcy())
                    .principalAmount(timeDepositOpeningDTO.getSubsAmount())
                    .interestRate(timeDepositOpeningDTO.getIntRate())
                    .term(timeDepositOpeningDTO.getTenor())
                    .termCode(TenorTypeOption.mapTenorType(timeDepositOpeningDTO.getTenorType().toString()))
                    .effectiveDate(timeDepositOpeningDTO.getValueDate())
                    .maturityDate(
                            timeDepositOpeningDTO.getMaturityDate() != null
                                    ? timeDepositOpeningDTO.getMaturityDate().toLocalDate()
                                    : null
                    )
                    .dateIssued(timeDepositOpeningDTO.getValueDate())
                    .autoRenewal(timeDepositOpeningDTO.getRolloverType())
                    .auditLogDTOList(auditLogDTOList)
                    .fromStatuses(true)
                    .build();
        }

        return timeDepositAdviceDto;
    }

    public TimeDepositAdviceDto getTimeDepositSummary(TimeDepositOpeningDTO timeDepositOpeningDTO, RequestHeader requestHeader) {
        TimeDepositAdviceDto result = new TimeDepositAdviceDto();

        // setup payload
        AccountListRequestDto requestDto = AccountListRequestDto.builder()
                .accountNo(timeDepositOpeningDTO.getTdAcctNo())
                .accountType(Constants.TD_ACCOUNT_TYPE)
                .build();

        // create request
        var requestClient = VelocityBCRequestFactory.create(requestHeader, Constants.VELOCITY, requestDto);
        log.info("requestClient {}: {}", ClientServiceName.VELOCITYBC_TIMEDEPOSIT_ADVICE.getValue(), requestClient);

        // get advice account
        VelocityBCResponse<TimeDepositAdviceDto> responseClient = bcTimeDepositAdviceClient.retrieveTimeDepositAdvice(requestClient, requestHeader);
        log.info("responseClient {}: {}", ClientServiceName.VELOCITYBC_TIMEDEPOSIT_ADVICE.getValue(), responseClient);

        if (responseClient.getData() != null) {
            result = responseClient.getData();
        } else {
            log.info("Time Deposit Advice Data Not Found.");
        }
        return result;
    }

    private String generateFilename(RequestHeader requestHeader) {
        Map<String, Object> jwtCustomMap = requestHeader.getJwtCustom();
        return TimeDepositConstants.REPORT_FILE_NAME + "_"
                + jwtCustomMap.get(CustomJsonField.ORG_NAME.getFieldName()) + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern(AppConstant.PATTERN_DATE_TIME_YYYYMMDD));
    }

    private Map<String, String> getBaseParam(RequestHeader requestHeader) {

        Map<String, String> parameters = new HashMap<>();

        parameters.put(P_USER_ID, getUserId(requestHeader));
        parameters.put(P_COUNTRY, requestHeader.getSourceCountry());
        parameters.put(P_PRINTED_BY, requestHeader.getJwtCustom().get(HeaderConstants.USER_NAME).toString());
        parameters.put(P_SUBSCRIBER_ID, requestHeader.getOrgId());
        parameters.put(P_SUBSCRIBER_NAME, requestHeader.getJwtCustom().get(HeaderConstants.ORG_NAME).toString());
        parameters.put(P_PROCESS_ID,"");
        parameters.put(P_USER_CD, requestHeader.getLoginId());

        return parameters;
    }

    private String getUserId(RequestHeader requestHeader) {
        String origin = Optional.ofNullable(requestHeader.getJwtCustom())
                .map(jwtClaims -> (String) jwtClaims.get("origin"))
                .orElse(null);
        log.info("Origin: {}", origin);

        if ("MS".equals(origin)) {
            log.info("JWT Sub from getUserIdBasedOnOrigin {}", requestHeader.getJwtSub());

            return Optional.ofNullable(requestHeader.getJwtSub())
                    .map(sub -> sub.replace("-", "").toUpperCase())
                    .orElse("");
        }
        log.info("Access code from getUserIdBasedOnOrigin {}", requestHeader.getAccessCode());

        return requestHeader.getAccessCode();
    }
}
