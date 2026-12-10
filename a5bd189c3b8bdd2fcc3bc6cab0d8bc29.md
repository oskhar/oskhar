# Diff preview

```diff
diff --git a/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/controller/id/RegularVaHistoryController.java b/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/controller/id/RegularVaHistoryController.java
new file mode 100644
--- /dev/null
+++ b/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/controller/id/RegularVaHistoryController.java
@@ -0,0 +1,74 @@
+package com.ocbc.velocity.bill.payment.controller.id;
+
+import com.ocbc.ms.core.bean.RequestHeader;
+import com.ocbc.velocity.bill.payment.service.RegularVaHistoryService;
+import org.springframework.beans.factory.annotation.Qualifier;
+import org.springframework.beans.factory.annotation.Value;
+import org.springframework.http.*;
+import org.springframework.web.bind.annotation.*;
+import org.springframework.web.client.RestTemplate;
+import org.springframework.web.server.ResponseStatusException;
+
+import java.time.LocalDate;
+import java.util.List;
+import java.util.Locale;
+import java.util.Map;
+import java.util.UUID;
+
+@RestController
+@RequestMapping("/v1/transaction/regular-va-history")
+public class RegularVaHistoryController {
+    private final RegularVaHistoryService history;
+    private final RestTemplate client;
+    private final String reportUrl;
+
+    public RegularVaHistoryController(RegularVaHistoryService history,
+                                      @Qualifier("restTemplateClient") RestTemplate client,
+                                      @Value("${URL_MS_REPORT:}") String reportUrl) {
+        this.history = history;
+        this.client = client;
+        this.reportUrl = reportUrl;
+    }
+
+    @GetMapping("/billers")
+    public List<String> billers(@RequestAttribute(RequestHeader.HEADERS) RequestHeader header) {
+        return history.billers(header);
+    }
+
+    @GetMapping("/download/{format:pdf|csv}")
+    public ResponseEntity<byte[]> download(@RequestAttribute(RequestHeader.HEADERS) RequestHeader header,
+            @PathVariable String format, @RequestParam String billerCode,
+            @RequestParam(required = false) String accountNo, @RequestParam(required = false) String fileName,
+            @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate) {
+        LocalDate today = LocalDate.now(RegularVaHistoryService.ZONE);
+        if ((fromDate == null) != (toDate == null)) {
+            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Both dates are required");
+        }
+        String name = fileName == null || fileName.isBlank() ? "regular-va-transaction-history" : fileName.strip();
+        if (!name.matches("[\\p{L}\\p{N} _.-]{1,100}") || name.startsWith(".")) {
+            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
+        }
+        String suffix = "." + format;
+        if (!name.toLowerCase(Locale.ROOT).endsWith(suffix)) name += suffix;
+        var rows = history.rows(header, fromDate == null ? today.minusDays(7) : fromDate,
+                toDate == null ? today : toDate, billerCode, accountNo);
+        var request = Map.of("id", UUID.randomUUID(), "data", rows,
+                "parameters", Map.of("printedBy", header.getLoginId()),
+                "templateKey", RegularVaHistoryService.REPORT_CODE + "_" + format.toUpperCase(Locale.ROOT));
+        if (reportUrl.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
+        HttpHeaders headers = new HttpHeaders();
+        headers.putAll(header.getHttpHeaders());
+        headers.remove(HttpHeaders.CONTENT_LENGTH);
+        headers.remove(HttpHeaders.HOST);
+        headers.setContentType(MediaType.APPLICATION_JSON);
+        headers.setAccept(List.of(MediaType.APPLICATION_OCTET_STREAM));
+        byte[] bytes = client.postForObject(reportUrl + "/v1/report-processing",
+                new HttpEntity<>(request, headers), byte[].class);
+        if (bytes == null || bytes.length == 0) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
+        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
+                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
+                        .filename(name, java.nio.charset.StandardCharsets.UTF_8).build().toString())
+                .contentType(format.equals("pdf") ? MediaType.APPLICATION_PDF : MediaType.parseMediaType("text/csv;charset=UTF-8"))
+                .body(bytes);
+    }
+}
diff --git a/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java b/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java
new file mode 100644
--- /dev/null
+++ b/ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java
@@ -0,0 +1,73 @@
+package com.ocbc.velocity.bill.payment.service;
+
+import com.ocbc.ms.billpayment.lib.service.corporate.EntitlementService;
+import com.ocbc.ms.core.bean.RequestHeader;
+import lombok.RequiredArgsConstructor;
+import org.springframework.http.HttpStatus;
+import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
+import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
+import org.springframework.stereotype.Service;
+import org.springframework.web.server.ResponseStatusException;
+
+import java.time.LocalDate;
+import java.time.ZoneId;
+import java.util.List;
+import java.util.Map;
+
+@Service
+@RequiredArgsConstructor
+public class RegularVaHistoryService {
+    public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
+    public static final String REPORT_CODE = "ADMRPTC010";
+
+    private final EntitlementService entitlement;
+    private final NamedParameterJdbcTemplate jdbc;
+
+    private static final String SOURCE = """
+             FROM bill_payment_corp_id.t_local_payment p
+             JOIN bill_payment_corp_id.t_detail_local_payment d USING (payment_master_id)
+             WHERE p.org_id = :org AND p.product_code = 'BP'
+               AND p.debit_account_no IN (:accounts)
+               AND EXISTS (SELECT 1 FROM bill_payment_corp_id.t_bill_merchant m
+                           WHERE m.merchant_no = d.bill_org_id
+                             AND (lower(trim(m.category_id)) = 'virtual account'
+                               OR lower(trim(m.category_en)) = 'virtual account'))
+            """;
+
+    private MapSqlParameterSource scope(RequestHeader header, String accountNo) {
+        boolean canReport = entitlement.validateProduct(REPORT_CODE).getEntitlementItems().stream()
+                .anyMatch(item -> item.getFunctions().contains(REPORT_CODE));
+        if (!canReport) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
+        List<String> accounts = entitlement.validateProduct("BP").getEntitlementItems().stream()
+                .filter(item -> item.getFunctions().contains("BP") && item.getAccounts() != null)
+                .flatMap(item -> item.getAccounts().stream())
+                .filter(account -> accountNo == null || accountNo.equals(account))
+                .distinct().toList();
+        if (accounts.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
+        return new MapSqlParameterSource("org", header.getOrgId()).addValue("accounts", accounts);
+    }
+
+    public List<String> billers(RequestHeader header) {
+        return jdbc.queryForList("SELECT DISTINCT d.bill_org_id " + SOURCE + " ORDER BY d.bill_org_id",
+                scope(header, null), String.class);
+    }
+
+    public List<Map<String, Object>> rows(RequestHeader header, LocalDate from, LocalDate to,
+                                          String billerCode, String accountNo) {
+        LocalDate today = LocalDate.now(ZONE);
+        if (from.isAfter(to) || to.isAfter(today) || from.isBefore(today.minusYears(1))
+                || to.toEpochDay() - from.toEpochDay() >= 90 || billerCode.isBlank()) {
+            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid report filters");
+        }
+        var params = scope(header, accountNo).addValue("biller", billerCode)
+                .addValue("start", from.atStartOfDay(ZONE).toOffsetDateTime())
+                .addValue("end", to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
+        return jdbc.queryForList("""
+                SELECT to_char(p.effective_date AT TIME ZONE 'Asia/Jakarta', 'YYYY-MM-DD') AS date,
+                       d.channel, d.bill_id AS "vaNumber", d.remark AS "remark1", d.amt AS amount
+                """ + SOURCE + """
+                  AND d.bill_org_id = :biller AND p.effective_date >= :start AND p.effective_date < :end
+                ORDER BY p.effective_date, d.payment_detail_id
+                """, params);
+    }
+}
diff --git a/ms-report/config/db.migration/id/additional_id/V2.06__regular_va_report_transaction_type.sql b/ms-report/config/db.migration/id/additional_id/V2.06__regular_va_report_transaction_type.sql
new file mode 100644
--- /dev/null
+++ b/ms-report/config/db.migration/id/additional_id/V2.06__regular_va_report_transaction_type.sql
@@ -0,0 +1,15 @@
+INSERT INTO report_id.t_report_trx_type
+    (id, name, ver_nbr, crt_time, code, sts_cd, crt_by)
+SELECT '2eeca955-9eda-4136-9b8b-e5755cd3b914'::uuid, 'Virtual Account',
+       0, CURRENT_TIMESTAMP, 'VIRTUAL_ACCOUNT', 'A', 'SYSTEM'
+WHERE NOT EXISTS (
+    SELECT 1 FROM report_id.t_report_trx_type WHERE code = 'VIRTUAL_ACCOUNT'
+);
+
+UPDATE report_id.t_report_template_map m
+SET trx_type_id = v.id
+FROM report_id.t_report_template t, report_id.t_report_trx_type v
+WHERE m.report_template_id = t.id
+  AND t.cd IN ('ADMRPT010', 'ADMRPTC010', 'ADMRPT011', 'ADMRPTC011', 'ADMRPT012', 'ADMRPTC012')
+  AND m.trx_type_id IS NULL
+  AND v.code = 'VIRTUAL_ACCOUNT';
diff --git a/ms-report/config/id/local/templates/RegularVaHistory.html b/ms-report/config/id/local/templates/RegularVaHistory.html
new file mode 100644
--- /dev/null
+++ b/ms-report/config/id/local/templates/RegularVaHistory.html
@@ -0,0 +1,28 @@
+<html xmlns:th="http://www.thymeleaf.org">
+<head><title>Virtual Account Transaction Summary Report</title>
+<style>
+@page { size: A4 landscape; margin: 14mm 10mm 24mm;
+  @bottom-left { content: element(footer); }
+  @bottom-right { content: counter(page) " of " counter(pages); }
+}
+body { font: 9pt Helvetica, sans-serif; }
+h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
+img { float: left; width: 88pt; }
+table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
+td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
+th { background-color: #d71920; color: white; }
+tr { page-break-inside: avoid; }
+.shaded { background: #eee; }
+.amount { text-align: right; }
+.footer { position: running(footer); font-size: 8pt; }
+</style></head>
+<body>
+<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
+Printed On : <span th:text="${printedOn}"></span><br/>
+This is computer-generated and does not require Bank's signature.</div>
+<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
+<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
+<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
+<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
+</tr></tbody></table>
+</body></html>
diff --git a/ms-report/config/id/sit/templates/RegularVaHistory.html b/ms-report/config/id/sit/templates/RegularVaHistory.html
new file mode 100644
--- /dev/null
+++ b/ms-report/config/id/sit/templates/RegularVaHistory.html
@@ -0,0 +1,28 @@
+<html xmlns:th="http://www.thymeleaf.org">
+<head><title>Virtual Account Transaction Summary Report</title>
+<style>
+@page { size: A4 landscape; margin: 14mm 10mm 24mm;
+  @bottom-left { content: element(footer); }
+  @bottom-right { content: counter(page) " of " counter(pages); }
+}
+body { font: 9pt Helvetica, sans-serif; }
+h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
+img { float: left; width: 88pt; }
+table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
+td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
+th { background-color: #d71920; color: white; }
+tr { page-break-inside: avoid; }
+.shaded { background: #eee; }
+.amount { text-align: right; }
+.footer { position: running(footer); font-size: 8pt; }
+</style></head>
+<body>
+<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
+Printed On : <span th:text="${printedOn}"></span><br/>
+This is computer-generated and does not require Bank's signature.</div>
+<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
+<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
+<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
+<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
+</tr></tbody></table>
+</body></html>
diff --git a/ms-report/config/id/uat/templates/RegularVaHistory.html b/ms-report/config/id/uat/templates/RegularVaHistory.html
new file mode 100644
--- /dev/null
+++ b/ms-report/config/id/uat/templates/RegularVaHistory.html
@@ -0,0 +1,28 @@
+<html xmlns:th="http://www.thymeleaf.org">
+<head><title>Virtual Account Transaction Summary Report</title>
+<style>
+@page { size: A4 landscape; margin: 14mm 10mm 24mm;
+  @bottom-left { content: element(footer); }
+  @bottom-right { content: counter(page) " of " counter(pages); }
+}
+body { font: 9pt Helvetica, sans-serif; }
+h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
+img { float: left; width: 88pt; }
+table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
+td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
+th { background-color: #d71920; color: white; }
+tr { page-break-inside: avoid; }
+.shaded { background: #eee; }
+.amount { text-align: right; }
+.footer { position: running(footer); font-size: 8pt; }
+</style></head>
+<body>
+<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
+Printed On : <span th:text="${printedOn}"></span><br/>
+This is computer-generated and does not require Bank's signature.</div>
+<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
+<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
+<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
+<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
+</tr></tbody></table>
+</body></html>
diff --git a/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/RegularVaHistoryReport.java b/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/RegularVaHistoryReport.java
new file mode 100644
--- /dev/null
+++ b/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/RegularVaHistoryReport.java
@@ -0,0 +1,100 @@
+package com.ocbc.ms.report.service.id;
+
+import com.fasterxml.jackson.core.type.TypeReference;
+import com.fasterxml.jackson.databind.ObjectMapper;
+import com.ocbc.ms.report.model.dto.ReportRequestDTO;
+import com.ocbc.ms.report.model.dto.ReportResultDTO;
+import com.ocbc.ms.report.model.enums.ReportStatus;
+import com.ocbc.ms.report.service.ITransactionReportService;
+import com.ocbc.ms.report.service.id.generate_report.GenerateReportThymeleafService;
+import com.opencsv.CSVWriter;
+import lombok.RequiredArgsConstructor;
+import org.springframework.context.annotation.Bean;
+import org.springframework.context.annotation.Configuration;
+import org.thymeleaf.context.Context;
+
+import java.io.IOException;
+import java.io.StringWriter;
+import java.io.UncheckedIOException;
+import java.math.BigDecimal;
+import java.nio.charset.StandardCharsets;
+import java.text.DecimalFormat;
+import java.text.DecimalFormatSymbols;
+import java.time.LocalDate;
+import java.time.ZonedDateTime;
+import java.time.ZoneId;
+import java.time.format.DateTimeFormatter;
+import java.util.List;
+import java.util.Locale;
+import java.util.Objects;
+
+@Configuration
+@RequiredArgsConstructor
+public class RegularVaHistoryReport {
+    private static final List<String> HEADERS = List.of("Transaction Date", "Channel", "Transaction Type",
+            "VA Number", "Member Name", "Remark 1", "Remark 2", "Remark 3", "Amount");
+    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
+    private static final DateTimeFormatter PRINTED = DateTimeFormatter.ofPattern("dd-MMM-yyyy hh:mm:ss a", Locale.ENGLISH);
+    private final ObjectMapper mapper;
+    private final GenerateReportThymeleafService renderer;
+
+    @Bean("ADMRPTC010_PDF")
+    public ITransactionReportService customerPdf() { return this::pdf; }
+
+    @Bean("ADMRPTC010_CSV")
+    public ITransactionReportService customerCsv() { return this::csv; }
+
+    @Bean("ADMRPT010_PDF")
+    public ITransactionReportService backOfficePdf() { return this::pdf; }
+
+    @Bean("ADMRPT010_CSV")
+    public ITransactionReportService backOfficeCsv() { return this::csv; }
+
+    private record Row(String date, String channel, String transactionType, String vaNumber, String memberName,
+                       String remark1, String remark2, String remark3, BigDecimal amount) {
+        List<String> cells(DecimalFormat money) {
+            return List.of(DATE.format(LocalDate.parse(date)), text(channel), text(transactionType), text(vaNumber),
+                    text(memberName), text(remark1), text(remark2), text(remark3), amount == null ? "" : money.format(amount));
+        }
+        private static String text(String value) { return Objects.toString(value, ""); }
+    }
+
+    private List<List<String>> rows(ReportRequestDTO request) {
+        if (!(request.getData() instanceof List<?>)) throw new IllegalArgumentException("History rows required");
+        List<Row> data = mapper.convertValue(request.getData(), new TypeReference<List<Row>>() {});
+        DecimalFormat money = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
+        return data.stream().map(row -> row.cells(money)).toList();
+    }
+
+    private ReportResultDTO pdf(ReportRequestDTO request) {
+        Context view = new Context();
+        view.setVariable("headers", HEADERS);
+        view.setVariable("rows", rows(request));
+        view.setVariable("printedBy", request.getParameters().get("printedBy"));
+        view.setVariable("printedOn", PRINTED.format(ZonedDateTime.now(ZoneId.of("Asia/Jakarta"))));
+        return result(request, renderer.generateReportPDF(view, "RegularVaHistory"));
+    }
+
+    private ReportResultDTO csv(ReportRequestDTO request) {
+        StringWriter output = new StringWriter();
+        try (CSVWriter writer = new CSVWriter(output)) {
+            writer.writeNext(new String[]{""});
+            writer.writeNext(HEADERS.toArray(String[]::new));
+            for (List<String> row : rows(request)) {
+                String[] cells = row.toArray(String[]::new);
+                for (int i = 0; i < cells.length - 1; i++) {
+                    if (cells[i].stripLeading().matches("(?s)^[=+@-].*")) cells[i] = "'" + cells[i];
+                }
+                writer.writeNext(cells);
+            }
+        } catch (IOException e) {
+            throw new UncheckedIOException(e);
+        }
+        return result(request, output.toString().getBytes(StandardCharsets.UTF_8));
+    }
+
+    private ReportResultDTO result(ReportRequestDTO request, byte[] bytes) {
+        return ReportResultDTO.builder().id(request.getId()).requestId(request.getId())
+                .status(ReportStatus.SUCCESS).result(bytes).build();
+    }
+}
diff --git a/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/query/ReportNameService.java b/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/query/ReportNameService.java
--- a/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/query/ReportNameService.java
+++ b/ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/query/ReportNameService.java
@@ -258,6 +258,15 @@
 				ReportTransactionTypeDTO reportTransactionTypeDTO = reportCombinedResponseDTO.getReportTransactionTypeDTO();
 				if (null != reportTransactionTypeDTO) {
 					String code = reportTransactionTypeDTO.getCode();
+					// The VA catalogue groups report names. Regular VA history uses the BP entitlement.
+					if ("VIRTUAL_ACCOUNT".equals(code)) {
+						String reportCode = reportCombinedResponseDTO.getReportNameTemplateDTO().getCd();
+						if ("ADMRPT010".equals(reportCode) || "ADMRPTC010".equals(reportCode)) {
+							return !allFunctions.contains("BP");
+						}
+						// The individual report entitlement is evaluated below.
+						return false;
+					}
 					return !notProdCodes.contains(code) && !allFunctions.contains(code);
 				}
 				return false;
```

