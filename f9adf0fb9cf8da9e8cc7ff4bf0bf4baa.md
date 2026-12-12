# ms-report

## ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java

```diff
diff --git a/ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java b/ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java
--- a/ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java
+++ b/ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java
@@ -23,6 +23,7 @@
         private String ownerUserName;
         private String activityStatusCode;
         private String description;
+        private String action;
         private String ownerUserId;
         private String ownerLoginId;
     }
```

## ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java

```diff
diff --git a/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java b/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java
--- a/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java
+++ b/ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java
@@ -15,7 +15,13 @@
 import org.springframework.stereotype.Service;
 import org.thymeleaf.context.Context;
 
+import java.text.DecimalFormat;
+import java.text.DecimalFormatSymbols;
+import java.time.LocalDate;
 import java.time.OffsetDateTime;
+import java.time.format.DateTimeFormatter;
+import java.time.format.DateTimeParseException;
+import java.util.Locale;
 import java.time.ZoneId;
 import java.util.Comparator;
 import java.util.Objects;
@@ -46,12 +52,18 @@
         var events = data.getAuditTrail();
         Context view = new Context();
         view.setVariable("trade", trade);
+        view.setVariable("valueDate", valueDate(trade.getValueDate()));
+        String ref = trade.getBankRef();
+        view.setVariable("customerRef", ref != null && ref.matches("BVONFX[0-9]+")
+                ? ref.substring("BVONFX".length()) : displayValue(trade.getTransactionId()));
         view.setVariable("status", "SUCCESS".equals(trade.getStatus()) ? "Completed" : formatTransactionStatus(trade.getStatus()));
         view.setVariable("deposit", formatAccount(trade.getCreditAcc(), trade.getBuyCcy()));
-        view.setVariable("deduct", formatAccount(trade.getDebitAcc(), trade.getSellCcy()));
+        view.setVariable("deduct", displayValue(trade.getDebitAcc()) + " " + displayValue(trade.getSellCcy()));
         view.setVariable("buy", formatAmount(trade.getBuyCcy(), trade.getBuyAmount()));
         view.setVariable("sell", formatAmount(trade.getSellCcy(), trade.getSellAmount()));
-        view.setVariable("rate", formatRate(trade.getCustomerRate()));
+        view.setVariable("rate", trade.getCustomerRate() == null ? "-"
+                : new DecimalFormat("#,##0.00################", DecimalFormatSymbols.getInstance(Locale.US))
+                        .format(trade.getCustomerRate()));
         view.setVariable("printedBy", displayValue(caller.getLoginId()));
         view.setVariable("printedDateTime", formatPrintedDateTime(OffsetDateTime.now(ZoneId.of(DateFormat.TIMEZONE))));
         view.setVariable("auditTrail", events.stream().filter(Objects::nonNull)
@@ -61,14 +73,32 @@
                 .status(ReportStatus.SUCCESS).result(renderer.generateReportPDF(view, TEMPLATE)).build();
     }
 
+    private static String valueDate(String value) {
+        if (value == null || value.isBlank()) return "-";
+        try {
+            return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
+                    .format(DateTimeFormatter.ofPattern("d-MMM-yy", Locale.ENGLISH));
+        } catch (DateTimeParseException ignored) {
+            return value;
+        }
+    }
+
     private static AuditRow auditRow(OnfxReportData.Event item) {
+        String mode = displayValue(item.getActivityStatusCode());
         String activity = displayValue(item.getDescription());
-        // ONFX submit events carry the historical outcome in the description.
-        String status = activity.startsWith("FX_ONLINE ") ? activity.substring("FX_ONLINE ".length()) : null;
+        String status = "-";
+        if (activity.startsWith("FX_ONLINE ")) {
+            String outcome = activity.substring("FX_ONLINE ".length()).trim();
+            status = "SUCCESS".equals(outcome) ? "Completed" : formatTransactionStatus(outcome);
+            activity = displayValue(item.getAction());
+        } else if ("NEW".equals(mode) || "TICKED".equals(mode)) {
+            status = "Saved";
+        } else if ("APPROVE".equals(mode)) {
+            status = "Completed";
+        }
         return new AuditRow(formatAuditDateTime(item.getActivityTime()), displayValue(item.getExecutorLoginId()),
-                displayValue(item.getOwnerUserName()), displayValue(item.getActivityStatusCode()), activity,
-                displayValue(item.getOwnerUserId()), displayValue(item.getOwnerLoginId()),
-                "SUCCESS".equals(status) ? "Completed" : formatTransactionStatus(status));
+                displayValue(item.getOwnerUserName()), mode, activity,
+                displayValue(item.getOwnerUserId()), displayValue(item.getOwnerLoginId()), status);
     }
 
     public record AuditRow(String dateTime, String userId, String userName, String actionMode, String activity,
```

## config/id/local/templates/ONFX001_PDF.html

