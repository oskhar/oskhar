# Koreksi struktur node web setelah V4.8

```diff
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/MobileUiService.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/MobileUiService.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/MobileUiService.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/MobileUiService.java
@@ -40,9 +40,7 @@
         Map<Long, MobileUiNode> nodeMap = new HashMap<>(flatNodes.size());
 
         for (MobileUiNode node : flatNodes) {
-            if (node.getChildren() == null) {
-                node.setChildren(new ArrayList<>());
-            }
+            node.setChildren(new ArrayList<>());
             nodeMap.put(node.getId(), node);
         }
 
@@ -59,7 +57,9 @@
         }
 
         return rootNodes;
-    }    private Object traverseDFS(MobileUiNode currentNode, Map<String, Object> dynamicValues, String lang, int level) {
+    }
+
+    private Object traverseDFS(MobileUiNode currentNode, Map<String, Object> dynamicValues, String lang, int level) {
         if (currentNode == null || currentNode.getNodeType() == null) {
             return null;
         }
@@ -107,6 +107,22 @@
     }
 
     public MobileBaseResponse getScreenConfig(String screenCode, String lang, Map<String, Object> dynamicValues) {
+        return getScreenConfig(screenCode, lang, dynamicValues, MobileBaseResponse.class);
+    }
+
+    public <T> T getScreenConfig(String screenCode, String lang, Map<String, Object> dynamicValues, Class<T> type) {
+        return objectMapper.convertValue(render(screenCode, lang, dynamicValues), type);
+    }
+
+    public Map<String, String> getScreenLabels(String screenCode, String lang) {
+        var rendered = render(screenCode, lang, Map.of());
+        if (rendered == null) {
+            throw new IllegalStateException("Missing screen translations: " + screenCode);
+        }
+        return objectMapper.convertValue(rendered, new com.fasterxml.jackson.core.type.TypeReference<Map<String, String>>() {});
+    }
+
+    private Map<String, Object> render(String screenCode, String lang, Map<String, Object> dynamicValues) {
         List<MobileUiNode> allNodes = repository.findByScreenCodeOrderBySortOrderAsc(screenCode);
         if (allNodes.isEmpty()) {
             return null;
@@ -115,6 +131,6 @@
         Map<String, Object> result = new LinkedHashMap<>();
         for (MobileUiNode node: tree)
             result.put(node.getNodeKey(), traverseDFS(node, dynamicValues, lang, 0));
-        return objectMapper.convertValue(result, MobileBaseResponse.class);
+        return result;
     }
 }
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/model/response/WebRolloverTaskDetail.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/model/response/WebRolloverTaskDetail.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/model/response/WebRolloverTaskDetail.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/model/response/WebRolloverTaskDetail.java
@@ -8,6 +8,7 @@
                                     String auditTrailLabel, String backLabel, List<Action> actions) {
     public record Header(String statusCode, String statusLabel, String title, String product,
                          String account, String amount) {}
+    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
     public record Field(String key, String label, String value) {}
     public record Action(String code, String label) {}
 }
diff --git a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/WebRolloverTaskService.java b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/WebRolloverTaskService.java
--- a/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/WebRolloverTaskService.java
+++ b/new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/WebRolloverTaskService.java
@@ -6,8 +6,6 @@
 import com.ocbc.ms.deposit.model.enums.specialrate.TenorTypeOption;
 import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail;
 import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail.Action;
-import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail.Field;
-import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail.Header;
 import lombok.RequiredArgsConstructor;
 import org.apache.commons.lang3.StringUtils;
 import org.springframework.stereotype.Service;
@@ -20,7 +18,6 @@
 import java.util.Locale;
 import java.util.LinkedHashMap;
 import java.util.Map;
-import com.ocbc.ms.deposit.repository.MobileUiNodeRepository;
 import java.util.UUID;
 
 @Service
@@ -28,7 +25,7 @@
 public class WebRolloverTaskService {
     private static final String SCREEN = "web-rollover-detail";
     private final RolloverTaskReader reader;
-    private final MobileUiNodeRepository nodes;
+    private final MobileUiService ui;
 
     public WebRolloverTaskDetail getDetail(RequestHeader header, UUID taskId) {
         var task = reader.read(header, taskId);
@@ -38,19 +35,7 @@
         if (!List.of("en", "id", "zh").contains(locale.getLanguage())) {
             locale = Locale.ENGLISH;
         }
-        var screen = nodes.findByScreenCodeOrderBySortOrderAsc(SCREEN);
-        Map<String, String> labels = new LinkedHashMap<>();
-        for (var node : screen) {
-            var translation = node.translation(locale.getLanguage());
-            Object text = translation == null ? null : translation.get("label");
-            if (!(text instanceof String value) || value.isBlank()) {
-                throw new IllegalStateException("Missing web rollover translation for " + node.getNodeKey());
-            }
-            labels.put(node.getNodeKey(), value);
-        }
-        if (labels.isEmpty()) {
-            throw new IllegalStateException("Missing screen configuration: " + SCREEN);
-        }
+        var labels = ui.getScreenLabels(SCREEN + "-labels", locale.getLanguage());
         var account = detail.getAccount();
         String number = StringUtils.firstNonBlank(detail.getDebitAcctNo(), detail.getBeneficiaryBankName(),
                 account == null ? null : account.getAccountNo());
@@ -69,9 +54,15 @@
         } else if (account != null && payoutNumber != null && payoutNumber.equals(account.getAccountNo())) {
             refName = account.getAccountName();
         }
-        var summary = new Header(task.state(), label(labels, "status.", task.state()), labels.get("title"),
-                display(StringUtils.firstNonBlank(detail.getProdCd(), detail.getProductCode())), join(number, name),
-                amount(detail.getTotalAmount() == null ? detail.getSubsAmount() : detail.getTotalAmount(), currency, locale));
+        Map<String, Object> values = new LinkedHashMap<>();
+        values.put("taskId", taskId);
+        values.put("recordGroupId", task.groupId());
+        values.put("language", locale.getLanguage());
+        values.put("statusCode", task.state());
+        values.put("statusLabel", label(labels, "status.", task.state()));
+        values.put("product", display(StringUtils.firstNonBlank(detail.getProdCd(), detail.getProductCode())));
+        values.put("account", join(number, name));
+        values.put("amount", amount(detail.getTotalAmount() == null ? detail.getSubsAmount() : detail.getTotalAmount(), currency, locale));
         Integer count = detail.getTenor();
         var unit = detail.getTenorType() == null ? detail.getTenorTypeOption() : detail.getTenorType();
         String tenor = "-";
@@ -79,20 +70,20 @@
             String key = unit == TenorTypeOption.MONTHLY ? "months" : "days";
             tenor = labels.get(count == 1 ? key + ".one" : key).replace("{0}", count.toString());
         }
-        Map<String, String> values = Map.of(
-                "tenor", tenor,
-                "startDate", date(detail.getEffectiveDate(), dates),
-                "maturityDate", date(detail.getMaturityDate(), dates),
-                "currentInstruction", instruction(labels, detail.getRolloverType(), payoutNumber, refName),
-                "newInstruction", instruction(labels, detail.getNewRolloverType(), payoutNumber, refName),
-                "bankReference", display(detail.getBankRef()),
-                "submittedBy", display(StringUtils.firstNonBlank(detail.getRequestorName(), detail.getCreateBy())));
-        var fields = screen.stream().filter(node -> "FIELD".equals(node.getNodeType()))
-                .map(node -> new Field(node.getNodeKey(), labels.get(node.getNodeKey()),
-                        display(values.get(node.getValueKey())))).toList();
+        values.put("tenor", tenor);
+        values.put("startDate", date(detail.getEffectiveDate(), dates));
+        values.put("maturityDate", date(detail.getMaturityDate(), dates));
+        values.put("currentInstruction", instruction(labels, detail.getRolloverType(), payoutNumber, refName));
+        values.put("newInstruction", instruction(labels, detail.getNewRolloverType(), payoutNumber, refName));
+        values.put("bankReference", display(detail.getBankRef()));
+        values.put("submittedBy", display(StringUtils.firstNonBlank(detail.getRequestorName(), detail.getCreateBy())));
         var actions = task.actions().stream().map(code -> new Action(code, label(labels, "action.", code))).toList();
-        return new WebRolloverTaskDetail(taskId, task.groupId(), locale.getLanguage(), summary,
-                labels.get("section"), fields, labels.get("audit"), labels.get("back"), actions);
+        values.put("actions", actions);
+        var result = ui.getScreenConfig(SCREEN, locale.getLanguage(), values, WebRolloverTaskDetail.class);
+        if (result == null) {
+            throw new IllegalStateException("Missing screen configuration: " + SCREEN);
+        }
+        return result;
     }
 
     private static String instruction(Map<String, String> labels, RolloverType type, String number, String name) {
diff --git a/new-timedeposit/src/main/resources/db/migration/id/V4.9__structure_web_rollover_ui_nodes.sql b/new-timedeposit/src/main/resources/db/migration/id/V4.9__structure_web_rollover_ui_nodes.sql
new file mode 100644
--- /dev/null
+++ b/new-timedeposit/src/main/resources/db/migration/id/V4.9__structure_web_rollover_ui_nodes.sql
@@ -0,0 +1,48 @@
+-- V4.5 defines an explicit BIGINT primary key. Serialize allocation with other writers.
+LOCK TABLE t_mobile_ui_nodes IN SHARE ROW EXCLUSIVE MODE;
+
+-- Keep dynamic text templates in their own LABEL-only screen.
+UPDATE t_mobile_ui_nodes
+SET screen_code = 'web-rollover-detail-labels'
+WHERE screen_code = 'web-rollover-detail' AND node_type = 'LABEL'
+  AND node_key NOT IN ('title', 'section', 'audit', 'back');
+
+-- Allocate structural nodes above all existing IDs and resolve their parents by local ordinal.
+WITH layout(ord, parent_ord, key, kind, pos, binding) AS (VALUES
+    (1, NULL::integer, 'header',        'OBJECT', 1, NULL::text),
+    (2, NULL,          'fields',        'ARRAY',  3, NULL),
+    (3, 1,             'statusCode',    'VALUE',  2, 'statusCode'),
+    (4, 1,             'statusLabel',   'VALUE',  3, 'statusLabel'),
+    (5, 1,             'product',       'VALUE',  4, 'product'),
+    (6, 1,             'account',       'VALUE',  5, 'account'),
+    (7, 1,             'amount',        'VALUE',  6, 'amount'),
+    (8, NULL,          'taskId',        'VALUE',  6, 'taskId'),
+    (9, NULL,          'recordGroupId', 'VALUE',  7, 'recordGroupId'),
+    (10, NULL,         'language',      'VALUE',  8, 'language'),
+    (11, NULL,         'actions',       'VALUE',  9, 'actions')
+), ids AS (SELECT COALESCE(MAX(id), 0) AS base FROM t_mobile_ui_nodes)
+INSERT INTO t_mobile_ui_nodes (id, parent_id, screen_code, node_key, node_type, sort_order, value_key)
+SELECT base + ord, base + parent_ord, 'web-rollover-detail', key, kind, pos, binding
+FROM layout CROSS JOIN ids;
+
+UPDATE t_mobile_ui_nodes child
+SET parent_id = parent.id, sort_order = 1
+FROM t_mobile_ui_nodes parent
+WHERE child.screen_code = 'web-rollover-detail' AND child.node_key = 'title'
+  AND parent.screen_code = child.screen_code AND parent.node_key = 'header';
+
+-- As in V4.6, FIELD array elements are bound by value_key and have no object key.
+UPDATE t_mobile_ui_nodes child
+SET parent_id = parent.id, node_key = NULL
+FROM t_mobile_ui_nodes parent
+WHERE child.screen_code = 'web-rollover-detail' AND child.node_type = 'FIELD'
+  AND parent.screen_code = child.screen_code AND parent.node_key = 'fields';
+
+UPDATE t_mobile_ui_nodes SET node_key = 'sectionTitle', sort_order = 2
+WHERE screen_code = 'web-rollover-detail' AND node_key = 'section';
+UPDATE t_mobile_ui_nodes SET node_key = 'auditTrailLabel', sort_order = 4
+WHERE screen_code = 'web-rollover-detail' AND node_key = 'audit';
+UPDATE t_mobile_ui_nodes SET node_key = 'backLabel', sort_order = 5
+WHERE screen_code = 'web-rollover-detail' AND node_key = 'back';
+
+SELECT setval(pg_get_serial_sequence('t_mobile_ui_nodes', 'id'), MAX(id)) FROM t_mobile_ui_nodes;
```

