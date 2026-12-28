# Panduan AI berikutnya untuk ms-virtual-account-detail-corp Indonesia

Catatan inspeksi statis lokal per 28 Desember 2026. Dokumen ini berdiri sendiri. Gunakan sebagai titik awal, lalu cocokkan dengan source terbaru. Tidak ada build, test, deployment, akses database, request jaringan atau verifikasi runtime. Kesiapan end-to-end belum terbukti.

## 1. Prompt siap pakai

> Baca seluruh panduan ini dan AGENTS.md yang berlaku. Saya sedang mengadaptasi fork SG ms-virtual-account-detail-corp untuk Indonesia. Target tunggal ada di /home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp. Mulai dengan audit statis tanpa perubahan. Jadikan ms-forex-corp acuan utama GitLab dan deployment ID. Telusuri setiap masalah di bagian 2–15 dari caller sampai kontrak downstream, termasuk konfigurasi, library, source test dan fixture. Periksa ulang setiap temuan terhadap file saat ini. Bedakan bukti, risiko bersyarat dan keputusan bisnis yang masih terbuka. Prioritaskan Dockerfile, config/id, config/db/migration/id, .helm-chart, .gitlab dan .gitlab-ci.yml. Sertakan dampak Java, workflow dan integrasi lintas service. Berikan hasil sesuai bagian 16. Jangan mengarang nilai atau menyatakan service sudah berjalan. Lakukan perubahan hanya bila saya memintanya secara eksplisit, sesuai AGENTS.md.

## 2. Batas kerja dan kerahasiaan

- Baca [AGENTS.md](/home/oskhar/Github/java/virtual-account/AGENTS.md) dan instruksi yang berlaku pada masing-masing direktori. Gunakan eksekusi lokal dan inspeksi statis saja. Jangan mengirim dokumen atau source ke layanan lain, memakai MCP eksternal, mengunggah file, meminta privilege tambahan atau melewati kontrol keamanan.
- Jangan membuka kredensial produksi, private key, .env atau file rahasia. Jangan menampilkan nilai sensitif dalam prompt, command output, log, diff atau dokumen. Batasi pembacaan pada bagian yang diperlukan. Jangan menyalin nilai koneksi dari satu service ke service lain.
- Jangan menjalankan aplikasi, komponen, build, script proyek, test apa pun, request, migrasi atau deployment. Jangan mengubah direktori pembanding, profil produksi atau region lain. Fokus pada SIT dan UAT ID. Local perlu keputusan layout tersendiri.
- Sebelum perubahan yang diizinkan, cari caller, implementation, dependency, konfigurasi, jalur lama/duplikat, test dan fixture di semua module dan source set. Ulangi pemeriksaan terhadap diff akhir. Cek import, signature, bean registration, injection, payload, success, failure, cleanup, caller API yang dihapus dan batas verifikasi.
- Jika ada perubahan proyek, ikuti aturan preview AGENTS.md secara lengkap. Buat Markdown lokal baru di root ~/Github/oskhar dengan nama acak kriptografis 128 bit dalam 32 karakter heksadesimal dan ekstensi .md. Sertakan diff GitHub seluruh perubahan serta satu blok utuh siap salin per file teks akhir dengan label path relatif. Daftar file terhapus, verifikasi kesesuaian, jangan sertakan rahasia dan tautkan path persis. Dokumen panduan ini bukan diff proyek.
- Untuk Time Deposit, perlakukan semua referensi sebagai read-only. Jika menganalisis integrasi new-timedeposit dengan core-timedeposit, bandingkan bootstrap old-timedeposit dan new-timedeposit, profil, sumber properti dan endpoint. Patuhi pembatasan direktori properti Time Deposit dalam AGENTS.md.

## 3. Peta workspace

Semua path di tabel relatif terhadap /home/oskhar/Github/java/. Path konfigurasi pada bagian berikutnya relatif terhadap target VA kecuali disebut lain.