```diff
diff --git a/config/id/local/templates/ONFX001_PDF.html b/config/id/local/templates/ONFX001_PDF.html
--- a/config/id/local/templates/ONFX001_PDF.html
+++ b/config/id/local/templates/ONFX001_PDF.html
@@ -2,7 +2,7 @@
 <html xmlns:th="http://www.thymeleaf.org">
 <head>
     <meta charset="UTF-8" />
-    <title>FX ONLINE REPORT</title>
+    <title>ONLINE FX REPORT</title>
     <style>
         @page {
             size: A4 landscape;
@@ -15,14 +15,16 @@
 
         body {
             font-family: Arial, sans-serif;
-            font-size: 9px;
+            font-size: 13px;
             margin: 0;
         }
 
         #page-footer {
             position: running(page-footer);
-            font-size: 8px;
+            font-size: 10px;
             padding-top: 8px;
+            font-weight: bold;
+            font-style: italic;
         }
 
         #page-footer .footer-box {
@@ -85,13 +87,13 @@
         }
 
         .logo {
-            width: 105px;
+            width: 145px;
             height: auto;
         }
 
         .title {
             text-align: center;
-            font-size: 14px;
+            font-size: 18px;
             font-weight: bold;
         }
 
@@ -119,8 +121,12 @@
         }
 
         .field-label {
-            width: 38%;
-            font-weight: bold;
+            width: 31%;
+        }
+
+        .field-label:after {
+            content: ":";
+            float: right;
         }
 
         .lower-grid {
@@ -139,22 +145,24 @@
         table.audit-table {
             width: 100%;
             border-collapse: collapse;
+            table-layout: fixed;
             -fs-table-paginate: paginate;
         }
 
         table.audit-table th {
-            background-color: #E30613;
+            background-color: #ff0000;
             color: white;
             padding: 6px 3px;
-            text-align: left;
-            font-size: 8px;
-            border: 1px solid #E30613;
+            text-align: center;
+            font-size: 10px;
+            border: 1px solid #000;
         }
 
         table.audit-table td {
-            border: 1px solid #ccc;
-            padding: 4px 3px;
-            font-size: 8px;
+            border: 1px solid #000;
+            padding: 7px 3px;
+            word-wrap: break-word;
+            font-size: 10px;
             vertical-align: top;
         }
 
@@ -193,9 +201,9 @@
 <div class="header">
     <table class="header-table">
         <tr>
-            <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
             <td style="width: 60%;">
-                <div class="title">FX ONLINE REPORT</div>
+                <div class="title">ONLINE FX REPORT</div>
             </td>
             <td style="width: 20%;"></td>
         </tr>
@@ -203,38 +211,40 @@
 </div>
 
 <table class="detail-grid">
+    <tbody>
     <tr>
         <td><table class="field-table">
-            <tr><td class="field-label">Value Date</td><td th:text="${trade.valueDate ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
             <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
-            <tr><td class="field-label">OCBC reference no.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Your reference</td><td th:text="${trade.transactionId ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
         </table></td>
         <td><table class="field-table">
-            <tr><td class="field-label">Deposited to account no.</td><td th:text="${deposit}">-</td></tr>
-            <tr><td class="field-label">Deposited to account name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
+            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
             <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
             <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
-            <tr><td class="field-label">You buy</td><td th:text="${buy}">-</td></tr>
-            <tr><td class="field-label">You sell</td><td th:text="${sell}">-</td></tr>
-            <tr><td class="field-label">Deduct account no.</td><td th:text="${deduct}">-</td></tr>
-            <tr><td class="field-label">Deduct account name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Remarks for payee</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
+            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
+            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
+            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
         </table></td>
     </tr>
+    </tbody>
 </table>
 
 <div class="page-break">
     <div class="header">
         <table class="header-table">
             <tr>
-                <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAMIAAAA5CAMAAABTagTZAAAASFBMVEX////7/Pv04d7x0dHqr7HdjI/abXLjXGLlnqHQKjLaCRTiBRLlkZS6O0LQGiTTS1HgoqPVWmLzwLy8HyfMOkPjbHDwvsHgfYLM+g9DAAAGO0lEQVRo3u1aC2/rKgyOgaSFZKRZ2/X//9PLGxtwO+noaKvusTRpXXn489tm0/SP/tFfJYCf5uBPAQip5uV0WmYlxbuBAc//WZu1kNHbe6EAkHrtSKs3AgEf65CsfA/vcFwC2DGGdX8HcwLxAQDCMBjM78cAyqzaYZArh+HyqzE41lWweffLxmLYOIeAeASkX5kr4pqwDsjWb7IYt7N7IoKI4WAxnJkLxWKNN0BjDsHAdOd+XsOi1VzROerjhmm5jO0VxJFusAtj0TK7gMegOQxrt9uLVpEQYEc43aE7djKjRYbQC0oLIIL2lmHxbqsGcgJR2HiKofdpkF0MM30agWXI6BCC+24nLMKlCzEuyHeydECRHoTl4pImWx3aZbRyB8qDGMkkIlXDa6xAd+yjzQtVBCgHqirCChC7Ep6Ubjm84K3j4+MRIytt2JiBg+CEUPxMmxcrAic2qK4oQlchgmjEbL6DgGpLsqlGshCMeqbAQDOGoKJmsl1r8cwKZoTgvrJUMQgu4a8Hr4UsZBoFOCFNyXu1hOARS4zgiNMT3mrLN3ChgqNXbHn3jVsVopIqHzzJI38ftQ0zB99rEMWUtM3swn3w2oDlhjVBpV324nrKKulI6e4OOKM/7WFVMs24oEBIgEtSEpg1v1yHzZslEuoY9NbkjrnYxpqILdzyF7OpAJLacY44GpymVIrRvxboIbjv8qEeYAVk7Fe5wqydMy8YajEsjIEUTjk3VOaQylBOMQKzuK5ntOjLrCn2txAgMyNIIMAsO+dEQTceKLbCjXLuCxDk60y1XoqLjphWqic0uaKctVU/85/IKmVlDSUIAmQIQQBLRYB3C6smCsH/qHssX3y17RQeejeNPAarIZphcXLiWD6CmQINJvShWQUjCFDSuBd7wd8IfWpzs5LxTK+KPRiCT31eEehaQJEkKrVI+5gayhrzQSU7sxHTmBoIxb8U9ovHi3r2tNr7JbixuqvEq529IjRahYJSDKv5/EYJGK6qlbvm6vQMwVh7vVpq++W7V12vz7DGOBShGs8W41r+GWsB5YAYsiUBRCjrZ6sp5eBuH6e2W1Baxf8cQTE4c5p9lSEfSRS7xCanWgiKPz+f6Jwm5zXFXT+EkMwu57X9OYIJV9YmNlVzzOoGm6DkINyAPXGraCR3PVOpBsiPb0KYcAkkwNrNFRquDWsEzGuBPxFp4fISQlNNOq/8thYmXG3OPs6YgEKdDPYFVCckdyaAiBayL5xrFGC5KC57CoQSI5Q79St3xgWQzkZg7y6coJEFLtZS/MsRqTVzyOB8DnzpkW1eKB2aqz8KPC4iZ8LFoEFp2KOofCE9HzEvZIG1Ai5NhNdPDmSGc4YuO+fcZlFeXF5ogTjUggtoJDq8KIm9ZDDaKtfqMiTY2s6SRSCH2bmpMLLqacteN2ei8zvcYlUIZCCQqugSo2j6rzVSqOuKVkmz6/oSMYZQ98uaGJouTNpLo3htEFn0e4GAnbn4b00odZ4AqMezzYTiQO2s66xSMO4hoGq7FvkVA/je0lA9gGApM0sUdWRO6mzEnEU6XtWVW6s/ne8VezXwzpCK5CWZ3djPvHnu+wVnEoWYSRrpfovZ4Chl9i8pP3Gjm41f4b9tobXLXRtAm+TRWDpYGr7ZHhJdMVM17OheRMVZ6LSu7mWn4CtycnigP5IllvTOkvbOSc6Kn34QDLh4KJRKapdg6Cl463llaRuHAkKnJxOMFPf6MeBAlFQNhZIrdw9XdOeDu+BAKYWdwjyZI5X72SG1IVEJxNxRGIWLbtzYJsp5rOg704tSaciJH4XVOclYD2ZrHLotQjz782gS2KXi0aiufUwZT161ANaQkKXDYCqcYwG55GYoMdqzfcHVa3pUD9H5t6kwhxCOJuq3wjSDigOeBRe0dRR0/esFWrIPH0mAvkLUB6Megp1FZxMCh2vDPJI4DC9RsC+GILabS+v2Oku+IAMhl6tfdCh0jpCEBPtKJOerv+LGv+SDfI2A5Q+9oT2pKQcpp/1vD/6lbkpPbU9v4CfQScGvqvafJ2fTzxBo8Q7/AABsOucfO38bgRinKi4G/E5CI+LiBG/37zwufN1KbjP6IeEdnKAHIqRy5ML0T3Pyp0B+moH/Bf0HZAGwhrhmcxgAAAAASUVORK5CYII=" alt="OCBC" /></td>
                 <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                 <td style="width: 20%;"></td>
             </tr>
         </table>
     </div>
-    <div class="audit-bank-ref" th:text="|OCBC reference no. : ${trade.bankRef ?: '-'}    Your reference : ${trade.transactionId ?: '-'}|">OCBC reference no. : -</div>
+    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
     <table class="audit-table">
         <thead>
         <tr>
@@ -250,10 +260,11 @@
         </thead>
         <tbody>
         <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
-        <tr th:each="row : ${auditTrail}">
+        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
             <td th:text="${row.dateTime}">-</td>
             <td th:text="${row.userId}">-</td>
-            <td th:text="${row.userName}">-</td>            <td th:text="${row.actionMode}">-</td>
+            <td th:text="${row.userName}">-</td>
+            <td th:text="${row.actionMode}">-</td>
             <td th:text="${row.activity}">-</td>
             <td th:text="${row.profileId}">-</td>
             <td th:text="${row.profileName}">-</td>
```