## Siap disalin

### new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/MobileUiService.java

```java
package com.ocbc.ms.deposit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocbc.ms.deposit.model.dto.AmountMobileDTO;
import com.ocbc.ms.deposit.model.dto.FooterMobileDTO;
import com.ocbc.ms.deposit.model.dto.HeaderMobileDTO;
import com.ocbc.ms.deposit.model.dto.MobileField;
import com.ocbc.ms.deposit.model.dto.SectionsMobileDTO;
import com.ocbc.ms.deposit.model.enums.DepositApprovalStatus;
import com.ocbc.ms.deposit.model.enums.NodeTypeEnum;
import com.ocbc.ms.deposit.model.response.MobileBaseResponse;
import com.ocbc.ms.deposit.repository.MobileUiNodeRepository;
import com.ocbc.ms.deposit.repository.entity.MobileUiNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MobileUiService {
    private final MobileUiNodeRepository repository;
    private final ObjectMapper objectMapper;
    private String getStringValue(Map<String, Object> map, String key) {
        if (map == null || key == null || !map.containsKey(key) || map.get(key) == null) {
            return null;
        }
        return String.valueOf(map.get(key));
    }
    private List<MobileUiNode> toTree(List<MobileUiNode> flatNodes) {
        if (flatNodes == null || flatNodes.isEmpty())
            return new ArrayList<>();

        Map<Long, MobileUiNode> nodeMap = new HashMap<>(flatNodes.size());

        for (MobileUiNode node : flatNodes) {
            node.setChildren(new ArrayList<>());
            nodeMap.put(node.getId(), node);
        }

        List<MobileUiNode> rootNodes = new ArrayList<>();

        for (MobileUiNode node : flatNodes) {
            Long parentId = node.getParentId();
            if (parentId == null || parentId == 0L || !nodeMap.containsKey(parentId)) {
                rootNodes.add(node);
            } else {
                MobileUiNode parent = nodeMap.get(parentId);
                parent.getChildren().add(node);
            }
        }

        return rootNodes;
    }

    private Object traverseDFS(MobileUiNode currentNode, Map<String, Object> dynamicValues, String lang, int level) {
        if (currentNode == null || currentNode.getNodeType() == null) {
            return null;
        }

        return switch (NodeTypeEnum.valueOf(currentNode.getNodeType())) {
            case OBJECT -> {
                Map<String, Object> result = new LinkedHashMap<>();
                if (currentNode.getChildren() != null) {
                    for (MobileUiNode child : currentNode.getChildren()) {
                        result.put(child.getNodeKey(), traverseDFS(child, dynamicValues, lang, level + 1));
                    }
                }
                yield result;
            }
            case ARRAY -> {
                List<Object> result = new ArrayList<>();
                if (currentNode.getChildren() != null) {
                    for (MobileUiNode child : currentNode.getChildren()) {
                        result.add(traverseDFS(child, dynamicValues, lang, level + 1));
                    }
                }
                yield result;
            }
            case FIELD -> {
                Map<String, Object> translations = currentNode.translation(lang);
                MobileField field = objectMapper.convertValue(translations, MobileField.class);

                yield MobileField.builder()
                        .key(currentNode.getValueKey())
                        .type("text")
                        .label(field.getLabel())
                        .value(getStringValue(dynamicValues, currentNode.getValueKey()))
                        .flag(getStringValue(dynamicValues, field.getFlag_key()))
                        .ccy(getStringValue(dynamicValues, field.getCcy_key()))
                        .code(getStringValue(dynamicValues, field.getCode()))
                        .description(getStringValue(dynamicValues, field.getDesc_key()))
                        .build();
            }
            case LABEL -> {
                Map<String, Object> translations = currentNode.translation(lang);
                yield translations != null ? String.valueOf(translations.get("label")) : null;
            }
            case VALUE -> dynamicValues != null ? dynamicValues.get(currentNode.getValueKey()) : null;
        };
    }

    public MobileBaseResponse getScreenConfig(String screenCode, String lang, Map<String, Object> dynamicValues) {
        return getScreenConfig(screenCode, lang, dynamicValues, MobileBaseResponse.class);
    }

    public <T> T getScreenConfig(String screenCode, String lang, Map<String, Object> dynamicValues, Class<T> type) {
        return objectMapper.convertValue(render(screenCode, lang, dynamicValues), type);
    }

    public Map<String, String> getScreenLabels(String screenCode, String lang) {
        var rendered = render(screenCode, lang, Map.of());
        if (rendered == null) {
            throw new IllegalStateException("Missing screen translations: " + screenCode);
        }
        return objectMapper.convertValue(rendered, new com.fasterxml.jackson.core.type.TypeReference<Map<String, String>>() {});
    }

    private Map<String, Object> render(String screenCode, String lang, Map<String, Object> dynamicValues) {
        List<MobileUiNode> allNodes = repository.findByScreenCodeOrderBySortOrderAsc(screenCode);
        if (allNodes.isEmpty()) {
            return null;
        }
        List<MobileUiNode> tree = toTree(allNodes);
        Map<String, Object> result = new LinkedHashMap<>();
        for (MobileUiNode node: tree)
            result.put(node.getNodeKey(), traverseDFS(node, dynamicValues, lang, 0));
        return result;
    }
}
```