| Lokasi | Peran dan batas bukti |
|---|---|
| [virtual-account/ms-virtual-account-detail-corp](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp) | Target tunggal |
| ms-virtual-account-detail-corp | Duplikat di luar virtual-account. Java main core dan svc identik saat dibandingkan, Dockerfile dan Helm UAT berbeda. Jangan salah edit |
| [ms-forex-corp](/home/oskhar/Github/java/ms-forex-corp) | Referensi utama GitLab, Helm dan Docker ID sesuai arahan pengguna |
| virtual-account/main-va, virtual-account/core-va, virtual-account/api-subs-virtualaccount | VA Indonesia lama, Business Connector, SOA, VA reguler, report, member, credit notification |
| ms-portfolio-corp, ms-accounts-corp | Consumer customer code, master account, CIF dan VA flag |
| ms-customer-workflow | Kontrak workflow start, transit dan tasks |
| ms-workflow, ms-audit-log, ms-fund-transfers-corp, ms-report, ms-filerepository | Referensi lanjutan untuk task, audit, transfer, report dan file. Dependency langsung belum terbukti untuk semuanya |
| timedeposit/new-timedeposit, timedeposit/old-timedeposit, timedeposit/core-timedeposit | Pembanding pola konfigurasi dan integrasi legacy |
| timedeposit/ms-portfolio-corp, timedeposit/ms-reference-data-command-corp, timedeposit/busconnect-common | Referensi sekunder, periksa versi sebelum mengadopsi kontrak |

## 4. Ringkasan dan urutan risiko

| Prioritas | Temuan | Kriteria penyelesaian |
|---|---|---|
| P0 | Helm memeriksa health yang tidak tercantum pada exposure Actuator | Path, port, akses dan exposure efektif konsisten |
| P0 | Lima prefix SIT masih mock dan penyedia kontrak VA belum dipastikan | Provider dan payload ID terdokumentasi per operasi |
| P0 | Enum belum mendukung ID pada jalur mobile | Format resmi, currency, source system dan sequence sesuai channel |
| P0 | Workflow UAT memiliki jalur lokal, pending check khusus SG | Approval tepercaya dan kontrol transaksi ganda dapat ditelusuri |
| P0 | Schema, grant history dan concurrency sequence | Semua objek, hak akses, history dan aturan uniqueness terpetakan |
| P0 | Opening event dan notifikasi | Satu hasil bisnis konsisten untuk sukses, gagal, timeout, duplikat dan callback terlambat |
| P1 | Docker layout, profile local, logging, resource, PayNow dan DTO Portfolio | Seluruh consumer dan referensi konfigurasi selaras |
| P2 | GitLab sudah mengikuti Forex | Pertahankan kesesuaian dan verifikasi bagian yang bergantung platform |

P0 perlu diselesaikan sebelum transaksi ID dianggap siap. P1 mencakup stabilitas dan kelengkapan. P2 mencakup standardisasi. Prioritas merupakan rekomendasi audit.

## 5. Bootstrap, Maven dan Dockerfile

[Dockerfile](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/Dockerfile) dan [parent POM](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/pom.xml).

- Java 21, Spring Boot 4.1.3 menurut properti POM, PostgreSQL, JPA, Flyway, Kafka, ShedLock, Actuator dan library internal. Cek parent, dependency management, versi efektif, Maven profiles lib/svc/all. Profile all aktif secara default.
- ms-virtual-account-detail-corp-core memuat business logic, client, repository, entity dan workflow. ms-virtual-account-detail-corp-svc memuat controller dan JAR. POM svc sekitar baris 129 mengarahkan repackage ke ../target. Lokasi /workspace/target/ms-virtual-account-detail-corp-svc-*.jar masuk akal. Verifikasi secara statis bahwa pola mengarah pada satu executable JAR.
- Entry point svc/src/main/java/com/ocbc/ms/VADetailCorpApplication.java, dengan svc merujuk nama module lengkap. Cek ComponentScan dan exclusion library internal, EnableJpaRepositories, EntityScan, AOP, dependency conditional, bean naming dan resolusi konstruktor. Telusuri RequestHeader, interceptor, konfigurasi JWT, Jackson, RestTemplate dan RestIntegrator.
- Docker VA multi-stage, Java 21, Asia/Jakarta, runtime non-root. Memilih config/id/$env saat build dan memakainya kembali saat runtime. Cek ARG env, ENV, WORKDIR, ownership, perbedaan build-time dan runtime, serta kegagalan saat env kosong atau berubah. Pemilihan folder tidak otomatis mengaktifkan Spring profile.
- Forex dan new-timedeposit menempatkan konfigurasi terpilih di config/env/ dengan CMD exec form. VA menggunakan shell form. Jika layout diseragamkan, sesuaikan config.path, logging.config, spring.config.location, Kerberos, truststore/mount dan referensi lain secara bersamaan. Pertimbangkan exec form untuk propagasi sinyal dan graceful shutdown. Hindari ketergantungan ekspansi shell pada exec form.
- Pertahankan konsistensi config/db/migration/id di VA. Forex memakai layout db.migration yang berbeda. Periksa konteks COPY, kebutuhan .dockerignore, file berlebih dan akses runtime. Jangan membawa file rahasia ke image. Pastikan parameter env dari shared pipeline, bukan asumsi berdasarkan ENV_MAP.