## config/id/sit/templates/ONFX001_PDF.html

```diff
diff --git a/config/id/sit/templates/ONFX001_PDF.html b/config/id/sit/templates/ONFX001_PDF.html
--- a/config/id/sit/templates/ONFX001_PDF.html
+++ b/config/id/sit/templates/ONFX001_PDF.html
@@ -2,7 +2,7 @@
 <html xmlns:th="http://www.thymeleaf.org">
 <head>
     <meta charset="UTF-8" />
-    <title>FX ONLINE REPORT</title>
+    <title>ONLINE FX REPORT</title>
     <style>
         @page {
             size: A4 landscape;
@@ -15,14 +15,16 @@
 
         body {
             font-family: Arial, sans-serif;
-            font-size: 9px;
+            font-size: 13px;
             margin: 0;
         }
 
         #page-footer {
             position: running(page-footer);
-            font-size: 8px;
+            font-size: 10px;
             padding-top: 8px;
+            font-weight: bold;
+            font-style: italic;
         }
 
         #page-footer .footer-box {
@@ -85,13 +87,13 @@
         }
 
         .logo {
-            width: 105px;
+            width: 145px;
             height: auto;
         }
 
         .title {
             text-align: center;
-            font-size: 14px;
+            font-size: 18px;
             font-weight: bold;
         }
 
@@ -119,8 +121,12 @@
         }
 
         .field-label {
-            width: 38%;
-            font-weight: bold;
+            width: 31%;
+        }
+
+        .field-label:after {
+            content: ":";
+            float: right;
         }
 
         .lower-grid {
@@ -139,22 +145,24 @@
         table.audit-table {
             width: 100%;
             border-collapse: collapse;
+            table-layout: fixed;
             -fs-table-paginate: paginate;
         }
 
         table.audit-table th {
-            background-color: #E30613;
+            background-color: #ff0000;
             color: white;
             padding: 6px 3px;
-            text-align: left;
-            font-size: 8px;
-            border: 1px solid #E30613;
+            text-align: center;
+            font-size: 10px;
+            border: 1px solid #000;
         }
 
         table.audit-table td {
-            border: 1px solid #ccc;
-            padding: 4px 3px;
-            font-size: 8px;
+            border: 1px solid #000;
+            padding: 7px 3px;
+            word-wrap: break-word;
+            font-size: 10px;
             vertical-align: top;
         }
 
@@ -193,9 +201,9 @@
 <div class="header">
     <table class="header-table">
         <tr>
-            <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
             <td style="width: 60%;">
-                <div class="title">FX ONLINE REPORT</div>
+                <div class="title">ONLINE FX REPORT</div>
             </td>
             <td style="width: 20%;"></td>
         </tr>
@@ -203,38 +211,40 @@
 </div>
 
 <table class="detail-grid">
+    <tbody>
     <tr>
         <td><table class="field-table">
-            <tr><td class="field-label">Value Date</td><td th:text="${trade.valueDate ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
             <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
-            <tr><td class="field-label">OCBC reference no.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Your reference</td><td th:text="${trade.transactionId ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
         </table></td>
         <td><table class="field-table">
-            <tr><td class="field-label">Deposited to account no.</td><td th:text="${deposit}">-</td></tr>
-            <tr><td class="field-label">Deposited to account name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
+            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
             <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
             <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
-            <tr><td class="field-label">You buy</td><td th:text="${buy}">-</td></tr>
-            <tr><td class="field-label">You sell</td><td th:text="${sell}">-</td></tr>
-            <tr><td class="field-label">Deduct account no.</td><td th:text="${deduct}">-</td></tr>
-            <tr><td class="field-label">Deduct account name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Remarks for payee</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
+            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
+            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
+            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
         </table></td>
     </tr>
+    </tbody>
 </table>
 
 <div class="page-break">
     <div class="header">
         <table class="header-table">
             <tr>
-                <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAMIAAAA5CAMAAABTagTZAAAASFBMVEX////7/Pv04d7x0dHqr7HdjI/abXLjXGLlnqHQKjLaCRTiBRLlkZS6O0LQGiTTS1HgoqPVWmLzwLy8HyfMOkPjbHDwvsHgfYLM+g9DAAAGO0lEQVRo3u1aC2/rKgyOgaSFZKRZ2/X//9PLGxtwO+noaKvusTRpXXn489tm0/SP/tFfJYCf5uBPAQip5uV0WmYlxbuBAc//WZu1kNHbe6EAkHrtSKs3AgEf65CsfA/vcFwC2DGGdX8HcwLxAQDCMBjM78cAyqzaYZArh+HyqzE41lWweffLxmLYOIeAeASkX5kr4pqwDsjWb7IYt7N7IoKI4WAxnJkLxWKNN0BjDsHAdOd+XsOi1VzROerjhmm5jO0VxJFusAtj0TK7gMegOQxrt9uLVpEQYEc43aE7djKjRYbQC0oLIIL2lmHxbqsGcgJR2HiKofdpkF0MM30agWXI6BCC+24nLMKlCzEuyHeydECRHoTl4pImWx3aZbRyB8qDGMkkIlXDa6xAd+yjzQtVBCgHqirCChC7Ep6Ubjm84K3j4+MRIytt2JiBg+CEUPxMmxcrAic2qK4oQlchgmjEbL6DgGpLsqlGshCMeqbAQDOGoKJmsl1r8cwKZoTgvrJUMQgu4a8Hr4UsZBoFOCFNyXu1hOARS4zgiNMT3mrLN3ChgqNXbHn3jVsVopIqHzzJI38ftQ0zB99rEMWUtM3swn3w2oDlhjVBpV324nrKKulI6e4OOKM/7WFVMs24oEBIgEtSEpg1v1yHzZslEuoY9NbkjrnYxpqILdzyF7OpAJLacY44GpymVIrRvxboIbjv8qEeYAVk7Fe5wqydMy8YajEsjIEUTjk3VOaQylBOMQKzuK5ntOjLrCn2txAgMyNIIMAsO+dEQTceKLbCjXLuCxDk60y1XoqLjphWqic0uaKctVU/85/IKmVlDSUIAmQIQQBLRYB3C6smCsH/qHssX3y17RQeejeNPAarIZphcXLiWD6CmQINJvShWQUjCFDSuBd7wd8IfWpzs5LxTK+KPRiCT31eEehaQJEkKrVI+5gayhrzQSU7sxHTmBoIxb8U9ovHi3r2tNr7JbixuqvEq529IjRahYJSDKv5/EYJGK6qlbvm6vQMwVh7vVpq++W7V12vz7DGOBShGs8W41r+GWsB5YAYsiUBRCjrZ6sp5eBuH6e2W1Baxf8cQTE4c5p9lSEfSRS7xCanWgiKPz+f6Jwm5zXFXT+EkMwu57X9OYIJV9YmNlVzzOoGm6DkINyAPXGraCR3PVOpBsiPb0KYcAkkwNrNFRquDWsEzGuBPxFp4fISQlNNOq/8thYmXG3OPs6YgEKdDPYFVCckdyaAiBayL5xrFGC5KC57CoQSI5Q79St3xgWQzkZg7y6coJEFLtZS/MsRqTVzyOB8DnzpkW1eKB2aqz8KPC4iZ8LFoEFp2KOofCE9HzEvZIG1Ai5NhNdPDmSGc4YuO+fcZlFeXF5ogTjUggtoJDq8KIm9ZDDaKtfqMiTY2s6SRSCH2bmpMLLqacteN2ei8zvcYlUIZCCQqugSo2j6rzVSqOuKVkmz6/oSMYZQ98uaGJouTNpLo3htEFn0e4GAnbn4b00odZ4AqMezzYTiQO2s66xSMO4hoGq7FvkVA/je0lA9gGApM0sUdWRO6mzEnEU6XtWVW6s/ne8VezXwzpCK5CWZ3djPvHnu+wVnEoWYSRrpfovZ4Chl9i8pP3Gjm41f4b9tobXLXRtAm+TRWDpYGr7ZHhJdMVM17OheRMVZ6LSu7mWn4CtycnigP5IllvTOkvbOSc6Kn34QDLh4KJRKapdg6Cl463llaRuHAkKnJxOMFPf6MeBAlFQNhZIrdw9XdOeDu+BAKYWdwjyZI5X72SG1IVEJxNxRGIWLbtzYJsp5rOg704tSaciJH4XVOclYD2ZrHLotQjz782gS2KXi0aiufUwZT161ANaQkKXDYCqcYwG55GYoMdqzfcHVa3pUD9H5t6kwhxCOJuq3wjSDigOeBRe0dRR0/esFWrIPH0mAvkLUB6Megp1FZxMCh2vDPJI4DC9RsC+GILabS+v2Oku+IAMhl6tfdCh0jpCEBPtKJOerv+LGv+SDfI2A5Q+9oT2pKQcpp/1vD/6lbkpPbU9v4CfQScGvqvafJ2fTzxBo8Q7/AABsOucfO38bgRinKi4G/E5CI+LiBG/37zwufN1KbjP6IeEdnKAHIqRy5ML0T3Pyp0B+moH/Bf0HZAGwhrhmcxgAAAAASUVORK5CYII=" alt="OCBC" /></td>
                 <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                 <td style="width: 20%;"></td>
             </tr>
         </table>
     </div>
-    <div class="audit-bank-ref" th:text="|OCBC reference no. : ${trade.bankRef ?: '-'}    Your reference : ${trade.transactionId ?: '-'}|">OCBC reference no. : -</div>
+    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
     <table class="audit-table">
         <thead>
         <tr>
@@ -250,10 +260,11 @@
         </thead>
         <tbody>
         <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
-        <tr th:each="row : ${auditTrail}">
+        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
             <td th:text="${row.dateTime}">-</td>
             <td th:text="${row.userId}">-</td>
-            <td th:text="${row.userName}">-</td>            <td th:text="${row.actionMode}">-</td>
+            <td th:text="${row.userName}">-</td>
+            <td th:text="${row.actionMode}">-</td>
             <td th:text="${row.activity}">-</td>
             <td th:text="${row.profileId}">-</td>
             <td th:text="${row.profileName}">-</td>
```

