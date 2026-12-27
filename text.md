Error terjadi karena `dependency:copy-dependencies` tetap melakukan resolusi seluruh dependency project, termasuk `ms-staff-workflow-sdk` yang bermasalah.

Gunakan **`dependency:copy`** agar Maven mengambil artifact tertentu saja.

### 1. Download commonlib JAR

Jalankan dari folder di luar project yang tidak memiliki `pom.xml`.

```
mvn dependency:copy "-Dartifact=com.ocbcnisp.velocity.busconnect.common:commonlib:3.0.1-u1:jar" "-DoutputDirectory=./busconnect-common"
```

### 2. Download source JAR

```
mvn dependency:copy "-Dartifact=com.ocbcnisp.velocity.busconnect.common:commonlib:3.0.1-u1:jar:sources" "-DoutputDirectory=./busconnect-common"
```

### 3. Alternatif paling mudah melalui lokal Maven

Jika sebelumnya project berhasil dijalankan, kemungkinan JAR sudah tersedia di `.m2`.

Jalankan PowerShell berikut dari folder `new-timedeposit`:

```
New-Item -ItemType Directory -Force ../busconnect-common

Copy-Item "$env:USERPROFILE\.m2\repository\com\ocbcnisp\velocity\busconnect\common\commonlib\3.0.1-u1\*.jar" -Destination ../busconnect-common
```

Hasil yang diharapkan:

```
timedeposit/
├── new-timedeposit/
├── main-aob-timedeposit/
└── busconnect-common/
    ├── commonlib-3.0.1-u1.jar
    └── commonlib-3.0.1-u1-sources.jar
```

**Saya sarankan langsung menggunakan cara ketiga.** Jika `sources.jar` tidak tersedia, cukup berikan JAR biasa agar saya bisa mempelajari struktur class dan implementasinya melalui inspeksi statis.