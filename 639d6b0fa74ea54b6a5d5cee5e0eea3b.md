# Diff Preview

## Diff

```diff
diff --git a/config/db/migration/id/Down/V1.79__bill_merchant_va_categories.sql b/config/db/migration/id/Down/V1.79__bill_merchant_va_categories.sql
new file mode 100644
--- /dev/null
+++ b/config/db/migration/id/Down/V1.79__bill_merchant_va_categories.sql
@@ -0,0 +1,3 @@
+ALTER TABLE bill_payment_corp_id.t_bill_merchant
+    DROP COLUMN IF EXISTS category_id,
+    DROP COLUMN IF EXISTS category_en;
diff --git a/docs/id/regular-va-history-seed.sql b/docs/id/regular-va-history-seed.sql
--- a/docs/id/regular-va-history-seed.sql
+++ b/docs/id/regular-va-history-seed.sql
@@ -1,7 +1,7 @@
 -- PostgreSQL, local development only. Execute this entire statement once.
 WITH settings AS (
     SELECT 'MACAN_NUSANTARA' AS org_id, '010900001900' AS account_no,
-           '28' AS merchant_no, CAST(statement_timestamp() AT TIME ZONE 'Asia/Jakarta' AS date) AS today
+           '28' AS merchant_no, CAST(now() AT TIME ZONE 'Asia/Jakarta' AS date) AS today
 ), samples(n, days_ago, remark, trx_label, remark3) AS (
     VALUES (1, 7, '2161 008', '14 - Transfer Masuk', ''),
            (2, 1, '0385 008', '14 - Transfer Masuk', ''),
@@ -37,7 +37,7 @@
          item_no, created_by, dt_created, version, prod_cd, remark, details)
     SELECT p.payment_master_id, CAST(md5(s.bank_ref || '-detail') AS uuid),
            s.merchant_no, 'VA8888248810110217', 12345, 'IDR', 1, 'VA_REPORT_DEMO',
-           statement_timestamp() AT TIME ZONE 'Asia/Jakarta', 0, 'BP', s.remark,
+           now() AT TIME ZONE 'Asia/Jakarta', 0, 'BP', s.remark,
            CAST(json_build_object('channel', 'ATM TRANSACTION', 'memberName', 'Jokul Cacd',
                 'transactionType', s.trx_label, 'remark2', 'VA 8888248810110217',
                 'remark3', s.remark3) AS text)
diff --git a/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaExportDataService.java b/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaExportDataService.java
--- a/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaExportDataService.java
+++ b/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaExportDataService.java
@@ -26,10 +26,6 @@
     private final RegularVaPaymentRepository payments;
     private final ObjectMapper mapper;
 
-    // Temporary VA Setup mapping for the generic VA merchant.
-    private static final String DEMO_CODE = "1234";
-    private static final String DEMO_MERCHANT = "28";
-
     private List<String> permittedAccounts(RequestHeader header, String accountNo) {
         if (header == null || header.getOrgId() == null || header.getOrgId().isBlank()) {
             throw new ResponseStatusException(HttpStatus.FORBIDDEN);
@@ -50,9 +46,8 @@
         var accounts = permittedAccounts(header, null);
         LocalDate today = LocalDate.now(ZONE);
         return payments.findBillers(header.getOrgId(), accounts,
-                        today.minusYears(1).atStartOfDay(ZONE).toOffsetDateTime(),
-                        today.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime()).stream()
-                .map(code -> DEMO_MERCHANT.equals(code) ? DEMO_CODE : code).distinct().toList();
+                today.minusYears(1).atStartOfDay(ZONE).toOffsetDateTime(),
+                today.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
     }
 
     public List<Map<String, Object>> rows(RequestHeader header, LocalDate from, LocalDate to,
@@ -63,8 +58,7 @@
             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid report filters");
         }
         var accounts = permittedAccounts(header, accountNo == null || accountNo.isBlank() ? null : accountNo);
-        String merchant = DEMO_CODE.equals(billerCode) ? DEMO_MERCHANT : billerCode;
-        var rows = payments.findPayments(header.getOrgId(), accounts, merchant,
+        var rows = payments.findPayments(header.getOrgId(), accounts, billerCode,
                 from.atStartOfDay(ZONE).toOffsetDateTime(),
                 to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
         rows.forEach(this::extractDetails);
diff --git a/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java b/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java
--- a/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java
+++ b/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java
@@ -7,7 +7,6 @@
 import org.springframework.http.*;
 import org.springframework.stereotype.Service;
 import org.springframework.web.client.RestClientException;
-import org.springframework.web.client.RestClientResponseException;
 import org.springframework.web.client.RestTemplate;
 import org.springframework.web.server.ResponseStatusException;
 
@@ -85,9 +84,6 @@
                 throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
             }
             return response.getBody();
-        } catch (RestClientResponseException ex) {
-            throw new ResponseStatusException(ex.getStatusCode().is4xxClientError()
-                    ? ex.getStatusCode() : HttpStatus.BAD_GATEWAY);
         } catch (RestClientException ex) {
             throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
         }
```