## config/id/uat/templates/ONFX001_PDF.html

```diff
diff --git a/config/id/uat/templates/ONFX001_PDF.html b/config/id/uat/templates/ONFX001_PDF.html
--- a/config/id/uat/templates/ONFX001_PDF.html
+++ b/config/id/uat/templates/ONFX001_PDF.html
@@ -2,7 +2,7 @@
 <html xmlns:th="http://www.thymeleaf.org">
 <head>
     <meta charset="UTF-8" />
-    <title>FX ONLINE REPORT</title>
+    <title>ONLINE FX REPORT</title>
     <style>
         @page {
             size: A4 landscape;
@@ -15,14 +15,16 @@
 
         body {
             font-family: Arial, sans-serif;
-            font-size: 9px;
+            font-size: 13px;
             margin: 0;
         }
 
         #page-footer {
             position: running(page-footer);
-            font-size: 8px;
+            font-size: 10px;
             padding-top: 8px;
+            font-weight: bold;
+            font-style: italic;
         }
 
         #page-footer .footer-box {
@@ -85,13 +87,13 @@
         }
 
         .logo {
-            width: 105px;
+            width: 145px;
             height: auto;
         }
 
         .title {
             text-align: center;
-            font-size: 14px;
+            font-size: 18px;
             font-weight: bold;
         }
 
@@ -119,8 +121,12 @@
         }
 
         .field-label {
-            width: 38%;
-            font-weight: bold;
+            width: 31%;
+        }
+
+        .field-label:after {
+            content: ":";
+            float: right;
         }
 
         .lower-grid {
@@ -139,22 +145,24 @@
         table.audit-table {
             width: 100%;
             border-collapse: collapse;
+            table-layout: fixed;
             -fs-table-paginate: paginate;
         }
 
         table.audit-table th {
-            background-color: #E30613;
+            background-color: #ff0000;
             color: white;
             padding: 6px 3px;
-            text-align: left;
-            font-size: 8px;
-            border: 1px solid #E30613;
+            text-align: center;
+            font-size: 10px;
+            border: 1px solid #000;
         }
 
         table.audit-table td {
-            border: 1px solid #ccc;
-            padding: 4px 3px;
-            font-size: 8px;
+            border: 1px solid #000;
+            padding: 7px 3px;
+            word-wrap: break-word;
+            font-size: 10px;
             vertical-align: top;
         }
 
@@ -193,9 +201,9 @@
 <div class="header">
     <table class="header-table">
         <tr>
-            <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
             <td style="width: 60%;">
-                <div class="title">FX ONLINE REPORT</div>
+                <div class="title">ONLINE FX REPORT</div>
             </td>
             <td style="width: 20%;"></td>
         </tr>
@@ -203,38 +211,40 @@
 </div>
 
 <table class="detail-grid">
+    <tbody>
     <tr>
         <td><table class="field-table">
-            <tr><td class="field-label">Value Date</td><td th:text="${trade.valueDate ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
             <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
-            <tr><td class="field-label">OCBC reference no.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Your reference</td><td th:text="${trade.transactionId ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
         </table></td>
         <td><table class="field-table">
-            <tr><td class="field-label">Deposited to account no.</td><td th:text="${deposit}">-</td></tr>
-            <tr><td class="field-label">Deposited to account name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
+            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
             <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
             <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
-            <tr><td class="field-label">You buy</td><td th:text="${buy}">-</td></tr>
-            <tr><td class="field-label">You sell</td><td th:text="${sell}">-</td></tr>
-            <tr><td class="field-label">Deduct account no.</td><td th:text="${deduct}">-</td></tr>
-            <tr><td class="field-label">Deduct account name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
-            <tr><td class="field-label">Remarks for payee</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
+            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
+            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
+            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
+            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
         </table></td>
     </tr>
+    </tbody>
 </table>
 
 <div class="page-break">
     <div class="header">
         <table class="header-table">
             <tr>
-                <td style="width: 20%;"><img class="logo" src="ocbc_main_logo.png" alt="OCBC"></img></td>
+                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
                 <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                 <td style="width: 20%;"></td>
             </tr>
         </table>
     </div>
-    <div class="audit-bank-ref" th:text="|OCBC reference no. : ${trade.bankRef ?: '-'}    Your reference : ${trade.transactionId ?: '-'}|">OCBC reference no. : -</div>
+    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
     <table class="audit-table">
         <thead>
         <tr>
@@ -250,10 +260,11 @@
         </thead>
         <tbody>
         <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
-        <tr th:each="row : ${auditTrail}">
+        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
             <td th:text="${row.dateTime}">-</td>
             <td th:text="${row.userId}">-</td>
-            <td th:text="${row.userName}">-</td>            <td th:text="${row.actionMode}">-</td>
+            <td th:text="${row.userName}">-</td>
+            <td th:text="${row.actionMode}">-</td>
             <td th:text="${row.activity}">-</td>
             <td th:text="${row.profileId}">-</td>
             <td th:text="${row.profileName}">-</td>
```