## Copy-ready

### ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/controller/id/RegularVaHistoryController.java

```java
package com.ocbc.velocity.bill.payment.controller.id;

import com.ocbc.ms.core.bean.RequestHeader;
import com.ocbc.velocity.bill.payment.service.RegularVaHistoryService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/v1/transaction/regular-va-history")
public class RegularVaHistoryController {
    private final RegularVaHistoryService history;
    private final RestTemplate client;
    private final String reportUrl;

    public RegularVaHistoryController(RegularVaHistoryService history,
                                      @Qualifier("restTemplateClient") RestTemplate client,
                                      @Value("${URL_MS_REPORT:}") String reportUrl) {
        this.history = history;
        this.client = client;
        this.reportUrl = reportUrl;
    }

    @GetMapping("/billers")
    public List<String> billers(@RequestAttribute(RequestHeader.HEADERS) RequestHeader header) {
        return history.billers(header);
    }

    @GetMapping("/download/{format:pdf|csv}")
    public ResponseEntity<byte[]> download(@RequestAttribute(RequestHeader.HEADERS) RequestHeader header,
            @PathVariable String format, @RequestParam String billerCode,
            @RequestParam(required = false) String accountNo, @RequestParam(required = false) String fileName,
            @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate) {
        LocalDate today = LocalDate.now(RegularVaHistoryService.ZONE);
        if ((fromDate == null) != (toDate == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Both dates are required");
        }
        String name = fileName == null || fileName.isBlank() ? "regular-va-transaction-history" : fileName.strip();
        if (!name.matches("[\\p{L}\\p{N} _.-]{1,100}") || name.startsWith(".")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
        }
        String suffix = "." + format;
        if (!name.toLowerCase(Locale.ROOT).endsWith(suffix)) name += suffix;
        var rows = history.rows(header, fromDate == null ? today.minusDays(7) : fromDate,
                toDate == null ? today : toDate, billerCode, accountNo);
        var request = Map.of("id", UUID.randomUUID(), "data", rows,
                "parameters", Map.of("printedBy", header.getLoginId()),
                "templateKey", RegularVaHistoryService.REPORT_CODE + "_" + format.toUpperCase(Locale.ROOT));
        if (reportUrl.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(header.getHttpHeaders());
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        headers.remove(HttpHeaders.HOST);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_OCTET_STREAM));
        byte[] bytes = client.postForObject(reportUrl + "/v1/report-processing",
                new HttpEntity<>(request, headers), byte[].class);
        if (bytes == null || bytes.length == 0) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(name, java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .contentType(format.equals("pdf") ? MediaType.APPLICATION_PDF : MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bytes);
    }
}
```