## 6. Konfigurasi ID

[Folder ID](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/config/id). Struktur terlihat mencakup sit, uat, uat2, dr, prod dan properties.json. Analisis properti aplikasi dibatasi pada SIT/UAT dan referensi local yang relevan. Jangan membuka konfigurasi rahasia. Jangan menyimpulkan file tambahan otomatis dibaca Spring hanya karena tersedia.

| Properti atau fungsi | SIT | UAT |
|---|---|---|
| ms.country | ID | ID |
| config.path | config/id/sit/ | config/id/uat/ |
| spring.flyway.enabled | true | true |
| kafka.produce.enable | false | true |
| kafka.consume.enable | false | false |
| kafka.consume.workflow.listener.autoStartup | false | false |
| kafka.consume.va-opening.enable | false | true |
| kafka.consume.va-opening.listener.autoStartup | false | true |
| spring.kafka.listener.ack-mode | manual_immediate | manual_immediate |
| workflow.settings.enable | true | true |
| workflow.settings.headerSwitch | false | true |
| workflow.settings.workflowParameters.skip_event_callback | true | true |
| tsi.enable | false | false |
| notification.enable | true | true |
| reference.enable.snowflake | false | false |
| post.throw-exception.enable | false | false |
| management.endpoints.web.exposure.include | metrics,shutdown | metrics,shutdown |

- SIT application.properties baris 122–126 menunjuk mock untuk ms-accounts-corp.prefix, ms-customer-entitlement.prefix, ms-customer-workflow.prefix, ms-bv-snapshot.prefix, ms-customer-authorization.prefix. Pastikan apakah ini disengaja. Pisahkan local mock dan SIT integrasi berdasarkan keputusan tim. Jangan mengarang alamat pengganti.
- Belum ada config/id/local/. Tersedia sit/application-local.properties. Periksa profile aktif, urutan override dan sumber properti. Pertimbangkan folder local terpisah jika cocok dengan workflow pengembang. Hindari duplikasi properti di resources.
- PropertiesConfig menetapkan system property Kerberos saat PostConstruct. SIT menunjuk layout /app/config/ sedangkan image menggunakan /workspace. UAT berdasarkan config.path. Pastikan mount dari platform sebelum menyimpulkan file hilang. Periksa SASL/SSL, listener factory, topic, group dan konfigurasi client tanpa membaca nilai sensitif.
- Telusuri semua @Value, @ConfigurationProperties, @ConditionalOnProperty, konfigurasi internal dan autoconfiguration. Bedakan property absent, kosong, default dan yang ditimpa saat deployment. Periksa Flyway, JPA, ShedLock, logging, timeout, shutdown, audit, TAC, reference data, entitlement, customer profile, snapshot dan notifikasi. Jangan menganggap flag producer tunggal mewakili seluruh sender library.
- Cek konsistensi logging.console, masking, SQL logging dan ingestion Elastic. Logback SIT/UAT identik dengan SG pada perbandingan awal. Kesamaan file tidak membuktikan kesesuaian operasional ID.

## 7. Helm dan GitLab

[Helm VA](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/.helm-chart) · [CI VA](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/.gitlab-ci.yml) · [CI Forex](/home/oskhar/Github/java/ms-forex-corp/.gitlab-ci.yml)