# Copy-ready

## ms-report-model/src/main/java/com/ocbc/ms/report/model/dto/id/OnfxReportData.java

```java
package com.ocbc.ms.report.model.dto.id;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OnfxReportData implements Serializable {
    private Trade trade;
    private List<Event> auditTrail;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Event implements Serializable {
        private OffsetDateTime activityTime;
        private String executorLoginId;
        private String ownerUserName;
        private String activityStatusCode;
        private String description;
        private String action;
        private String ownerUserId;
        private String ownerLoginId;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Trade implements Serializable {
        private UUID id;
        private String bankRef;
        private String transactionId;
        private String valueDate;
        private String status;
        private String buyCcy;
        private String sellCcy;
        private BigDecimal buyAmount;
        private BigDecimal sellAmount;
        private BigDecimal customerRate;
        private String debitAcc;
        private String debitAccName;
        private String creditAcc;
        private String creditAccName;
        private String remarks;
    }
}
```

## ms-report-core/src/main/java/com/ocbc/ms/report/service/id/OnfxReportService.java

```java
package com.ocbc.ms.report.service.id;

import com.ocbc.ms.core.exception.GenericBadException;
import com.ocbc.ms.report.constant.id.DateFormat;
import com.ocbc.ms.report.model.dto.ReportRequestDTO;
import com.ocbc.ms.report.model.dto.ReportResultDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocbc.ms.report.model.dto.id.OnfxReportData;
import com.ocbc.ms.report.model.enums.ReportErrorCode;
import com.ocbc.ms.report.model.enums.ReportStatus;
import com.ocbc.ms.report.service.ITransactionReportService;
import com.ocbc.ms.report.service.id.generate_report.GenerateReportThymeleafService;
import com.ocbc.ms.utility.core.service.RequestSynchronizationManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Objects;

import static com.ocbc.ms.report.service.id.LftReportFormatter.*;

@Service(OnfxReportService.TEMPLATE)
@RequiredArgsConstructor
public class OnfxReportService implements ITransactionReportService {
    static final String TEMPLATE = "ONFX001_PDF";

    private final ObjectMapper objectMapper;
    private final GenerateReportThymeleafService renderer;
    private final RequestSynchronizationManager caller;

    @Override
    public ReportResultDTO generateReport(ReportRequestDTO request) {
        OnfxReportData data;
        try {
            data = objectMapper.convertValue(request.getData(), OnfxReportData.class);
        } catch (IllegalArgumentException ex) {
            throw new GenericBadException(ReportErrorCode.INVALID_INPUT, "Invalid ONFX report data");
        }
        if (data == null || data.getTrade() == null || data.getTrade().getId() == null || data.getAuditTrail() == null) {
            throw new GenericBadException(ReportErrorCode.INVALID_INPUT, "Trade and audit trail are required");
        }
        var trade = data.getTrade();
        var events = data.getAuditTrail();
        Context view = new Context();
        view.setVariable("trade", trade);
        view.setVariable("valueDate", valueDate(trade.getValueDate()));
        String ref = trade.getBankRef();
        view.setVariable("customerRef", ref != null && ref.matches("BVONFX[0-9]+")
                ? ref.substring("BVONFX".length()) : displayValue(trade.getTransactionId()));
        view.setVariable("status", "SUCCESS".equals(trade.getStatus()) ? "Completed" : formatTransactionStatus(trade.getStatus()));
        view.setVariable("deposit", formatAccount(trade.getCreditAcc(), trade.getBuyCcy()));
        view.setVariable("deduct", displayValue(trade.getDebitAcc()) + " " + displayValue(trade.getSellCcy()));
        view.setVariable("buy", formatAmount(trade.getBuyCcy(), trade.getBuyAmount()));
        view.setVariable("sell", formatAmount(trade.getSellCcy(), trade.getSellAmount()));
        view.setVariable("rate", trade.getCustomerRate() == null ? "-"
                : new DecimalFormat("#,##0.00################", DecimalFormatSymbols.getInstance(Locale.US))
                        .format(trade.getCustomerRate()));
        view.setVariable("printedBy", displayValue(caller.getLoginId()));
        view.setVariable("printedDateTime", formatPrintedDateTime(OffsetDateTime.now(ZoneId.of(DateFormat.TIMEZONE))));
        view.setVariable("auditTrail", events.stream().filter(Objects::nonNull)
                .sorted(Comparator.comparing(OnfxReportData.Event::getActivityTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(OnfxReportService::auditRow).toList());
        return ReportResultDTO.builder().id(request.getId()).requestId(request.getId())
                .status(ReportStatus.SUCCESS).result(renderer.generateReportPDF(view, TEMPLATE)).build();
    }

    private static String valueDate(String value) {
        if (value == null || value.isBlank()) return "-";
        try {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
                    .format(DateTimeFormatter.ofPattern("d-MMM-yy", Locale.ENGLISH));
        } catch (DateTimeParseException ignored) {
            return value;
        }
    }

    private static AuditRow auditRow(OnfxReportData.Event item) {
        String mode = displayValue(item.getActivityStatusCode());
        String activity = displayValue(item.getDescription());
        String status = "-";
        if (activity.startsWith("FX_ONLINE ")) {
            String outcome = activity.substring("FX_ONLINE ".length()).trim();
            status = "SUCCESS".equals(outcome) ? "Completed" : formatTransactionStatus(outcome);
            activity = displayValue(item.getAction());
        } else if ("NEW".equals(mode) || "TICKED".equals(mode)) {
            status = "Saved";
        } else if ("APPROVE".equals(mode)) {
            status = "Completed";
        }
        return new AuditRow(formatAuditDateTime(item.getActivityTime()), displayValue(item.getExecutorLoginId()),
                displayValue(item.getOwnerUserName()), mode, activity,
                displayValue(item.getOwnerUserId()), displayValue(item.getOwnerLoginId()), status);
    }

    public record AuditRow(String dateTime, String userId, String userName, String actionMode, String activity,
                           String profileId, String profileName, String status) {}
}
```