### ms-bill-payment/ms-bill-payment-svc/src/main/java/com/ocbc/velocity/bill/payment/service/RegularVaHistoryService.java

```java
package com.ocbc.velocity.bill.payment.service;

import com.ocbc.ms.billpayment.lib.service.corporate.EntitlementService;
import com.ocbc.ms.core.bean.RequestHeader;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RegularVaHistoryService {
    public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
    public static final String REPORT_CODE = "ADMRPTC010";

    private final EntitlementService entitlement;
    private final NamedParameterJdbcTemplate jdbc;

    private static final String SOURCE = """
             FROM bill_payment_corp_id.t_local_payment p
             JOIN bill_payment_corp_id.t_detail_local_payment d USING (payment_master_id)
             WHERE p.org_id = :org AND p.product_code = 'BP'
               AND p.debit_account_no IN (:accounts)
               AND EXISTS (SELECT 1 FROM bill_payment_corp_id.t_bill_merchant m
                           WHERE m.merchant_no = d.bill_org_id
                             AND (lower(trim(m.category_id)) = 'virtual account'
                               OR lower(trim(m.category_en)) = 'virtual account'))
            """;

    private MapSqlParameterSource scope(RequestHeader header, String accountNo) {
        boolean canReport = entitlement.validateProduct(REPORT_CODE).getEntitlementItems().stream()
                .anyMatch(item -> item.getFunctions().contains(REPORT_CODE));
        if (!canReport) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        List<String> accounts = entitlement.validateProduct("BP").getEntitlementItems().stream()
                .filter(item -> item.getFunctions().contains("BP") && item.getAccounts() != null)
                .flatMap(item -> item.getAccounts().stream())
                .filter(account -> accountNo == null || accountNo.equals(account))
                .distinct().toList();
        if (accounts.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return new MapSqlParameterSource("org", header.getOrgId()).addValue("accounts", accounts);
    }

    public List<String> billers(RequestHeader header) {
        return jdbc.queryForList("SELECT DISTINCT d.bill_org_id " + SOURCE + " ORDER BY d.bill_org_id",
                scope(header, null), String.class);
    }

    public List<Map<String, Object>> rows(RequestHeader header, LocalDate from, LocalDate to,
                                          String billerCode, String accountNo) {
        LocalDate today = LocalDate.now(ZONE);
        if (from.isAfter(to) || to.isAfter(today) || from.isBefore(today.minusYears(1))
                || to.toEpochDay() - from.toEpochDay() >= 90 || billerCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid report filters");
        }
        var params = scope(header, accountNo).addValue("biller", billerCode)
                .addValue("start", from.atStartOfDay(ZONE).toOffsetDateTime())
                .addValue("end", to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
        return jdbc.queryForList("""
                SELECT to_char(p.effective_date AT TIME ZONE 'Asia/Jakarta', 'YYYY-MM-DD') AS date,
                       d.channel, d.bill_id AS "vaNumber", d.remark AS "remark1", d.amt AS amount
                """ + SOURCE + """
                  AND d.bill_org_id = :biller AND p.effective_date >= :start AND p.effective_date < :end
                ORDER BY p.effective_date, d.payment_detail_id
                """, params);
    }
}
```