- .gitlab/CODEOWNERS dan .gitlab/DEFAULT_SETTINGS_NOTES.md identik byte-for-byte dengan Forex. .gitlab-ci.yml hanya berbeda SERVICE_NAME, sudah tepat untuk VA. Tidak perlu menyalin ulang. Verifikasi cakupan owner dan persetujuan aktual secara terpisah bila informasi tersedia.
- Java 21, project velocity-regional, DSO group dso001, ENV_MAP sit=sit, uat=uat, tags=prod. Include shared main.yaml dan templates/java.yaml dari ref main. Docker release dan Helm deploy dev untuk sit/uat. Job produksi dikomentari, jangan diaktifkan. Fortify dan container scanning allow_failure true, evaluasi sesuai aturan DevOps.
- Shared template eksternal, registry, build args efektif, protected variables, approval dan branch protection belum diperiksa. Jangan mengklaim pipeline sukses.
- values-sit.yaml identik dengan Forex. values-uat.yaml VA tidak memiliki label elastic-parse bernilai true yang ada di Forex. Konfirmasi kebutuhan parser. SIT mengaktifkan gateway, UAT tidak mencantumkannya. Periksa default chart, Istio, router, service port, route publik dan perlindungan endpoint internal.
- Kedua values menggunakan /actuator/health untuk liveness dan readiness. SIT/UAT application.properties baris 15–16 hanya mencantumkan metrics dan shutdown serta unrestricted untuk shutdown. Selaraskan exposure health atau health group, akses, path dan port. Review pembatasan shutdown. Periksa override sebelum menyatakan probe pasti gagal.
- Satu replica, request 100m CPU dan 800Mi, limit 1000m dan 1Gi. Readiness delay 60 detik, timeout 10 detik, period 30 detik. Evaluasi startup Flyway, batch, summary paralel, Kafka, JVM memory, termination grace period, kebutuhan startup probe dan perilaku multi-replica. Kapasitas belum terukur.

## 8. Flyway dan database

[Migration ID](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/config/db/migration/id). Ada 17 migration, 11 berbeda dari SG saat perbandingan awal. Schema JPA dan currentSchema datasource mengarah ke virtual_account_detail_corp_id. Flyway URL merujuk datasource URL. Lokasi filesystem:config/db/migration/id/, history va_flyway_schema_history, baseline-on-migrate true dan baseline-version 0.

| Versi | Objek dan fokus |
|---|---|
| V1.01 | t_trx_record_group, PK, JSONB, status |
| V1.02 | t_trx_record, relasi dan index |
| V1.03 | t_trx_batch_record, lifecycle batch |
| V1.04 | t_seq_no_cfg, business key |
| V1.05 | t_seq_no_record, index dan concurrency |
| V1.06 | Seed BV_VA dan BV_MOBILE_VA |
| V1.07 | t_tac_result dan index |
| V1.08 | GIN index pada group_detail dan virtualAccountNoList |
| V1.09 | t_trx_spec_schema_map, mapping dan versi |
| V1.10–11 | Kolom transaksi dan grup termasuk amt_in_sgd |
| V1.12 | shedlock dan nama tabel runtime |
| V1.13 | sp_get_seq_num, update/insert, rollover dan concurrency |
| V1.14 | Kolom channel dan entity |
| V1.15 | Group history, grant dan index |
| V1.16 | Record history, grant dan index |
| V1.17 | Privileges dan cakupan schema |

- Sebagian object memiliki schema eksplisit, sebagian bergantung search path. Tidak ditemukan CREATE SCHEMA dalam rangkaian ID. Konfirmasi provisioning DBA, migration role, runtime role, default schema, history, owner, function execute, akses sequence dan tabel. Cocokkan entity, repository native query dan kontrak library sequence.
- V1.16 membuat t_trx_record_history tetapi grant baris 49 mengarah ke t_trx_record. Cek seluruh hak efektif sebelum menentukan koreksi.
- V1.05 memiliki PK UUID dan index terpisah code dan tracking_date. V1.13 menangani unique_violation saat insert. Belum ditemukan uniqueness gabungan untuk pasangan tersebut. Periksa risiko inisialisasi paralel, atomic increment, tracking date, reset, timezone, batas, rollover, duplikasi data existing dan multi-replica.
- Snowflake nonaktif. ReferenceNumberHelper membentuk sequence code dari source channel dan reference code. Pastikan semua channel ID memiliki seed yang benar.
- Fresh folder tidak membuktikan database kosong. Jika benar-benar belum diterapkan, migration awal dapat ditinjau sebelum rilis. Jika pernah diterapkan, pertahankan checksum dan rencanakan migration lanjutan. Jika history belum diketahui, jangan menulis ulang, repair atau reset. Jangan akses DB.