## config/id/local/templates/ONFX001_PDF.html

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>ONLINE FX REPORT</title>
    <style>
        @page {
            size: A4 landscape;
            margin: 1.5cm 1.4cm 2.4cm 1.4cm;

            @bottom-center {
                content: element(page-footer);
            }
        }

        body {
            font-family: Arial, sans-serif;
            font-size: 13px;
            margin: 0;
        }

        #page-footer {
            position: running(page-footer);
            font-size: 10px;
            padding-top: 8px;
            font-weight: bold;
            font-style: italic;
        }

        #page-footer .footer-box {
            border: 1px solid #000;
            padding: 5px 8px;
        }

        #page-footer .footer-table {
            width: 100%;
            border: none;
        }

        #page-footer .footer-table td {
            border: none;
            padding: 2px 0;
            vertical-align: top;
        }

        #page-footer .footer-label {
            width: 70px;
        }

        #page-footer .page-info {
            text-align: right;
            white-space: nowrap;
        }

        #page-footer .page-current:after {
            content: counter(page);
            margin: 0 8px;
        }

        #page-footer .page-of:after {
            content: "of";
        }

        #page-footer .page-total:after {
            content: counter(pages);
            margin-left: 8px;
        }

        #page-footer .disclaimer {
            font-style: italic;
            font-size: 7px;
            margin-top: 5px;
        }

        .header {
            margin-bottom: 18px;
        }

        .header-table {
            width: 100%;
            border: none;
        }

        .header-table td {
            border: none;
            vertical-align: middle;
        }

        .logo {
            width: 145px;
            height: auto;
        }

        .title {
            text-align: center;
            font-size: 18px;
            font-weight: bold;
        }

        .detail-grid,
        .lower-grid {
            width: 100%;
            border-collapse: collapse;
        }

        .detail-grid > tbody > tr > td,
        .lower-grid > tbody > tr > td {
            width: 50%;
            vertical-align: top;
            padding: 0 12px 0 0;
        }

        .field-table {
            width: 100%;
            border-collapse: collapse;
        }

        .field-table td {
            padding: 5px 3px;
            vertical-align: top;
        }

        .field-label {
            width: 31%;
        }

        .field-label:after {
            content: ":";
            float: right;
        }

        .lower-grid {
            margin-top: 12px;
        }

        .page-break {
            page-break-before: always;
        }

        .audit-bank-ref {
            margin: 0 0 12px;
            font-weight: bold;
        }

        table.audit-table {
            width: 100%;
            border-collapse: collapse;
            table-layout: fixed;
            -fs-table-paginate: paginate;
        }

        table.audit-table th {
            background-color: #ff0000;
            color: white;
            padding: 6px 3px;
            text-align: center;
            font-size: 10px;
            border: 1px solid #000;
        }

        table.audit-table td {
            border: 1px solid #000;
            padding: 7px 3px;
            word-wrap: break-word;
            font-size: 10px;
            vertical-align: top;
        }

        table.audit-table thead {
            display: table-header-group;
        }

        table.audit-table tbody tr {
            page-break-inside: avoid;
        }
    </style>
</head>
<body>
<div id="page-footer">
    <div class="footer-box">
        <table class="footer-table">
            <tr>
                <td class="footer-label">Printed By :</td>
                <td th:text="${printedBy}">Unknown</td>
                <td rowspan="2" class="page-info">
                    <span>Page</span>
                    <span class="page-current"></span>
                    <span class="page-of"></span>
                    <span class="page-total"></span>
                </td>
            </tr>
            <tr>
                <td class="footer-label">Printed On :</td>
                <td th:text="${printedDateTime}">-</td>
            </tr>
        </table>
    </div>
    <div class="disclaimer">This is computer-generated and does not require Bank's signature</div>
</div>

<div class="header">
    <table class="header-table">
        <tr>
            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
            <td style="width: 60%;">
                <div class="title">ONLINE FX REPORT</div>
            </td>
            <td style="width: 20%;"></td>
        </tr>
    </table>
</div>

<table class="detail-grid">
    <tbody>
    <tr>
        <td><table class="field-table">
            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
            <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
        </table></td>
        <td><table class="field-table">
            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
            <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
        </table></td>
    </tr>
    </tbody>
