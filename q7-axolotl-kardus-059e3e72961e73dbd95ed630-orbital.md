# Perubahan integrasi Teller ID

Diff ini mencakup tujuh file yang berubah pada perbaikan Teller ID terakhir di `new-timedeposit`. Versi sebelum perubahan direkonstruksi dari isi file yang tercatat sebelum pengeditan karena workspace tidak memiliki metadata Git. Diff menampilkan perubahan isi, dengan akhir baris dinormalisasi untuk tampilan Markdown.

`RestIntegrator` gagal saat memilih serializer XML sebelum request acquire terkirim. Perbaikan memakai Spring `RestClient` dengan converter JSON khusus untuk acquire dan release. Klien memakai konfigurasi host yang sudah ada, dengan alamat internal dari Teller ID Guide sebagai nilai default. Pemanggil rollover, inquiry suku bunga, dan download advice tetap melakukan release di blok `finally`.

Uji HTTP lokal lulus untuk acquire, release, pool kosong, input tidak valid, dan respons HTTP 415. Build penuh Maven terhalang oleh dependency yang belum tersedia di cache lokal. Endpoint SIT belum diuji.

## `config/id/local/application.properties`

```diff
diff --git a/config/id/local/application.properties b/config/id/local/application.properties
--- a/config/id/local/application.properties
+++ b/config/id/local/application.properties
@@ -917,16 +917,4 @@
 com.ocbc.ms.endpoint.ms-reference-data-command-corp=http://ms-reference-data-command-corp:8080
 #com.ocbc.ms.endpoint.ms-reference-data-command-corp=http://localhost:8082
-# BEI integration: acquire
-ms.common.bei.integrations.teller-acquire.id=teller-acquire
-ms.common.bei.integrations.teller-acquire.name=teller-acquire
-ms.common.bei.integrations.teller-acquire.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-acquire.type=REST
-ms.common.bei.integrations.teller-acquire.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/acquire
-# BEI integration: release
-ms.common.bei.integrations.teller-release.id=teller-release
-ms.common.bei.integrations.teller-release.name=teller-release
-ms.common.bei.integrations.teller-release.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-release.type=REST
-ms.common.bei.integrations.teller-release.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/release
 
 # ============================================================================
```

## `config/id/sit/application.properties`

```diff
diff --git a/config/id/sit/application.properties b/config/id/sit/application.properties
--- a/config/id/sit/application.properties
+++ b/config/id/sit/application.properties
@@ -920,16 +920,4 @@
 # ============================================================================
 com.ocbc.ms.endpoint.ms-reference-data-command-corp=http://ms-reference-data-command-corp:8080
-# BEI integration: acquire
-ms.common.bei.integrations.teller-acquire.id=teller-acquire
-ms.common.bei.integrations.teller-acquire.name=teller-acquire
-ms.common.bei.integrations.teller-acquire.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-acquire.type=REST
-ms.common.bei.integrations.teller-acquire.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/acquire
-# BEI integration: release
-ms.common.bei.integrations.teller-release.id=teller-release
-ms.common.bei.integrations.teller-release.name=teller-release
-ms.common.bei.integrations.teller-release.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-release.type=REST
-ms.common.bei.integrations.teller-release.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/release
 
 # ============================================================================
```

## `config/id/uat/application.properties`

```diff
diff --git a/config/id/uat/application.properties b/config/id/uat/application.properties
--- a/config/id/uat/application.properties
+++ b/config/id/uat/application.properties
@@ -938,16 +938,4 @@
 # ============================================================================
 com.ocbc.ms.endpoint.ms-reference-data-command-corp=http://ms-reference-data-command-corp:8080
-# BEI integration: acquire
-ms.common.bei.integrations.teller-acquire.id=teller-acquire
-ms.common.bei.integrations.teller-acquire.name=teller-acquire
-ms.common.bei.integrations.teller-acquire.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-acquire.type=REST
-ms.common.bei.integrations.teller-acquire.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/acquire
-# BEI integration: release
-ms.common.bei.integrations.teller-release.id=teller-release
-ms.common.bei.integrations.teller-release.name=teller-release
-ms.common.bei.integrations.teller-release.parameters.httpMethod=POST
-ms.common.bei.integrations.teller-release.type=REST
-ms.common.bei.integrations.teller-release.uri=${com.ocbc.ms.endpoint.ms-reference-data-command-corp}/v1/internal/teller-resource/release
 
 # ============================================================================
```

## `pom.xml`

```diff
diff --git a/pom.xml b/pom.xml
--- a/pom.xml
+++ b/pom.xml
@@ -139,9 +139,4 @@
                 </exclusion>
             </exclusions>
-        </dependency>
-        <dependency>
-            <groupId>com.ocbc.ms</groupId>
-            <artifactId>ms-reference-data-command-corp-sdk</artifactId>
-            <version>2.0.27-SNAPSHOT</version>
         </dependency>
         <dependency>
```

## `src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java b/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
--- a/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
+++ b/src/main/java/com/ocbc/ms/FixedDepositCorpApplication.java
@@ -29,5 +29,4 @@
 		"com.ocbc.ms.utility.seqnum",
 		"com.ocbc.ms.lib.workflow",
-		"com.ocbc.ms.teller.sdk",
 		"com.ocbc.velocity.fixed.deposit"
 })
