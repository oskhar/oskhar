```
mvn dependency:copy-dependencies "-DincludeGroupIds=com.ocbcnisp.velocity.busconnect.common" "-DincludeArtifactIds=commonlib" "-DoutputDirectory=./busconnect-common"
```

Hasilnya:

```
new-timedeposit/
└── busconnect-common/
    └── commonlib-3.0.1-u1.jar
```

**Jika tersedia source code JAR**, ambil juga dengan perintah berikut:

```
mvn dependency:copy-dependencies "-DincludeGroupIds=com.ocbcnisp.velocity.busconnect.common" "-DincludeArtifactIds=commonlib" "-Dclassifier=sources" "-DoutputDirectory=./busconnect-common"
```

Kemudian letakkan folder `busconnect-common` sejajar dengan `new-timedeposit` agar bisa saya pelajari.