### new-timedeposit/src/main/java/com/ocbc/ms/deposit/model/response/WebRolloverTaskDetail.java

```java
package com.ocbc.ms.deposit.model.response;

import java.util.List;
import java.util.UUID;

public record WebRolloverTaskDetail(UUID taskId, UUID recordGroupId, String language,
                                    Header header, String sectionTitle, List<Field> fields,
                                    String auditTrailLabel, String backLabel, List<Action> actions) {
    public record Header(String statusCode, String statusLabel, String title, String product,
                         String account, String amount) {}
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record Field(String key, String label, String value) {}
    public record Action(String code, String label) {}
}
```

### new-timedeposit/src/main/java/com/ocbc/ms/deposit/service/WebRolloverTaskService.java

```java
package com.ocbc.ms.deposit.service;

import com.ocbc.ms.core.bean.RequestHeader;
import com.ocbc.ms.deposit.constant.HeaderConstants;
import com.ocbc.ms.deposit.model.enums.specialrate.RolloverType;
import com.ocbc.ms.deposit.model.enums.specialrate.TenorTypeOption;
import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail;
import com.ocbc.ms.deposit.model.response.WebRolloverTaskDetail.Action;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WebRolloverTaskService {
    private static final String SCREEN = "web-rollover-detail";
    private final RolloverTaskReader reader;
    private final MobileUiService ui;

    public WebRolloverTaskDetail getDetail(RequestHeader header, UUID taskId) {
        var task = reader.read(header, taskId);
        var detail = task.detail();
        String requested = header.getHttpHeaders().getFirst(HeaderConstants.X_LANGUAGE);
        Locale locale = Locale.forLanguageTag(StringUtils.defaultString(requested).replace('_', '-'));
        if (!List.of("en", "id", "zh").contains(locale.getLanguage())) {
            locale = Locale.ENGLISH;
        }
        var labels = ui.getScreenLabels(SCREEN + "-labels", locale.getLanguage());
        var account = detail.getAccount();
        String number = StringUtils.firstNonBlank(detail.getDebitAcctNo(), detail.getBeneficiaryBankName(),
                account == null ? null : account.getAccountNo());
        String name = StringUtils.firstNonBlank(detail.getDebitAcctNm(), detail.getRecipientName(),
                account == null ? null : account.getAccountName());
        var dates = DateTimeFormatter.ofPattern(labels.get("datePattern"), locale);
        String currency = StringUtils.firstNonBlank(detail.getSubsCcy(), detail.getCurrencyCode(), detail.getDebitAcctCcy());
        // Older snapshots also used refAcctNo for the deposit itself.
        String payoutNumber = StringUtils.trimToNull(detail.getRefAcctNo());
        if (StringUtils.equals(payoutNumber, number)) {
            payoutNumber = null;
        }
        String refName = null;
        if (payoutNumber != null && payoutNumber.equals(detail.getBeneficiaryBankName())) {
            refName = detail.getRecipientName();
        } else if (account != null && payoutNumber != null && payoutNumber.equals(account.getAccountNo())) {
            refName = account.getAccountName();
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("taskId", taskId);
        values.put("recordGroupId", task.groupId());
        values.put("language", locale.getLanguage());
        values.put("statusCode", task.state());
        values.put("statusLabel", label(labels, "status.", task.state()));
        values.put("product", display(StringUtils.firstNonBlank(detail.getProdCd(), detail.getProductCode())));
        values.put("account", join(number, name));
        values.put("amount", amount(detail.getTotalAmount() == null ? detail.getSubsAmount() : detail.getTotalAmount(), currency, locale));
        Integer count = detail.getTenor();
        var unit = detail.getTenorType() == null ? detail.getTenorTypeOption() : detail.getTenorType();
        String tenor = "-";
        if (count != null && unit != null) {
            String key = unit == TenorTypeOption.MONTHLY ? "months" : "days";
            tenor = labels.get(count == 1 ? key + ".one" : key).replace("{0}", count.toString());
        }
        values.put("tenor", tenor);
        values.put("startDate", date(detail.getEffectiveDate(), dates));
        values.put("maturityDate", date(detail.getMaturityDate(), dates));
        values.put("currentInstruction", instruction(labels, detail.getRolloverType(), payoutNumber, refName));
        values.put("newInstruction", instruction(labels, detail.getNewRolloverType(), payoutNumber, refName));
        values.put("bankReference", display(detail.getBankRef()));
        values.put("submittedBy", display(StringUtils.firstNonBlank(detail.getRequestorName(), detail.getCreateBy())));
        var actions = task.actions().stream().map(code -> new Action(code, label(labels, "action.", code))).toList();
        values.put("actions", actions);
        var result = ui.getScreenConfig(SCREEN, locale.getLanguage(), values, WebRolloverTaskDetail.class);
        if (result == null) {
            throw new IllegalStateException("Missing screen configuration: " + SCREEN);
        }
        return result;
    }

    private static String instruction(Map<String, String> labels, RolloverType type, String number, String name) {
        if (type == null) return "-";
        String text = labels.get("instruction." + type.name());
        if (type != RolloverType.A && StringUtils.isNotBlank(number)) {
            return labels.get("destination").replace("{0}", text).replace("{1}", join(number, name));
        }
        return text;
    }

    private static String amount(BigDecimal amount, String currency, Locale locale) {
        if (amount == null) return "-";
        var format = NumberFormat.getNumberInstance(locale);
        format.setMaximumFractionDigits(Math.max(2, amount.scale()));
        format.setMinimumFractionDigits(2);
        return StringUtils.joinWith(" ", format.format(amount), StringUtils.defaultString(currency)).trim();
    }

    private static String date(LocalDateTime date, DateTimeFormatter format) {
        return date == null ? "-" : format.format(date);
    }

    private static String label(Map<String, String> labels, String prefix, String code) {
        if (code == null) return "-";
        String key = prefix + code.toUpperCase(Locale.ROOT);
        return labels.containsKey(key) ? labels.get(key) : code;
    }

    private static String join(String number, String name) {
        if (StringUtils.isBlank(number)) return display(name);
        return StringUtils.isBlank(name) ? number : number + " - " + name;
    }

    private static String display(String value) {
        return StringUtils.defaultIfBlank(value, "-");
    }
}
```