```

## `src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java b/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java
new file mode 100644
--- /dev/null
+++ b/src/main/java/com/ocbc/ms/deposit/client/TellerResourceClient.java
@@ -0,0 +1,98 @@
+package com.ocbc.ms.deposit.client;
+
+import com.fasterxml.jackson.databind.ObjectMapper;
+import com.ocbc.ms.deposit.exception.BaseServiceException;
+import org.apache.commons.lang3.StringUtils;
+import org.springframework.beans.factory.annotation.Value;
+import org.springframework.http.MediaType;
+import org.springframework.http.client.JdkClientHttpRequestFactory;
+import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
+import org.springframework.stereotype.Component;
+import org.springframework.web.client.ResourceAccessException;
+import org.springframework.web.client.RestClient;
+import org.springframework.web.client.RestClientException;
+
+import java.net.http.HttpClient;
+import java.time.Duration;
+import java.util.Optional;
+
+@Component
+public class TellerResourceClient {
+
+    private static final String RESOURCE_PATH = "/v1/internal/teller-resource";
+    private final RestClient client;
+
+    public TellerResourceClient(
+            ObjectMapper mapper,
+            @Value("${com.ocbc.ms.endpoint.ms-reference-data-command-corp:http://ms-reference-data-command-corp:8080}")
+            String endpoint) {
+        HttpClient transport = HttpClient.newBuilder()
+                .connectTimeout(Duration.ofSeconds(5))
+                .followRedirects(HttpClient.Redirect.NEVER)
+                .build();
+        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(transport);
+        factory.setReadTimeout(Duration.ofSeconds(30));
+        this.client = RestClient.builder()
+                .baseUrl(endpoint)
+                .requestFactory(factory)
+                .messageConverters(converters -> {
+                    converters.clear();
+                    converters.add(new MappingJackson2HttpMessageConverter(mapper));
+                })
+                .defaultStatusHandler(status -> !status.is2xxSuccessful(), (request, response) -> {
+                    throw new BaseServiceException("teller-0003",
+                            "Teller resource service returned HTTP " + response.getStatusCode().value(), null);
+                })
+                .build();
+    }
+
+    public Optional<String> acquireTeller(Integer onfxBit) {
+        if (onfxBit == null || (onfxBit != 0 && onfxBit != 1)) {
+            throw new BaseServiceException("teller-0001", "Teller onfxBit must be 0 or 1", null);
+        }
+        AcquireResponse response = post("/acquire", new AcquireRequest("tibco", onfxBit), AcquireResponse.class);
+        if (Boolean.FALSE.equals(response.available())) {
+            return Optional.empty();
+        }
+        if (!Boolean.TRUE.equals(response.available()) || StringUtils.isBlank(response.tellerId())) {
+            throw new BaseServiceException("teller-0003", "Invalid teller acquire response", null);
+        }
+        return Optional.of(response.tellerId());
+    }
+
+    public boolean releaseTeller(String tellerId) {
+        if (StringUtils.isBlank(tellerId)) {
+            throw new BaseServiceException("teller-0001", "Teller ID is required for release", null);
+        }
+        ReleaseResponse response = post("/release", new ReleaseRequest(tellerId), ReleaseResponse.class);
+        if (response.released() == null) {
+            throw new BaseServiceException("teller-0003", "Invalid teller release response", null);
+        }
+        return response.released();
+    }
+
+    private <T> T post(String path, Object request, Class<T> responseType) {
+        try {
+            T response = client.post()
+                    .uri(RESOURCE_PATH + path)
+                    .contentType(MediaType.APPLICATION_JSON)
+                    .accept(MediaType.APPLICATION_JSON)
+                    .body(request)
+                    .retrieve()
+                    .body(responseType);
+            if (response == null) {
+                throw new BaseServiceException("teller-0003", "Empty teller resource response", null);
+            }
+            return response;
+        } catch (ResourceAccessException exception) {
+            throw new BaseServiceException("teller-0002", "Teller resource service is unavailable", null);
+        } catch (RestClientException exception) {
+            throw new BaseServiceException("teller-0003", "Teller resource call failed", null);
+        }
+    }
+
+    private record AcquireRequest(String tellerGroup, int onfxBit) {}
+    private record AcquireResponse(Boolean available, String tellerId) {}
+    private record ReleaseRequest(String tellerId) {}
+    private record ReleaseResponse(Boolean released) {}
+}
```

## `src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java`

```diff
diff --git a/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java b/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java
--- a/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java
+++ b/src/main/java/com/ocbc/ms/deposit/service/impl/TellerIdRepositoryImpl.java
@@ -1,6 +1,6 @@
 package com.ocbc.ms.deposit.service.impl;
 
+import com.ocbc.ms.deposit.client.TellerResourceClient;
 import com.ocbc.ms.deposit.repository.TellerIdRepository;
-import com.ocbc.ms.teller.sdk.TellerResourceClient;
 import lombok.RequiredArgsConstructor;
 import lombok.extern.slf4j.Slf4j;
@@ -29,5 +29,5 @@
                 log.error("Could not release teller lease ({})", exception.getClass().getSimpleName());
             }
-            // Preserve the legacy release return value. The SDK reports release as a boolean.
+            // Preserve the legacy release return value. The service reports release as a boolean.
             return LEGACY_EMPTY_TELLER_ID;
         }
```