## Copy-ready contents

### config/db/migration/id/Down/V1.79__bill_merchant_va_categories.sql

```sql
ALTER TABLE bill_payment_corp_id.t_bill_merchant
    DROP COLUMN IF EXISTS category_id,
    DROP COLUMN IF EXISTS category_en;
```

### docs/id/regular-va-history-seed.sql

```sql
-- PostgreSQL, local development only. Execute this entire statement once.
WITH settings AS (
    SELECT 'MACAN_NUSANTARA' AS org_id, '010900001900' AS account_no,
           '28' AS merchant_no, CAST(now() AT TIME ZONE 'Asia/Jakarta' AS date) AS today
), samples(n, days_ago, remark, trx_label, remark3) AS (
    VALUES (1, 7, '2161 008', '14 - Transfer Masuk', ''),
           (2, 1, '0385 008', '14 - Transfer Masuk', ''),
           (3, 1, '9135 010910177582 DEJON JACOBSON', '242 - Pemindahbukuan via ATM dr Tab', 'DEJON JACOBSON')
), seed AS (
    SELECT s.*, v.*,
           'VA-DEMO-' || md5(s.org_id || ':' || s.account_no || ':' || CAST(v.n AS text)) AS bank_ref,
           (s.today - v.days_ago + time '10:00') AT TIME ZONE 'Asia/Jakarta' AS effective_date
    FROM settings s CROSS JOIN samples v
    WHERE EXISTS (
        SELECT 1 FROM bill_payment_corp_id.t_bill_merchant m
        WHERE m.merchant_no = s.merchant_no
          AND (lower(trim(m.category_id)) = 'virtual account'
            OR lower(trim(m.category_en)) = 'virtual account')
    )
), payments AS (
    INSERT INTO bill_payment_corp_id.t_local_payment AS p
        (payment_master_id, product_code, debit_account_no, debit_account_ccy,
         payment_amount, payment_currency, business_status_id, bank_ref,
         effective_date, created_by, org_id, total_items)
    SELECT CAST(md5(s.bank_ref) AS uuid), 'BP', s.account_no, 'IDR',
           12345, 'IDR', 'COMPLETED', s.bank_ref, s.effective_date, 'VA_REPORT_DEMO', s.org_id, 1
    FROM seed s
    ORDER BY s.n
    ON CONFLICT (payment_master_id) DO UPDATE SET effective_date = EXCLUDED.effective_date
    WHERE p.created_by = 'VA_REPORT_DEMO' AND p.bank_ref = EXCLUDED.bank_ref
      AND p.org_id = EXCLUDED.org_id AND p.debit_account_no = EXCLUDED.debit_account_no
      AND p.product_code = 'BP'
    RETURNING payment_master_id, bank_ref
), items AS (
    INSERT INTO bill_payment_corp_id.t_detail_local_payment AS d
        (payment_master_id, payment_detail_id, bill_org_id, bill_id, amt, amt_ccy,
         item_no, created_by, dt_created, version, prod_cd, remark, details)
    SELECT p.payment_master_id, CAST(md5(s.bank_ref || '-detail') AS uuid),
           s.merchant_no, 'VA8888248810110217', 12345, 'IDR', 1, 'VA_REPORT_DEMO',
           now() AT TIME ZONE 'Asia/Jakarta', 0, 'BP', s.remark,
           CAST(json_build_object('channel', 'ATM TRANSACTION', 'memberName', 'Jokul Cacd',
                'transactionType', s.trx_label, 'remark2', 'VA 8888248810110217',
                'remark3', s.remark3) AS text)
    FROM payments p JOIN seed s ON s.bank_ref = p.bank_ref
    ORDER BY s.n
    ON CONFLICT (payment_detail_id) DO UPDATE
    SET remark = EXCLUDED.remark, details = EXCLUDED.details
    WHERE d.created_by = 'VA_REPORT_DEMO' AND d.payment_master_id = EXCLUDED.payment_master_id
      AND d.bill_org_id = EXCLUDED.bill_org_id AND d.prod_cd = 'BP'
    RETURNING payment_detail_id
)
SELECT (SELECT count(*) FROM seed) AS eligible_rows,
       (SELECT count(*) FROM payments) AS master_rows,
       (SELECT count(*) FROM items) AS detail_rows;```

### ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaExportDataService.java

```java
package com.ocbc.velocity.bill.payment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocbc.ms.billpayment.lib.service.corporate.EntitlementService;
import com.ocbc.ms.core.bean.RequestHeader;
import com.ocbc.velocity.bill.payment.repository.RegularVaPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RegularVaExportDataService {
    public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
    public static final String REPORT_CODE = "ADMRPTC010";

    private final EntitlementService entitlement;
    private final RegularVaPaymentRepository payments;
    private final ObjectMapper mapper;

    private List<String> permittedAccounts(RequestHeader header, String accountNo) {
        if (header == null || header.getOrgId() == null || header.getOrgId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        boolean canReport = entitlement.validateProduct(REPORT_CODE).getEntitlementItems().stream()
                .anyMatch(item -> item.getFunctions().contains(REPORT_CODE));
        if (!canReport) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        List<String> accounts = entitlement.validateProduct("BP").getEntitlementItems().stream()
                .filter(item -> item.getFunctions().contains("BP") && item.getAccounts() != null)
                .flatMap(item -> item.getAccounts().stream())
                .filter(account -> accountNo == null || accountNo.equals(account))
                .distinct().toList();
        if (accounts.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return accounts;
    }

    public List<String> billers(RequestHeader header) {
        var accounts = permittedAccounts(header, null);
        LocalDate today = LocalDate.now(ZONE);
        return payments.findBillers(header.getOrgId(), accounts,
                today.minusYears(1).atStartOfDay(ZONE).toOffsetDateTime(),
                today.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
    }

    public List<Map<String, Object>> rows(RequestHeader header, LocalDate from, LocalDate to,
                                          String billerCode, String accountNo) {
        LocalDate today = LocalDate.now(ZONE);
        if (from == null || to == null || billerCode == null || from.isAfter(to) || to.isAfter(today) || from.isBefore(today.minusYears(1))
                || to.toEpochDay() - from.toEpochDay() >= 90 || billerCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid report filters");
        }
        var accounts = permittedAccounts(header, accountNo == null || accountNo.isBlank() ? null : accountNo);
        var rows = payments.findPayments(header.getOrgId(), accounts, billerCode,
                from.atStartOfDay(ZONE).toOffsetDateTime(),
                to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
        rows.forEach(this::extractDetails);
        return rows;
    }

    // Only pass report fields from the biller's multiline response.
    private void extractDetails(Map<String, Object> row) {
        if (!(row.remove("details") instanceof String details)) return;
        if (details.stripLeading().startsWith("{")) {
            try {
                var fields = mapper.readTree(details).fields();
                fields.forEachRemaining(field -> {
                    if (field.getValue().isTextual()) {
                        applyField(row, field.getKey(), field.getValue().asText());
                    }
                });
            } catch (JsonProcessingException ignored) {
                // An unreadable optional detail must not discard the payment itself.
            }
            return;
        }
        for (String line : details.replace("\\\\n", "\n").replace("\\n", "\n").split("\\R")) {
            int separator = line.indexOf(':');
            if (separator < 0) continue;
            applyField(row, line.substring(0, separator), line.substring(separator + 1));
        }
    }

    private static void applyField(Map<String, Object> row, String key, String raw) {
        String label = key.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").strip();
        String value = raw.strip();
        if (value.isEmpty()) return;
        switch (label) {
            case "transactiontype", "jenistransaksi" -> row.put("transactionType", value);
            case "membername", "namaanggota" -> row.put("memberName", value);
            case "remark1", "remark2", "remark3", "channel" -> {
                if (!(row.get(label) instanceof String current) || current.isBlank()) row.put(label, value);
            }
            default -> { }
        }
    }
}```

### ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java

```java
package com.ocbc.velocity.bill.payment.service;

import com.ocbc.ms.core.bean.RequestHeader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class RegularVaHistoryService {
    private final RegularVaExportDataService data;
    private final RestTemplate client;
    private final String report;

    public RegularVaHistoryService(RegularVaExportDataService data,
                                   @Qualifier("restTemplateClient") RestTemplate client,
                                   @Value("${com.ocbc.ms.endpoint.ms-report:}") String report) {
        this.data = data;
        this.client = client;
        this.report = report;
    }

    public List<Map<String, Object>> rows(RequestHeader header, LocalDate from, LocalDate to,
                                          String billerCode, String accountNo) {
        var rows = data.rows(header, from, to, billerCode, accountNo);
        rows.forEach(row -> row.remove("bankRef"));
        return rows;
    }

    public byte[] download(RequestHeader header, List<Map<String, Object>> rows, String format) {
        UUID id = UUID.randomUUID();
        byte[] bytes = post(header, report, "/v1/generate-report-sync?entitlement-client-type=CUSTOMER",
                reportRequest(id, header, rows, format), MediaType.APPLICATION_OCTET_STREAM,
                new ParameterizedTypeReference<>() {});
        String prefix = format.equals("pdf") ? "%PDF-" : "\"\"\r\n\"Transaction Date\"";
        if (bytes.length < prefix.length()
                || !prefix.equals(new String(bytes, 0, prefix.length(), StandardCharsets.US_ASCII))) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid report response");
        }
        return bytes;
    }

    public UUID archive(RequestHeader header, List<Map<String, Object>> rows, String format) {
        UUID id = UUID.randomUUID();
        Map<String, Object> result = post(header, report, "/v1/generate-report-async?entitlement-client-type=CUSTOMER",
                reportRequest(id, header, rows, format), MediaType.APPLICATION_JSON,
                new ParameterizedTypeReference<>() {});
        if (!id.toString().equals(result.get("requestId")) || !"ACCEPTED".equals(result.get("status"))) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
        return id;
    }

    private static Map<String, Object> reportRequest(UUID id, RequestHeader header,
                                                     List<Map<String, Object>> rows, String format) {
        // The two templates share a code. Resolve the exact format by its V2.00 template ID.
        String template = format.equals("pdf") ? "518e1d2c-7f8c-4e63-bdd5-f3e9d1bc2d27"
                : "09dcf220-c3a7-4fd7-881b-50d686cad35b";
        return Map.of("id", id, "templateKey", template, "data", rows,
                "parameters", Map.of("printedBy", Objects.toString(header.getLoginId(), "")));
    }

    private <T> T post(RequestHeader header, String base, String path, Object body,
                       MediaType accept, ParameterizedTypeReference<T> type) {
        if (base.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        HttpHeaders headers = new HttpHeaders();
        header.getHttpHeaders().forEach(headers::addAll);
        for (String key : List.of("Host", "Content-Length", "Transfer-Encoding", "Connection",
                "Accept-Encoding", "Content-Encoding")) headers.remove(key);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(accept));
        try {
            var response = client.exchange(base.replaceFirst("/+$", "") + path, HttpMethod.POST,
                    new HttpEntity<>(body, headers), type);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            }
            return response.getBody();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
    }
}```