## 9. VA existing Indonesia

- main-va memiliki POST /upload, /inquiry dan /vareguler. Ikuti VirtualAccountController, VARegulerController, VirtualAccountServiceImpl, VirtualAccountCoreServiceImpl, VARegulerServiceImpl, VARegulerWebServiceImpl dan MainVASqlServerDaoImpl. Upload dan inquiry memakai Business Connector. Telusuri alokasi dan pelepasan teller ID pada sukses maupun exception. VA reguler memanggil web service EDE. Pastikan tujuan aktual melalui konfigurasi yang aman.
- core-va memiliki POST /upload/add/25100 dan /upload/inquiry/25000. Ikuti CoreVirtualAccountController, UploadVirtualAccountAddServiceImpl, UploadVirtualAccountInquiryServiceImpl menuju SOA/CMS. Bandingkan channel, subsystem, transaction ID, teller ID, file, response, timeout dan error mapping.
- api-subs-virtualaccount memiliki POST /vareguler, /vareguler/getreport, /vareguler/inquiry dan /vareguler/getmemberva. Ikuti VARegulerServiceImpl, VARegulerDAOimpl, MTVACOMPANYEXTDAOimpl, CreditNotifServiceImpl, KafkaTopicListenerDDVDET dan KafkaTopicListenerDDVDBT. Petakan validasi org, user, company, data member, report dan event transaksi.
- Kesamaan fungsi maupun nama route tidak membuktikan koneksi langsung antarservice. Belum ada bukti event DDVDET/DDVDBT setara dengan opening callback VAMS.

## 10. API fork dan downstream

[ResourcePaths.java](/home/oskhar/Github/java/virtual-account/ms-virtual-account-detail-corp/ms-virtual-account-detail-corp-svc/src/main/java/com/ocbc/ms/va/detail/controller/ResourcePaths.java). Dihitung ulang dari controller, ada 22 mapping POST dalam 7 controller. Path di bawah relatif terhadap service sebelum gateway rewrite.

| Controller | POST |
|---|---|
| CustomerCodeController | /v1/customer-code/list |
| CustomerCodeController | /v1/internal/customer-code/list |
| VirtualAccountController | /v1/va/list |
| VirtualAccountController | /v1/va/create/{actionType} |
| VirtualAccountController | /v1/va/batch-create/{actionType} |
| VirtualAccountController | /v1/va/edit/{actionType} |
| VirtualAccountController | /v1/va/delete/{actionType} |
| VirtualAccountController | /v1/va/summary |
| CollectionModeController | /v1/va/account/list |
| VATransactionController | /v1/transaction/list |
| VATransactionController | /v1/transaction/list-download |
| ManageVAController | /v1/mva/action/{actionType} |
| ManageVAController | /v1/mva/inquiry |
| ManageVAController | /v1/mva/status/inquiry |
| BatchRecordController | /v1/batch-record/list |
| BatchRecordController | /v1/batch-record/delete |
| PayNowController | /v1/pay-now/list |
| PayNowController | /v1/pay-now/create/{actionType} |
| PayNowController | /v1/pay-now/check |
| PayNowController | /v1/pay-now/delete/{actionType} |
| PayNowController | /v1/pay-now/generate-qr/inquiry |
| PayNowController | /v1/pay-now/generate-qr |