### ms-report/config/db.migration/id/additional_id/V2.06__regular_va_report_transaction_type.sql

```sql
INSERT INTO report_id.t_report_trx_type
    (id, name, ver_nbr, crt_time, code, sts_cd, crt_by)
SELECT '2eeca955-9eda-4136-9b8b-e5755cd3b914'::uuid, 'Virtual Account',
       0, CURRENT_TIMESTAMP, 'VIRTUAL_ACCOUNT', 'A', 'SYSTEM'
WHERE NOT EXISTS (
    SELECT 1 FROM report_id.t_report_trx_type WHERE code = 'VIRTUAL_ACCOUNT'
);

UPDATE report_id.t_report_template_map m
SET trx_type_id = v.id
FROM report_id.t_report_template t, report_id.t_report_trx_type v
WHERE m.report_template_id = t.id
  AND t.cd IN ('ADMRPT010', 'ADMRPTC010', 'ADMRPT011', 'ADMRPTC011', 'ADMRPT012', 'ADMRPTC012')
  AND m.trx_type_id IS NULL
  AND v.code = 'VIRTUAL_ACCOUNT';
```

### ms-report/config/id/local/templates/RegularVaHistory.html

```html
<html xmlns:th="http://www.thymeleaf.org">
<head><title>Virtual Account Transaction Summary Report</title>
<style>
@page { size: A4 landscape; margin: 14mm 10mm 24mm;
  @bottom-left { content: element(footer); }
  @bottom-right { content: counter(page) " of " counter(pages); }
}
body { font: 9pt Helvetica, sans-serif; }
h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
img { float: left; width: 88pt; }
table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
th { background-color: #d71920; color: white; }
tr { page-break-inside: avoid; }
.shaded { background: #eee; }
.amount { text-align: right; }
.footer { position: running(footer); font-size: 8pt; }
</style></head>
<body>
<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
Printed On : <span th:text="${printedOn}"></span><br/>
This is computer-generated and does not require Bank's signature.</div>
<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
</tr></tbody></table>
</body></html>
```