### new-timedeposit/src/main/resources/db/migration/id/V4.9__structure_web_rollover_ui_nodes.sql

```sql
-- V4.5 defines an explicit BIGINT primary key. Serialize allocation with other writers.
LOCK TABLE t_mobile_ui_nodes IN SHARE ROW EXCLUSIVE MODE;

-- Keep dynamic text templates in their own LABEL-only screen.
UPDATE t_mobile_ui_nodes
SET screen_code = 'web-rollover-detail-labels'
WHERE screen_code = 'web-rollover-detail' AND node_type = 'LABEL'
  AND node_key NOT IN ('title', 'section', 'audit', 'back');

-- Allocate structural nodes above all existing IDs and resolve their parents by local ordinal.
WITH layout(ord, parent_ord, key, kind, pos, binding) AS (VALUES
    (1, NULL::integer, 'header',        'OBJECT', 1, NULL::text),
    (2, NULL,          'fields',        'ARRAY',  3, NULL),
    (3, 1,             'statusCode',    'VALUE',  2, 'statusCode'),
    (4, 1,             'statusLabel',   'VALUE',  3, 'statusLabel'),
    (5, 1,             'product',       'VALUE',  4, 'product'),
    (6, 1,             'account',       'VALUE',  5, 'account'),
    (7, 1,             'amount',        'VALUE',  6, 'amount'),
    (8, NULL,          'taskId',        'VALUE',  6, 'taskId'),
    (9, NULL,          'recordGroupId', 'VALUE',  7, 'recordGroupId'),
    (10, NULL,         'language',      'VALUE',  8, 'language'),
    (11, NULL,         'actions',       'VALUE',  9, 'actions')
), ids AS (SELECT COALESCE(MAX(id), 0) AS base FROM t_mobile_ui_nodes)
INSERT INTO t_mobile_ui_nodes (id, parent_id, screen_code, node_key, node_type, sort_order, value_key)
SELECT base + ord, base + parent_ord, 'web-rollover-detail', key, kind, pos, binding
FROM layout CROSS JOIN ids;

UPDATE t_mobile_ui_nodes child
SET parent_id = parent.id, sort_order = 1
FROM t_mobile_ui_nodes parent
WHERE child.screen_code = 'web-rollover-detail' AND child.node_key = 'title'
  AND parent.screen_code = child.screen_code AND parent.node_key = 'header';

-- As in V4.6, FIELD array elements are bound by value_key and have no object key.
UPDATE t_mobile_ui_nodes child
SET parent_id = parent.id, node_key = NULL
FROM t_mobile_ui_nodes parent
WHERE child.screen_code = 'web-rollover-detail' AND child.node_type = 'FIELD'
  AND parent.screen_code = child.screen_code AND parent.node_key = 'fields';

UPDATE t_mobile_ui_nodes SET node_key = 'sectionTitle', sort_order = 2
WHERE screen_code = 'web-rollover-detail' AND node_key = 'section';
UPDATE t_mobile_ui_nodes SET node_key = 'auditTrailLabel', sort_order = 4
WHERE screen_code = 'web-rollover-detail' AND node_key = 'audit';
UPDATE t_mobile_ui_nodes SET node_key = 'backLabel', sort_order = 5
WHERE screen_code = 'web-rollover-detail' AND node_key = 'back';

SELECT setval(pg_get_serial_sequence('t_mobile_ui_nodes', 'id'), MAX(id)) FROM t_mobile_ui_nodes;
```