</table>

<div class="page-break">
    <div class="header">
        <table class="header-table">
            <tr>
                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
                <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                <td style="width: 20%;"></td>
            </tr>
        </table>
    </div>
    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
    <table class="audit-table">
        <thead>
        <tr>
            <th>Date/Time</th>
            <th>User ID</th>
            <th>User Name</th>
            <th>Action Mode</th>
            <th>Activity</th>
            <th>Profile ID</th>
            <th>Profile Name</th>
            <th>Status</th>
        </tr>
        </thead>
        <tbody>
        <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
            <td th:text="${row.dateTime}">-</td>
            <td th:text="${row.userId}">-</td>
            <td th:text="${row.userName}">-</td>
            <td th:text="${row.actionMode}">-</td>
            <td th:text="${row.activity}">-</td>
            <td th:text="${row.profileId}">-</td>
            <td th:text="${row.profileName}">-</td>
            <td th:text="${row.status}">-</td>
        </tr>
        </tbody>
    </table>
</div>
</body>
</html>
```

## config/id/sit/templates/ONFX001_PDF.html

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>ONLINE FX REPORT</title>
    <style>
        @page {
            size: A4 landscape;
            margin: 1.5cm 1.4cm 2.4cm 1.4cm;

            @bottom-center {
                content: element(page-footer);
            }
        }

        body {
            font-family: Arial, sans-serif;
            font-size: 13px;
            margin: 0;
        }

        #page-footer {
            position: running(page-footer);
            font-size: 10px;
            padding-top: 8px;
            font-weight: bold;
            font-style: italic;
        }

        #page-footer .footer-box {
            border: 1px solid #000;
            padding: 5px 8px;
        }

        #page-footer .footer-table {
            width: 100%;
            border: none;
        }

        #page-footer .footer-table td {
            border: none;
            padding: 2px 0;
            vertical-align: top;
        }

        #page-footer .footer-label {
            width: 70px;
        }

        #page-footer .page-info {
            text-align: right;
            white-space: nowrap;
        }

        #page-footer .page-current:after {
            content: counter(page);
            margin: 0 8px;
        }

        #page-footer .page-of:after {
            content: "of";
        }

        #page-footer .page-total:after {
            content: counter(pages);
            margin-left: 8px;
        }

        #page-footer .disclaimer {
            font-style: italic;
            font-size: 7px;
            margin-top: 5px;
        }

        .header {
            margin-bottom: 18px;
        }

        .header-table {
            width: 100%;
            border: none;
        }

        .header-table td {
            border: none;
            vertical-align: middle;
        }

        .logo {
            width: 145px;
            height: auto;
        }

        .title {
            text-align: center;
            font-size: 18px;
            font-weight: bold;
        }

        .detail-grid,
        .lower-grid {
            width: 100%;
            border-collapse: collapse;
        }

        .detail-grid > tbody > tr > td,
        .lower-grid > tbody > tr > td {
            width: 50%;
            vertical-align: top;
            padding: 0 12px 0 0;
        }

        .field-table {
            width: 100%;
            border-collapse: collapse;
        }

        .field-table td {
            padding: 5px 3px;
            vertical-align: top;
        }

        .field-label {
            width: 31%;
        }

        .field-label:after {
            content: ":";
            float: right;
        }

        .lower-grid {
            margin-top: 12px;
        }

        .page-break {
            page-break-before: always;
        }

        .audit-bank-ref {
            margin: 0 0 12px;
            font-weight: bold;
        }

        table.audit-table {
            width: 100%;
            border-collapse: collapse;
            table-layout: fixed;
            -fs-table-paginate: paginate;
        }

        table.audit-table th {
            background-color: #ff0000;
            color: white;
            padding: 6px 3px;
            text-align: center;
            font-size: 10px;
            border: 1px solid #000;
        }

        table.audit-table td {
            border: 1px solid #000;
            padding: 7px 3px;
            word-wrap: break-word;
            font-size: 10px;
            vertical-align: top;
        }

        table.audit-table thead {
            display: table-header-group;
        }

        table.audit-table tbody tr {
            page-break-inside: avoid;
        }
    </style>
</head>
<body>
<div id="page-footer">
    <div class="footer-box">
        <table class="footer-table">
            <tr>
                <td class="footer-label">Printed By :</td>
                <td th:text="${printedBy}">Unknown</td>
                <td rowspan="2" class="page-info">
                    <span>Page</span>
                    <span class="page-current"></span>
                    <span class="page-of"></span>
                    <span class="page-total"></span>
                </td>
            </tr>
            <tr>
                <td class="footer-label">Printed On :</td>
                <td th:text="${printedDateTime}">-</td>
            </tr>
        </table>
    </div>
    <div class="disclaimer">This is computer-generated and does not require Bank's signature</div>
</div>

<div class="header">
    <table class="header-table">
        <tr>
            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
            <td style="width: 60%;">
                <div class="title">ONLINE FX REPORT</div>
            </td>
            <td style="width: 20%;"></td>
        </tr>
    </table>
</div>

<table class="detail-grid">
    <tbody>
    <tr>
        <td><table class="field-table">
            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
            <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
        </table></td>
        <td><table class="field-table">
            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
            <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
        </table></td>
    </tr>
    </tbody>
</table>

<div class="page-break">
    <div class="header">
        <table class="header-table">
            <tr>
                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
                <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                <td style="width: 20%;"></td>
            </tr>
        </table>
    </div>
    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
    <table class="audit-table">
        <thead>
        <tr>
            <th>Date/Time</th>
            <th>User ID</th>
            <th>User Name</th>
            <th>Action Mode</th>
            <th>Activity</th>
            <th>Profile ID</th>
            <th>Profile Name</th>
            <th>Status</th>
        </tr>
        </thead>
        <tbody>
        <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
            <td th:text="${row.dateTime}">-</td>
            <td th:text="${row.userId}">-</td>
            <td th:text="${row.userName}">-</td>
            <td th:text="${row.actionMode}">-</td>
            <td th:text="${row.activity}">-</td>
            <td th:text="${row.profileId}">-</td>
            <td th:text="${row.profileName}">-</td>
            <td th:text="${row.status}">-</td>
        </tr>
        </tbody>
    </table>
</div>
</body>
</html>
```