| Client atau fungsi | Route hasil konfigurasi |
|---|---|
| ms-va, contract | /api/va/v1/contracts/inquire |
| ms-va-opening, single create | /v1/va/opening |
| ms-va, batch create, edit, delete | /api/va/v1/accounts/manage |
| ms-va, retrieve | /api/va/v1/accounts/retrieve |
| ms-va, inquiry | /api/va/v1/accounts/inquire |
| ms-va-transactions | /api/va-transactions/v1/transactions/list |
| ms-va-transactions | /api/va-transactions/v1/transactions/list-download |
| PayNow | /api/va/v1/paynow/* dan konfigurasi QR terpisah |

Telusuri VAMSHelper, VirtualAccountServiceImpl, VATransactionServiceImpl, VAServiceClient dan masing-masing PostAuthorizeService. Belum ditemukan provider lokal yang membuktikan seluruh kontrak VAMS. Jangan langsung mengganti prefix dengan main-va atau core-va. Pastikan apakah ID memakai VAMS regional, backend lama atau membutuhkan adapter. Untuk setiap operasi dokumentasikan method, URL relatif, header, identity, authentication, DTO, validasi, pagination, file format, response envelope, status, error, timeout, retry, idempotency dan cleanup. Jangan masukkan nilai koneksi sensitif.

## 11. Portfolio dan master account

Alur yang perlu dipertahankan adalah ms-portfolio-corp → VA detail → accounts dan contract inquiry sesuai jalur internal atau eksternal.

- ms-portfolio-corp/src/main/resources/application.properties sekitar baris 332–343 mendefinisikan dua POST. VirtualAccountClient.retrieveCustomerCode menggunakan /v1/internal/customer-code/list dan fetchCustomerCode menggunakan /v1/customer-code/list.
- Request CustomerCodeReqDTO memuat masterAccountNoList dan contractStatusList. Bandingkan InternalCustomerCodeForm dan CustomerCodeForm. Contract status berupa String di consumer dan enum pada jalur VA.
- Periksa lists, contractNo, masterAccountNo, masterAccountList, entityName, prefix, customerCode, status, payNow dan vaFlag. VA memakai UUID untuk contractNo sedangkan Portfolio memakai String. Cek serialisasi, ResponseVO/MultipleListVO versus MsResponse, empty list, null, enum dan error mapping.
- CustomerCodeController menginjeksikan dua implementasi CustomerCodeService dengan nama bean customerCodeService dan internalCustomerCodeService. Periksa parameter metadata, qualifier, hak akses dan pembatasan endpoint internal. Bandingkan initMasterAccounts masing-masing.
- ms-accounts-corp CorporateAccountController menyediakan GET /v1/portfolio-summary/accounts. Pastikan method, CIF, VA flag, account entitlement, scope organisasi dan master account. Cegah pemanggilan berulang atau rekursif. Periksa PortfolioSummaryService dan PortfolioDetailCustomerCodeListService.

## 12. Workflow transaksi dan otorisasi

Alur acuan untuk create, batch create, edit dan delete. Ikuti juga ManageVAController untuk action lanjutan.

1. AbstractWorkflowService.process sekitar baris 65 memeriksa request, role dan entitlement, kemudian menyimpan atau memperbarui transaction group. Telusuri TransactionHelper, TransactionCommandHelper dan ReferenceNumberHelper. Periksa version, organisasi, account, transaksi asal, retry dan rollback.
2. Jika TAC diperlukan, TacAuthorizationServiceImpl meminta TAC dan dapat mengembalikan response awal. Pada kelanjutan transaksi validasi authorization, jalankan afterTacPass dan task list sesuai konfigurasi.
3. CustomerWorkflowHelper dan CustomerWorkflowClient memulai workflow baru atau transit task yang ada. Cocokkan CommonWorkflowController di ms-customer-workflow dengan POST /v1/workflow/start, POST /v1/workflow/transit dan GET /v1/workflow/tasks/{workflow-task-id}. Periksa task ID, rule, timeout, retry, audit dan history.
4. Periksa CFO, group/product MVA, SINGLE_MVA, product dari groupType, function code, approval matrix organisasi, entitlement dan kombinasi maker/checker/verifier/authoriser. Pastikan state pending, rejected, recalled, draft, submitted dan end status konsisten dengan UserStatusConfig.
5. WorkflowActionEnum berisi DRAFT, SAVE, SUBMIT, APPROVE, RECALL, REJECT, EDIT, CANCEL, DELETE, AUTH_APPROVE, AUTH_REJECT, SUCCESS dan AUTO_CANCEL. Pastikan role dan transition yang benar-benar berlaku di ID.
6. PostAuthorizeServiceManage memilih handler per task. PostAuthorizeService menilai state, meneruskan ke approved atau noApproval. Single create memanggil accountCreate. Batch create, edit dan delete memanggil accountManage. Telusuri pemetaan respons, update DB, task list, audit, notification dan finishWorkflow pada jalur sukses serta gagal. Periksa exception di blok finally agar cleanup tetap berjalan.
7. post.throw-exception.enable=false memungkinkan business failure ditangani sebagai response. Bedakan transport success, unsuccessful, accepted, pending, partial, rejected, unknown dan timeout. Pastikan retry channel tidak menggandakan transaksi.

Perhatian khusus untuk otorisasi UAT. CustomerWorkflowHelper sekitar baris 53, 93, 123 dan 141 memiliki jalur lokal saat headerSwitch aktif dan kondisi header terpenuhi atau workflow dinonaktifkan. State APPROVAL_IN_PROGRESS termasuk dalam approveWorkflow di WorkflowStateNameEnum sekitar baris 27. PostAuthorizeService dapat menjalankan proses bisnis pada state itu. Audit sumber header tepercaya, gateway, interceptor dan kontrol server-side. Belum diketahui apakah pemanggil eksternal dapat memicu jalur tersebut. Jangan menganggap kontrol approval sudah memadai.

TransactionTaskHelper.checkPending sekitar baris 43 kembali lebih awal untuk non-SG. Tentukan kontrol duplikasi ID termasuk transaksi pending dan idempotency backend. Periksa pula apakah skip_event_callback, workflow consumer nonaktif dan TSI nonaktif konsisten dengan task list dan penyelesaian approval.

## 13. Adaptasi Java dan fitur regional

- CountryEnum dan SourceCountryEnum hanya berisi SG, MY, HK. SourceCountryEnum memetakan HK ke HM/HKD/WH, SG ke SM/SGD/SG, MY ke MM/MYR/MY. Jangan menebak format mobile atau source system ID dari pola ini.
- TransactionCommandHelper sekitar baris 66 mengirim sourceId, sourceCountry, groupType dan hasil deteksi mobile ke ReferenceNumberHelper. Baris 38 memanggil SourceCountryEnum.valueOf(country) untuk mobile. Jika input ID mencapai cabang itu, Java menghasilkan IllegalArgumentException sebelum pemilihan Snowflake. Bedakan country dari header dan ms.country pada PropertiesConfig. Periksa JwtTokenGenerator, TransactionTaskTypeEnum, Constant dan validasi source.
- VirtualAccountServiceImpl.buildDefaultBalanceList sekitar baris 198 hanya mengisi currency untuk SG dan MY. Untuk ID periksa apakah fallback seharusnya IDR atau mengikuti currency master account/contract. Periksa balance nol dan tanggal transaksi kosong.
- VAMSHelper, VirtualAccountServiceImpl dan BatchCreateVirtualAccountService memiliki cabang khusus HK/SG. Validasi panjang dan pemotongan customer code, company code, leading zero, master account tunggal/jamak, nomor kontrak, format VA reguler, VA lain, pembatas CSV, prefix tetap 988 dan pola nomor 10–19 digit. Bedakan contoh dokumentasi dengan logic runtime.
- Tinjau field amt_in_sgd, notification template, contact setting, TAC payload title, timezone, function code dan currency bersama pemilik kontrak. Jangan melakukan penggantian global SG menjadi ID.
- PayNow masih mencakup controller, QR, service, workflow, TAC, post-authorization, URL dan notifikasi. Konfirmasi scope produk Indonesia. Bila tidak tersedia, rencanakan pembatasan akses dan feature gating yang konsisten termasuk bean dependencies dan consumer Portfolio. Jangan mengasumsikan QRIS sebagai pengganti.

## 14. Kafka, audit dan notifikasi

- Ikuti VAOpeningListener, WorkflowListener, KafkaConsumerTopicConfig, BVVAMSNotificationProcessor, KafkaProducerService, NotificationServiceImpl, AuditLogServiceImpl, TaskListHelper dan PostAuthorizeService.
- PostAuthorizeService.isNotificationSentAsyncByVAMS sekitar baris 102 menunda notifikasi hanya untuk SG, VA_CREATE dan SUCCESSFUL. ID dapat mengirim secara sinkron. UAT juga mengaktifkan listener opening. Jika backend mengirim event yang relevan, ada risiko notifikasi ganda. Pastikan definisi accepted dan sukses final.
- VAOpeningListener mengakui pesan sebelum deserialisasi dan proses bisnis. Dengan manual_immediate ada risiko kehilangan pemrosesan ulang bila terjadi kegagalan setelah acknowledgment. Periksa channel BV, correlation ID, mapping header, payload tidak lengkap, retry, dead-letter, deduplikasi, event terlambat dan rekonsiliasi. Periksa MDC.clear dan requestSynchronizationManager.clear pada semua exit path.
- Bedakan enablement bean dengan autoStartup. Evaluasi callback workflow secara terpisah dari callback opening. Pastikan konfigurasi producer, notification, audit dan task synchronization tidak saling bertentangan. Periksa outcome saat downstream timeout atau audit dan notifikasi gagal sesudah backend sukses.

## 15. Keputusan terbuka dan urutan pekerjaan

Keputusan yang perlu bukti dari pemilik layanan atau referensi lokal yang sah:

1. Provider VAMS regional, backend existing ID atau adapter.
2. Single opening synchronous atau asynchronous serta arti status final.
3. Format VA ID, prefix, CSV, customer code dan leading zero.
4. Format mobile reference resmi.
5. Source system dan channel code ID.
6. Scope PayNow dan akses channel.
7. CFO, role dan approval matrix Indonesia.
8. Kebutuhan TSI dan pemilik task list.
9. Status penerapan Flyway dan provisioning schema.
10. Tujuan mock di SIT dan endpoint integrasi yang disetujui.
11. Mekanisme autentikasi Kafka serta mount dari platform tanpa membuka rahasia.
12. Template dan delivery notification untuk Indonesia.

Urutan yang disarankan setelah ada mandat implementasi:

1. Selaraskan Docker, property resolution, bean, health, Helm, Flyway dan pipeline. Pertahankan GitLab yang sudah cocok.
2. Pastikan customer code internal/eksternal, master account, contract, list, summary, account list, inquiry dan download.
3. Selesaikan country, sequence, entitlement, TAC, maker-checker, version, duplicate prevention, history dan audit.
4. Petakan operasi single, batch, edit, delete, timeout, partial success, reconciliation dan retry.
5. Pastikan Kafka, notifikasi, callback, task, observability, history, multi-replica, shutdown dan pembatasan fitur ID.

## 16. Hasil yang diminta dari AI berikutnya

- Ringkasan kesiapan ID, diagram arsitektur sekarang dan target, peta dependency langsung dan referensi, matrix endpoint dan payload serta state workflow.
- Matrix properti local/SIT/UAT, review migration per versi, Dockerfile, Helm dan perbandingan GitLab dengan Forex.
- Daftar P0/P1/P2 dengan file, nomor baris terbaru, bukti, dampak, usulan per file, keputusan terbuka dan kriteria penerimaan. Nyatakan bagian yang belum dapat diverifikasi statis.
- Baca source test dan fixture relevan tanpa menjalankannya. Mulai dari VADetailCorpApplicationTest, SourceCountryEnumTest, ReferenceNumberHelperTest, TransactionCommandHelperTest, CustomerCodeControllerTest, CustomerCodeServiceImplTest, InternalCustomerCodeServiceImplTest, AbstractWorkflowServiceTest, CustomerWorkflowHelperTest, CustomerWorkflowClientTest, PostAuthorizeServiceTest, VAOpeningListenerTest, WorkflowListenerTest dan VirtualAccountClientTest di Portfolio. Identifikasi gap kasus ID, termasuk input mobile, duplicate, retry, failure dan cleanup. Jangan menganggap coverage regional membuktikan dukungan ID.
- Pisahkan verifikasi statis dari hal yang memerlukan bukti runtime di luar sesi, termasuk JAR efektif, dependency resolution, bean startup, schema dan grants aktual, health probe, routing, approval, Kafka, callback, resource sizing dan deployment. Jangan menjalankan verifikasi runtime dalam sesi yang tunduk pada AGENTS.md ini.
- Jika pengguna meminta perubahan, sertakan hasil pemeriksaan diff akhir, batasan dan tautan preview sesuai aturan bagian 2. Untuk audit tanpa perubahan proyek, sampaikan hasil analisis saja.