### ms-report/config/id/sit/templates/RegularVaHistory.html

```html
<html xmlns:th="http://www.thymeleaf.org">
<head><title>Virtual Account Transaction Summary Report</title>
<style>
@page { size: A4 landscape; margin: 14mm 10mm 24mm;
  @bottom-left { content: element(footer); }
  @bottom-right { content: counter(page) " of " counter(pages); }
}
body { font: 9pt Helvetica, sans-serif; }
h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
img { float: left; width: 88pt; }
table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
th { background-color: #d71920; color: white; }
tr { page-break-inside: avoid; }
.shaded { background: #eee; }
.amount { text-align: right; }
.footer { position: running(footer); font-size: 8pt; }
</style></head>
<body>
<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
Printed On : <span th:text="${printedOn}"></span><br/>
This is computer-generated and does not require Bank's signature.</div>
<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
</tr></tbody></table>
</body></html>
```

### ms-report/config/id/uat/templates/RegularVaHistory.html

```html
<html xmlns:th="http://www.thymeleaf.org">
<head><title>Virtual Account Transaction Summary Report</title>
<style>
@page { size: A4 landscape; margin: 14mm 10mm 24mm;
  @bottom-left { content: element(footer); }
  @bottom-right { content: counter(page) " of " counter(pages); }
}
body { font: 9pt Helvetica, sans-serif; }
h1 { text-align: center; font-size: 13pt; margin: 0 0 22pt; }
img { float: left; width: 88pt; }
table { border-collapse: collapse; width: 100%; table-layout: fixed; -fs-table-paginate: paginate; }
td, th { border: 0.5pt solid black; padding: 4pt; word-wrap: break-word; }
th { background-color: #d71920; color: white; }
tr { page-break-inside: avoid; }
.shaded { background: #eee; }
.amount { text-align: right; }
.footer { position: running(footer); font-size: 8pt; }
</style></head>
<body>
<div class="footer">Printed By : <span th:text="${printedBy}"></span><br/>
Printed On : <span th:text="${printedOn}"></span><br/>
This is computer-generated and does not require Bank's signature.</div>
<img src="onfx-logo.jpg" alt="OCBC"/><h1>VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT</h1>
<table><thead><tr><th th:each="heading : ${headers}" th:text="${heading}"></th></tr></thead>
<tbody><tr th:each="row, status : ${rows}" th:class="${status.even} ? 'shaded' : ''">
<td th:each="cell, column : ${row}" th:class="${column.last} ? 'amount' : ''" th:text="${cell}"></td>
</tr></tbody></table>
</body></html>
```

### ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/RegularVaHistoryReport.java

```java
package com.ocbc.ms.report.service.id;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocbc.ms.report.model.dto.ReportRequestDTO;
import com.ocbc.ms.report.model.dto.ReportResultDTO;
import com.ocbc.ms.report.model.enums.ReportStatus;
import com.ocbc.ms.report.service.ITransactionReportService;
import com.ocbc.ms.report.service.id.generate_report.GenerateReportThymeleafService;
import com.opencsv.CSVWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.context.Context;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Configuration
@RequiredArgsConstructor
public class RegularVaHistoryReport {
    private static final List<String> HEADERS = List.of("Transaction Date", "Channel", "Transaction Type",
            "VA Number", "Member Name", "Remark 1", "Remark 2", "Remark 3", "Amount");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter PRINTED = DateTimeFormatter.ofPattern("dd-MMM-yyyy hh:mm:ss a", Locale.ENGLISH);
    private final ObjectMapper mapper;
    private final GenerateReportThymeleafService renderer;

    @Bean("ADMRPTC010_PDF")
    public ITransactionReportService customerPdf() { return this::pdf; }

    @Bean("ADMRPTC010_CSV")
    public ITransactionReportService customerCsv() { return this::csv; }

    @Bean("ADMRPT010_PDF")
    public ITransactionReportService backOfficePdf() { return this::pdf; }

    @Bean("ADMRPT010_CSV")
    public ITransactionReportService backOfficeCsv() { return this::csv; }

    private record Row(String date, String channel, String transactionType, String vaNumber, String memberName,
                       String remark1, String remark2, String remark3, BigDecimal amount) {
        List<String> cells(DecimalFormat money) {
            return List.of(DATE.format(LocalDate.parse(date)), text(channel), text(transactionType), text(vaNumber),
                    text(memberName), text(remark1), text(remark2), text(remark3), amount == null ? "" : money.format(amount));
        }
        private static String text(String value) { return Objects.toString(value, ""); }
    }

    private List<List<String>> rows(ReportRequestDTO request) {
        if (!(request.getData() instanceof List<?>)) throw new IllegalArgumentException("History rows required");
        List<Row> data = mapper.convertValue(request.getData(), new TypeReference<List<Row>>() {});
        DecimalFormat money = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        return data.stream().map(row -> row.cells(money)).toList();
    }

    private ReportResultDTO pdf(ReportRequestDTO request) {
        Context view = new Context();
        view.setVariable("headers", HEADERS);
        view.setVariable("rows", rows(request));
        view.setVariable("printedBy", request.getParameters().get("printedBy"));
        view.setVariable("printedOn", PRINTED.format(ZonedDateTime.now(ZoneId.of("Asia/Jakarta"))));
        return result(request, renderer.generateReportPDF(view, "RegularVaHistory"));
    }

    private ReportResultDTO csv(ReportRequestDTO request) {
        StringWriter output = new StringWriter();
        try (CSVWriter writer = new CSVWriter(output)) {
            writer.writeNext(new String[]{""});
            writer.writeNext(HEADERS.toArray(String[]::new));
            for (List<String> row : rows(request)) {
                String[] cells = row.toArray(String[]::new);
                for (int i = 0; i < cells.length - 1; i++) {
                    if (cells[i].stripLeading().matches("(?s)^[=+@-].*")) cells[i] = "'" + cells[i];
                }
                writer.writeNext(cells);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return result(request, output.toString().getBytes(StandardCharsets.UTF_8));
    }

    private ReportResultDTO result(ReportRequestDTO request, byte[] bytes) {
        return ReportResultDTO.builder().id(request.getId()).requestId(request.getId())
                .status(ReportStatus.SUCCESS).result(bytes).build();
    }
}
```

### ms-report/ms-report-core/src/main/java/com/ocbc/ms/report/service/query/ReportNameService.java

```java
					// The VA catalogue groups report names. Regular VA history uses the BP entitlement.
					if ("VIRTUAL_ACCOUNT".equals(code)) {
						String reportCode = reportCombinedResponseDTO.getReportNameTemplateDTO().getCd();
						if ("ADMRPT010".equals(reportCode) || "ADMRPTC010".equals(reportCode)) {
							return !allFunctions.contains("BP");
						}
						// The individual report entitlement is evaluated below.
						return false;
					}
					return !notProdCodes.contains(code) && !allFunctions.contains(code);
```