## config/id/uat/templates/ONFX001_PDF.html

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>ONLINE FX REPORT</title>
    <style>
        @page {
            size: A4 landscape;
            margin: 1.5cm 1.4cm 2.4cm 1.4cm;

            @bottom-center {
                content: element(page-footer);
            }
        }

        body {
            font-family: Arial, sans-serif;
            font-size: 13px;
            margin: 0;
        }

        #page-footer {
            position: running(page-footer);
            font-size: 10px;
            padding-top: 8px;
            font-weight: bold;
            font-style: italic;
        }

        #page-footer .footer-box {
            border: 1px solid #000;
            padding: 5px 8px;
        }

        #page-footer .footer-table {
            width: 100%;
            border: none;
        }

        #page-footer .footer-table td {
            border: none;
            padding: 2px 0;
            vertical-align: top;
        }

        #page-footer .footer-label {
            width: 70px;
        }

        #page-footer .page-info {
            text-align: right;
            white-space: nowrap;
        }

        #page-footer .page-current:after {
            content: counter(page);
            margin: 0 8px;
        }

        #page-footer .page-of:after {
            content: "of";
        }

        #page-footer .page-total:after {
            content: counter(pages);
            margin-left: 8px;
        }

        #page-footer .disclaimer {
            font-style: italic;
            font-size: 7px;
            margin-top: 5px;
        }

        .header {
            margin-bottom: 18px;
        }

        .header-table {
            width: 100%;
            border: none;
        }

        .header-table td {
            border: none;
            vertical-align: middle;
        }

        .logo {
            width: 145px;
            height: auto;
        }

        .title {
            text-align: center;
            font-size: 18px;
            font-weight: bold;
        }

        .detail-grid,
        .lower-grid {
            width: 100%;
            border-collapse: collapse;
        }

        .detail-grid > tbody > tr > td,
        .lower-grid > tbody > tr > td {
            width: 50%;
            vertical-align: top;
            padding: 0 12px 0 0;
        }

        .field-table {
            width: 100%;
            border-collapse: collapse;
        }

        .field-table td {
            padding: 5px 3px;
            vertical-align: top;
        }

        .field-label {
            width: 31%;
        }

        .field-label:after {
            content: ":";
            float: right;
        }

        .lower-grid {
            margin-top: 12px;
        }

        .page-break {
            page-break-before: always;
        }

        .audit-bank-ref {
            margin: 0 0 12px;
            font-weight: bold;
        }

        table.audit-table {
            width: 100%;
            border-collapse: collapse;
            table-layout: fixed;
            -fs-table-paginate: paginate;
        }

        table.audit-table th {
            background-color: #ff0000;
            color: white;
            padding: 6px 3px;
            text-align: center;
            font-size: 10px;
            border: 1px solid #000;
        }

        table.audit-table td {
            border: 1px solid #000;
            padding: 7px 3px;
            word-wrap: break-word;
            font-size: 10px;
            vertical-align: top;
        }

        table.audit-table thead {
            display: table-header-group;
        }

        table.audit-table tbody tr {
            page-break-inside: avoid;
        }
    </style>
</head>
<body>
<div id="page-footer">
    <div class="footer-box">
        <table class="footer-table">
            <tr>
                <td class="footer-label">Printed By :</td>
                <td th:text="${printedBy}">Unknown</td>
                <td rowspan="2" class="page-info">
                    <span>Page</span>
                    <span class="page-current"></span>
                    <span class="page-of"></span>
                    <span class="page-total"></span>
                </td>
            </tr>
            <tr>
                <td class="footer-label">Printed On :</td>
                <td th:text="${printedDateTime}">-</td>
            </tr>
        </table>
    </div>
    <div class="disclaimer">This is computer-generated and does not require Bank's signature</div>
</div>

<div class="header">
    <table class="header-table">
        <tr>
            <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
            <td style="width: 60%;">
                <div class="title">ONLINE FX REPORT</div>
            </td>
            <td style="width: 20%;"></td>
        </tr>
    </table>
</div>

<table class="detail-grid">
    <tbody>
    <tr>
        <td><table class="field-table">
            <tr><td class="field-label">Value Date</td><td th:text="${valueDate}">-</td></tr>
            <tr><td class="field-label">Status</td><td th:text="${status}">-</td></tr>
            <tr><td class="field-label">Bank Ref No.</td><td th:text="${trade.bankRef ?: '-'}">-</td></tr>
            <tr><td class="field-label">Customer Ref No.</td><td th:text="${customerRef}">-</td></tr>
        </table></td>
        <td><table class="field-table">
            <tr><td class="field-label">Debit A/C No.</td><td th:text="${deduct}">-</td></tr>
            <tr><td class="field-label">Debit A/C Name</td><td th:text="${trade.debitAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Currency Pair</td><td th:text="${(trade.buyCcy ?: '-') + '/' + (trade.sellCcy ?: '-')}">-</td></tr>
            <tr><td class="field-label">Rate</td><td th:text="${rate}">-</td></tr>
            <tr><td class="field-label">Bank Buy</td><td th:text="${sell}">-</td></tr>
            <tr><td class="field-label">Bank Sell</td><td th:text="${buy}">-</td></tr>
            <tr><td class="field-label">Credit A/C No.</td><td th:text="${deposit}">-</td></tr>
            <tr><td class="field-label">Credit A/C Name</td><td th:text="${trade.creditAccName ?: '-'}">-</td></tr>
            <tr><td class="field-label">Payment</td><td th:text="${trade.remarks ?: '-'}">-</td></tr>
        </table></td>
    </tr>
    </tbody>
</table>

<div class="page-break">
    <div class="header">
        <table class="header-table">
            <tr>
                <td style="width: 20%;"><img class="logo" src="data:image/png;base64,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" alt="OCBC" /></td>
                <td style="width: 60%;"><div class="title">AUDIT TRAIL</div></td>
                <td style="width: 20%;"></td>
            </tr>
        </table>
    </div>
    <div class="audit-bank-ref" th:text="|Bank Ref No. : ${trade.bankRef ?: '-'}|">Bank Ref No. : -</div>
    <table class="audit-table">
        <thead>
        <tr>
            <th>Date/Time</th>
            <th>User ID</th>
            <th>User Name</th>
            <th>Action Mode</th>
            <th>Activity</th>
            <th>Profile ID</th>
            <th>Profile Name</th>
            <th>Status</th>
        </tr>
        </thead>
        <tbody>
        <tr th:if="${#lists.isEmpty(auditTrail)}"><td colspan="8">No audit records</td></tr>
        <tr th:each="row, iter : ${auditTrail}" th:style="${iter.even} ? 'background-color: #ccc;' : ''">
            <td th:text="${row.dateTime}">-</td>
            <td th:text="${row.userId}">-</td>
            <td th:text="${row.userName}">-</td>
            <td th:text="${row.actionMode}">-</td>
            <td th:text="${row.activity}">-</td>
            <td th:text="${row.profileId}">-</td>
            <td th:text="${row.profileName}">-</td>
            <td th:text="${row.status}">-</td>
        </tr>
        </tbody>
    </table>
</div>
</body>
</html>
```

