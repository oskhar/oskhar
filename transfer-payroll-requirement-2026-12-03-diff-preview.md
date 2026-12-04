# Pratinjau diff pembaruan requirement Payroll dan Manage Payroll

Perubahan dokumentasi berdasarkan catatan 3 Desember 2026.

````diff
diff --git a/docs/analisis-payroll-dan-manage-payroll.md b/docs/analisis-payroll-dan-manage-payroll.md
index 9ae8c3f..25fc4b3 100644
--- a/docs/analisis-payroll-dan-manage-payroll.md
+++ b/docs/analisis-payroll-dan-manage-payroll.md
@@ -2,13 +2,13 @@
 
 ## Ringkasan fitur
 
-Di snapshot ini, **Payroll Indonesia** adalah batch multi-penerima pada layanan Local Fund Transfer. **Manage Payroll** adalah nama keluarga produk FAST Management Payroll. Konsep Management Payroll juga muncul pada FAST SG dan GIRO/iGIRO. **Favorite Employee** menyediakan daftar penerima payroll IFT per organisasi. Masing-masing menggunakan kontrak dan workflow yang dijelaskan di bawah.
+Untuk ruang lingkup Indonesia, **Payroll** memakai product code `GS`, **Management Payroll** memakai `GM`, dan **Bulk File Upload** memakai `BULK`. Ketiganya digunakan dalam pemeriksaan entitlement untuk batch Local Fund Transfer dengan `transferType=PAYROLL`. Repo juga memuat produk Payroll dan Management Payroll untuk FAST serta GIRO/iGIRO, dan fitur Favorite Employee untuk Payroll IFT.
 
-[Payroll Indonesia](#payroll-indonesia-dari-draft-sampai-posting) · [Perubahan commit](#perubahan-batching-its-pada-commit-7e8355ab) · [FAST dan GIRO](#fast-manage-payroll-fast-payroll-dan-giroigiro) · [Favorite Employee](#payroll-favorite-employee) · [Temuan](#temuan-dari-inspeksi-statis) · [Lampiran kode](#inventaris-lampiran)
+[Tasks & Statuses](#requirement-tasks--statuses-payroll-indonesia) · [Payroll Indonesia](#payroll-indonesia-dari-draft-sampai-posting) · [Perubahan commit](#perubahan-batching-its-pada-commit-7e8355ab) · [FAST dan GIRO](#fast-manage-payroll-fast-payroll-dan-giroigiro) · [Favorite Employee](#payroll-favorite-employee) · [Temuan](#temuan-dari-inspeksi-statis) · [Lampiran kode](#inventaris-lampiran)
 
 | Fitur | Produk | Pintu masuk dan lokasi |
 |---|---|---|
-| Payroll Indonesia / Corporate BV | `PAYROLL`, entitlement produk `BULK`, prefix nomor referensi `IDPAY` | `POST /v1/local-fund-transfer/PAYROLL/batch/{action}`. [LocalTransferBatchController.java:26](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L26), [LocalFundTransferTypeEnum.java:28](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferTypeEnum.java#L28) |
+| Payroll dan Manage Payroll Indonesia / Corporate BV | Transfer type `PAYROLL`, entitlement `GS` / `GM` / `BULK`, prefix nomor referensi `IDPAY` | `POST /v1/local-fund-transfer/PAYROLL/batch/{action}`. [LocalTransferBatchController.java:26](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L26), [LocalFundTransferTypeEnum.java:28](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferTypeEnum.java#L28) |
 | Favorite Employee untuk Payroll IFT | `ITSO` | `POST /v1/payroll/ift/employees`, `GET /v1/payroll/ift/employees?currency=…`, `GET /v1/payroll/ift/employees/{id}`. [FavoriteEmployeeController.java:30](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/FavoriteEmployeeController.java#L30) |
 | FAST Payroll lama | `FS` | `/v1/payroll/transactions`. [FastPayrollController.java:37](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/FastPayrollController.java#L37), [FastTransferConstants.java:25](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/constant/FastTransferConstants.java#L25) |
 | FAST Manage Payroll lama | `FM` | `/v1/manage-payroll/transactions`. [FastManagementPayrollController.java:36](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/FastManagementPayrollController.java#L36), [FastTransferConstants.java:26](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/constant/FastTransferConstants.java#L26) |
@@ -18,6 +18,48 @@ Di snapshot ini, **Payroll Indonesia** adalah batch multi-penerima pada layanan
 | GIRO / iGIRO Management Payroll | `GM` / `IMO`; function code `GM` / `IM` | `/v1/giro-mgmt-payroll`. [GIROMgmtPayrollController.java:49](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/corporate/controller/GIROMgmtPayrollController.java#L49), [GIROConstants.java:31](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/constant/GIROConstants.java#L31) |
 | Integrasi Payroll Engine | SFTP, CMS, repush BEI | Jalur batch memanggil SFTP dan CMS. Controller test menyediakan `/v1/payroll-engine` di balik flag. [PayrollTransferStrategy.java:94](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L94), [PayrollEngineTestController.java:26](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/PayrollEngineTestController.java#L26) |
 
+## Requirement Tasks & Statuses Payroll Indonesia
+
+Catatan 3 Desember 2026 menempatkan Payroll dan Manage Payroll di **Tasks & Statuses → Tasks → tab Transaction → filter Type: Payroll**. Pengguna membuka **View details** dengan memilih baris. Tampilan mengikuti halaman **Review** pada Transaction Repository dan menambahkan status transaksi, **Your OCBC ref no**, serta **Submitted by** dari pengguna pembuat transaksi. [Catatan requirement 2026-12-03.md](../../../upload/2026-12-03.md)
+
+### Product code dan controller batch
+
+| Product code | Nama di requirement | Penggunaan pada jalur Payroll LFT |
+|---|---|---|
+| `GS` | Payroll | Salah satu kode entitlement yang diterima controller batch dan validasi rekening debit Payroll. |
+| `GM` | Management Payroll | Salah satu kode entitlement yang diterima controller batch dan validasi rekening debit Payroll. |
+| `BULK` | Bulk File Upload | Kode entitlement yang diterima controller batch dan validasi rekening debit. Enum LFT juga memetakan Payroll ke `BULK` sebagai kode produk workflow dan kalender. |
+
+Base mapping adalah `/v1/local-fund-transfer/{transferType}/batch`. Untuk ketiga entitlement itu, jalur Payroll menggunakan `transferType=PAYROLL`, misalnya `POST /v1/local-fund-transfer/PAYROLL/batch/AUTH_APPROVE`. Registry mencari strategi menggunakan `getTransferType()`, dan strategi Payroll mendaftarkan `PAYROLL`. Pada workflow start, `transactionType` dan rule parameter `Product` memakai entitlement `BULK`. Filter UI **Payroll** perlu mengikuti pemetaan itu saat memakai data workflow. Kode filter pada aplikasi pemanggil belum terlihat pada repo ini. [LocalTransferBatchController.java:26](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L26), [LocalFundTransferActionConstant.java:25](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/constant/LocalFundTransferActionConstant.java#L25), [LocalFundTransferTypeEnum.java:27](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferTypeEnum.java#L27), [LocalFundTransferStrategyRegistry.java:17](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferStrategyRegistry.java#L17), [PayrollTransferStrategy.java:69](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L69), [LocalFundTransferWorkflowService.java:80](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L80), [LocalFundTransferWorkflowService.java:287](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L287)
+
+### Field daftar transaksi dan detail
+
+| Field yang diminta | Sumber data backend yang ditemukan |
+|---|---|
+| **Payee Name** atau **Count of payee** jika lebih dari satu | Payload workflow memuat `groupDetail.recipientName` dari payee pertama yang dimuat strategi dan `groupDetail.totalRecords` dari master. Pada detail, satu payee memiliki `payeeInformation.beneficiaryName`; beberapa payee tersedia di `detail.trxRecords[].beneficiaryAccountName`. [PayrollTransferStrategy.java:393](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L393), [LocalFundTransferWorkflowService.java:345](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L345), [LocalFundTransferService.java:1476](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1476), [LocalFundTransferConverter.java:1384](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1384), [LocalFundTransferConverter.java:1402](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1402) |
+| **Amount transferred – ccy** dan **Value date – Type Payroll** | Payload workflow membawa `groupDetail.totalAmount`, `currencyCode` dan `valueDate`. Respons detail multi-payee memuat `totalTransactionAmount`, `currencyCode`, `effectiveDate` serta tipe produk `PAYROLL` yang dipetakan ke `transferType` pada respons luar. Respons single-payee memakai `amount`, `currency`, dan `effectiveDate`. [LocalFundTransferWorkflowService.java:336](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L336), [LocalFundTransferConverter.java:1287](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1287), [LocalFundTransferConverter.java:1374](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1374), [LocalFundTransferService.java:1497](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1497) |
+| **Your Account** dan **Remarks** | Rekening debit tersedia di `groupDetail.account` dan pada detail transaksi. Remark tersedia sebagai `paymentRemark` untuk satu payee dan `trxRecords[].transactionRemark` per payee untuk batch. Builder ringkasan workflow tidak menetapkan field remark tingkat grup, sehingga ringkasan remark untuk list multi-payee belum terlihat kontraknya. [LocalFundTransferWorkflowService.java:344](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L344), [LocalFundTransferWorkflowService.java:391](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L391), [LocalFundTransferConverter.java:1244](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1244), [LocalFundTransferConverter.java:1278](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1278), [LocalFundTransferConverter.java:1384](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1384) |
+| **OCBC ref no / Your OCBC ref no** | Nomor bank berasal dari `master.bankRef`, tersedia sebagai `detail.referenceNumber` pada payload workflow dan `bankReferenceNo` pada respons single-payee dan action batch. `customerReferenceNo` memakai referensi pelanggan. Converter detail multi-payee tidak menyetel `bankReferenceNo` di DTO batch. [LocalFundTransferWorkflowService.java:334](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L334), [LocalFundTransferConverter.java:1287](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1287), [LocalFundTransferConverter.java:1377](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1377), [LocalTransferBatchService.java:480](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L480) |
+| **Submitted by** | Requirement meminta pengguna pembuat transaksi. Master menyimpan identitas pembuat di `createdBy` dari JWT subject. Mapper detail web tidak menetapkan `submittedBy` khusus. Resolver mobile menggunakan nama aktor `SUBMIT`/`SINGLE_ACCESS` dari history jika tersedia. Pembuat dan pengaju perlu dicocokkan sebelum field mobile dipakai untuk memenuhi requirement. [LocalFundTransferConverter.java:77](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L77), [LocalFundTransferService.java:1457](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1457), [SubmittedByResolver.java:17](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/SubmittedByResolver.java#L17) |
+| **Status transaction** pada **View details** | `GET /v1/local-fund-transfer/task-detail/{workflow-id}` mengambil workflow task beserta data detail Payroll. Respons luar menyalin properti workflow, termasuk state. Master menyimpan `businessStatusId`, misalnya `AUTHORISED`, `COMPLETED`, atau `FAILED`. State workflow dan status posting mengikuti tahap yang berbeda dan perlu dipilih sesuai konteks tampilan. [LocalFundTransferController.java:632](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java#L632), [LocalFundTransferService.java:1414](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1414), [TaskDetailResponseDTO.java:14](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/response/TaskDetailResponseDTO.java#L14), [PayrollTransferStrategy.java:112](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L112) |
+
+Daftar, filter, halaman Review/View details, dan komposisi field layar merupakan requirement aplikasi pemanggil. Controller batch di repo ini menangani action `POST`. Endpoint detail web menggunakan UUID workflow, lalu mengambil UUID transaksi dari `workflowTask.transactionId` untuk memuat master Payroll. Action batch mengharapkan UUID tersebut pada `masterTransactionId` di body. Perhatikan bahwa mapper detail multi-payee saat ini mengisi field `detail.masterTransactionId` dengan `master.clientRef`. [LocalTransferBatchController.java:76](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L76), [LocalFundTransferService.java:1430](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1430), [LocalFundTransferConverter.java:1287](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/converter/LocalFundTransferConverter.java#L1287), [LocalTransferBatchService.java:202](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L202)
+
+### Tombol, 2FA, penolakan dan audit
+
+| Requirement | Implementasi yang terlihat |
+|---|---|
+| **Tombol sesuai hak maker/authoriser dan status** | Anotasi action batch memeriksa entitlement menggunakan aksi pada URL. Service meneruskan aksi ke workflow. Kebijakan detail mobile menyusun kandidat berdasarkan state, lalu mencocokkannya dengan `taskActions` dari workflow dan entitlement rekening. `PENDING_VERIFICATION` memetakan Verify/Reject ke `APPROVE`/`REJECT`, sedangkan `PENDING_APPROVAL` memetakan Authorise/Reject ke `AUTH_APPROVE`/`AUTH_REJECT`. Perilaku tombol web belum dapat diverifikasi dari repo ini. [LocalTransferBatchController.java:75](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L75), [LocalTransferBatchService.java:225](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L225), [DefaultTaskDetailActionPolicy.java:28](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/spi/DefaultTaskDetailActionPolicy.java#L28), [TaskDetailActionResolver.java:28](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java#L28) |
+| **Approve dengan 2FA transaction signing sesuai tipe token pengguna** | Untuk authorisation, panggil `POST /v1/local-fund-transfer/PAYROLL/batch/AUTH_APPROVE`. Ketika `authorizationId` kosong, backend meminta TAC dengan payload jumlah, mata uang, referensi dan value date. Respons challenge membawa daftar tipe otorisasi, tipe yang dikembalikan layanan TAC, ID transaksi otorisasi, dan data challenge. Panggilan berikutnya dengan ID otorisasi memverifikasi status melalui layanan TAC. Action `APPROVE` melewati cabang TAC ini. Pemilihan atau konfirmasi tipe token pada UI bergantung pada layanan otorisasi dan aplikasi pemanggil. [LocalTransferBatchService.java:225](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L225), [LocalTransferBatchService.java:444](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L444), [LocalFundTransferTACService.java:32](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferTACService.java#L32), [LocalFundTransferTACService.java:77](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferTACService.java#L77) |
+| **Reject menampilkan modal untuk alasan penolakan** | `REJECT` dan `AUTH_REJECT` tersedia pada action batch. DTO action hanya memuat `masterTransactionId` dan field otorisasi. Properti tambahan diabaikan oleh Jackson. Service batch saat ini tidak meneruskan atau menyimpan alasan dari modal. [LocalTransferBatchController.java:75](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L75), [LocalTransferBatchActionRequestDTO.java:8](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/batch_transfer/LocalTransferBatchActionRequestDTO.java#L8), [LocalTransferBatchService.java:225](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L225) |
+| **Halaman konfirmasi setelah 2FA sukses** | Respons action batch memetakan state workflow `APPROVAL_IN_PROGRESS` atau `APPROVED` ke `AUTHORISED` dan menyertakan UUID transaksi, nomor referensi bank, serta workflow ID. UI perlu menunggu hasil workflow setelah TAC, terutama jika otorisasi bertingkat. `AUTHORISED` menandai persetujuan dan kesiapan posting. Hasil akhir posting memakai `COMPLETED` atau `FAILED`. [LocalTransferBatchService.java:480](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L480), [LocalTransferBatchService.java:494](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L494), [PayrollTransferStrategy.java:156](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L156) |
+| **Halaman konfirmasi setelah reject menampilkan alasan** | Respons action batch memetakan state `REJECTED` ke `REJECTED`. Builder respons action tidak mengisi `rejectReason`, walaupun field itu tersedia pada DTO respons umum. Kontrak backend untuk menyimpan dan mengembalikan alasan dari action batch masih diperlukan untuk memenuhi requirement layar. [LocalTransferBatchService.java:480](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L480), [LocalTransferBatchService.java:494](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L494), [ResponseLocalTransferDTO.java:55](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/local_fund_transfer/response/ResponseLocalTransferDTO.java#L55) |
+| **Audit trail Payroll** | `SUBMIT` mencatat audit pengajuan. Action workflow yang mencapai akhir `processAction` mencatat audit action, termasuk approve dan reject. `AUTH_APPROVE` dinormalisasi menjadi `APPROVE` pada activity status. Worker CMS mencoba menulis audit sistem `EXECUTE` saat berhasil dan saat exception yang ditangani. Layanan audit mencatat ID master, referensi bank dan produk. Tampilan audit trail untuk pengguna belum dapat diverifikasi dari repo ini. [LocalTransferBatchService.java:190](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L190), [LocalTransferBatchService.java:239](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L239), [LFTAuditLogService.java:93](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/LFTAuditLogService.java#L93), [LFTAuditLogService.java:177](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/LFTAuditLogService.java#L177), [PayrollTransferStrategy.java:156](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L156), [PayrollTransferStrategy.java:200](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L200) |
+
+**Akses ke detail Payroll.** Anotasi `VIEW` pada endpoint task detail web dan mobile mencantumkan `BIFAST`, `RTGS`, `LLG`, `QP`, `DTTO`, `ITOA`, dan `ITSO`. Pengguna yang hanya memiliki `GS`, `GM`, atau `BULK` tidak tercakup dalam daftar anotasi itu. Service web sudah memiliki cabang `PAYROLL`. Registry mobile yang diperiksa memiliki provider `ITSO`, `ITOA`, `DTTO`, dan `BIFAST`, sehingga Payroll masuk ke tampilan minimal jika permintaannya lolos pemeriksaan akses. [LocalFundTransferController.java:632](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java#L632), [LocalFundTransferController.java:655](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java#L655), [LocalFundTransferService.java:1452](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1452), [MobileTaskDetailService.java:68](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/MobileTaskDetailService.java#L68), [MinimalTaskDetailContentProvider.java:15](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/MinimalTaskDetailContentProvider.java#L15)
+
+[Lihat cuplikan kode untuk requirement Tasks & Statuses](#kode-untuk-requirement-tasks--statuses)
+
 ## Payroll Indonesia dari draft sampai posting
 
 ### API, validasi dan penyimpanan
@@ -115,6 +157,370 @@ Dokumentasi yang sudah tersedia dapat dipakai sebagai referensi konteks. Perbeda
 
 Setiap blok kode lampiran mempunyai path relatif, rentang baris, dan angka sumber di sisi kiri. Buka bagian yang sesuai atau cari nama file dengan pencarian editor. Bagian awal memuat tautan langsung ke lokasi implementasi yang dirujuk.
 
+## Kode untuk requirement Tasks & Statuses
+
+Cuplikan ini menunjukkan kontrak yang dirujuk pada pemetaan requirement. Nomor baris mengikuti snapshot source workspace.
+
+<details>
+<summary>LocalTransferBatchController.java — Base route dan entitlement serta action batch.</summary>
+
+`ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java`
+
+[LocalTransferBatchController.java:24](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L24) · L24–L39
+
+```java
+   24 | @RestController
+   25 | @RequiredArgsConstructor
+   26 | @RequestMapping("/v1/local-fund-transfer/{transferType}/batch")
+   27 | public class LocalTransferBatchController {
+   28 |     private final LocalTransferBatchService localTransferBatchService;
+   29 |
+   30 |     @Operation(summary = "Save a multi-payee local transfer batch")
+   31 |     @PostMapping("/{action:SAVE}")
+   32 |     @ValidatedCustEntitlementAction(
+   33 |             productCode = {
+   34 |                     LocalFundTransferActionConstant.PRODUCT_CODE_QP,
+   35 |                     LocalFundTransferActionConstant.PRODUCT_CODE_BIFAST,
+   36 |                     LocalFundTransferActionConstant.PRODUCT_CODE_LLG,
+   37 |                     LocalFundTransferActionConstant.PRODUCT_CODE_GS,
+   38 |                     LocalFundTransferActionConstant.PRODUCT_CODE_GM,
+   39 |                     LocalFundTransferActionConstant.PRODUCT_CODE_BULK
+```
+
+[LocalTransferBatchController.java:75](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L75) · L75–L100
+
+```java
+   75 |     @Operation(summary = "Maker-checker workflow action on a local transfer batch")
+   76 |     @PostMapping("/{action:APPROVE|AUTH_APPROVE|AUTH_REJECT|REJECT|RECALL|CANCEL}")
+   77 |     @ValidatedCustEntitlementAction(
+   78 |             productCode = {
+   79 |                     LocalFundTransferActionConstant.PRODUCT_CODE_QP,
+   80 |                     LocalFundTransferActionConstant.PRODUCT_CODE_BIFAST,
+   81 |                     LocalFundTransferActionConstant.PRODUCT_CODE_LLG,
+   82 |                     LocalFundTransferActionConstant.PRODUCT_CODE_GS,
+   83 |                     LocalFundTransferActionConstant.PRODUCT_CODE_GM,
+   84 |                     LocalFundTransferActionConstant.PRODUCT_CODE_BULK
+   85 |             },
+   86 |             pathAction = "action",
+   87 |             productsCondition = ConditionEnum.OR
+   88 |     )
+   89 |     public ResponseLocalTransferDTO action(@PathVariable String transferType,
+   90 |                                            @PathVariable String action,
+   91 |                                            @RequestBody LocalTransferBatchActionRequestDTO request) {
+   92 |         return localTransferBatchService.processAction(transferType, action, request);
+   93 |     }
+   94 |
+   95 |     @Operation(summary = "Approve a local transfer batch using the product strategy")
+   96 |     @PostMapping("/{masterTransactionId}/APPROVE")
+   97 |     public LocalTransferBatchApprovalResponseDTO approve(@PathVariable String transferType,
+   98 |                                                          @PathVariable UUID masterTransactionId) {
+   99 |         return localTransferBatchService.approve(transferType, masterTransactionId);
+  100 |     }
+```
+
+</details>
+
+<details>
+<summary>LocalFundTransferTypeEnum.java — Pemetaan transfer type ke entitlement dan prefix referensi.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferTypeEnum.java`
+
+[LocalFundTransferTypeEnum.java:19](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferTypeEnum.java#L19) · L19–L28
+
+```java
+   19 | public enum LocalFundTransferTypeEnum {
+   20 |     RTGS("RTGS", LocalFundTransferActionConstant.PRODUCT_CODE_RTGS, "IDRTGS", "RTGS"),
+   21 |     LLG("LLG", LocalFundTransferActionConstant.PRODUCT_CODE_LLG, "IDLLG", "LLG"),
+   22 |     ITOA("ITOA", LocalFundTransferActionConstant.PRODUCT_CODE_ITOA, "IDOFT", "Own Fund Transfer"),
+   23 |     DTTO("DTTO", LocalFundTransferActionConstant.PRODUCT_CODE_DTTO, "IDTT", "Telegraphic Transfer"),
+   24 |     ITSO("ITSO", LocalFundTransferActionConstant.PRODUCT_CODE_ITSO, "IDIFT", "Internal Fund Transfer"),
+   25 |     QP("QP",  LocalFundTransferActionConstant.PRODUCT_CODE_QP, "IDOLT", "Online Transfer"),
+   26 |     BIFAST("BIFAST", LocalFundTransferActionConstant.PRODUCT_CODE_BIFAST, "IDFAST", "BI Fast"),
+   27 |     // PAYROLL is an internal transfer type; its entitlement/calendar product is the customer function code BULK.
+   28 |     PAYROLL("PAYROLL", LocalFundTransferActionConstant.PRODUCT_CODE_BULK, "IDPAY", "Payroll Transfer");
+```
+
+</details>
+
+<details>
+<summary>LocalFundTransferWorkflowService.java — Payload workflow untuk ringkasan, referensi, rekening dan penerima.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java`
+
+[LocalFundTransferWorkflowService.java:327](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L327) · L327–L369
+
+```java
+  327 |     private HashMap<String, Serializable> buildWorkflowDetail(LocalFundTransfer master,
+  328 |                                                                 RequestLocalTransferDTO<?> request,
+  329 |                                                                 String transferType, String taskAction) {
+  330 |         HashMap<String, Serializable> detail = new HashMap<>();
+  331 |         detail.put("taskAction", taskAction);  // handle skip single access
+  332 |         detail.put("paymentMasterId", master.getPaymentMasterId().toString());
+  333 |         detail.put("transactionType", transferType);
+  334 |         detail.put("referenceNumber", stringValue(request.getBankReferenceNo(), master.getBankRef()));
+  335 |
+  336 |         HashMap<String, Serializable> groupDetail = new HashMap<>();
+  337 |         groupDetail.put("customerReferenceNo", stringValue(request.getCustomerReferenceNo(), master.getClientRef()));
+  338 |         groupDetail.put("orgId", master.getOrgCd());
+  339 |         groupDetail.put("totalAmount", valueOf(request.getAmount(), master.getPaymentAmount()));
+  340 |         groupDetail.put("currencyCode", stringValue(request.getCurrency(), master.getPaymentCurrency()));
+  341 |         groupDetail.put("valueDate", request.getEffectiveDate() == null
+  342 |                 ? master.getEffectiveDate().toString()
+  343 |                 : request.getEffectiveDate().toString());
+  344 |         groupDetail.put("account", buildAccountDetail(master, request));
+  345 |         groupDetail.put("totalRecords", master.getTotalItems());
+  346 |
+  347 |         PayeeInformationDTO payee = request.getPayeeInformation();
+  348 |         if (payee != null) {
+  349 |             groupDetail.put("recipientName", payee.getBeneficiaryName());
+  350 |             groupDetail.put("beneficiaryAccountNo", payee.getBeneficiaryAccountNo());
+  351 |             groupDetail.put("beneficiaryAccountCurrency", payee.getBeneficiaryAccountCurrency());
+  352 |             groupDetail.put("beneficiaryBankName", payee.getBeneficiaryBankName());
+  353 |         }
+  354 |
+  355 |         detail.put("groupDetail", groupDetail);
+  356 |
+  357 |         List<FundTransferUnderlyingDoc> underlyingDocs =
+  358 |                 fundTransferUnderlyingDocRepository.findByPaymentMasterId(master.getPaymentMasterId());
+  359 |         if (!underlyingDocs.isEmpty()) {
+  360 |             detail.put("underlyingDocuments", (Serializable) buildUnderlyingDocuments(underlyingDocs));
+  361 |         }
+  362 |
+  363 |         if (request.getTransferDetail() != null) {
+  364 |             Map<String, Object> transferDetail = objectMapper.convertValue(request.getTransferDetail(),
+  365 |                     new TypeReference<>() {});
+  366 |             detail.put("transferDetail", new HashMap<>(transferDetail));
+  367 |         }
+  368 |         return detail;
+  369 |     }
+```
+
+</details>
+
+<details>
+<summary>LocalFundTransferController.java — Endpoint web dan entitlement VIEW.</summary>
+
+`ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java`
+
+[LocalFundTransferController.java:632](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java#L632) · L632–L652
+
+```java
+  632 |     @GetMapping(value = "/task-detail/{workflow-id}", produces = MediaType.APPLICATION_JSON_VALUE)
+  633 |     @ValidatedCustEntitlementAction(productCode = {
+  634 |             LocalFundTransferActionConstant.PRODUCT_CODE_BIFAST,
+  635 |             LocalFundTransferActionConstant.PRODUCT_CODE_RTGS,
+  636 |             LocalFundTransferActionConstant.PRODUCT_CODE_LLG,
+  637 |             LocalFundTransferActionConstant.PRODUCT_CODE_QP,
+  638 |             LocalFundTransferActionConstant.PRODUCT_CODE_DTTO,
+  639 |             LocalFundTransferActionConstant.PRODUCT_CODE_ITOA,
+  640 |             LocalFundTransferActionConstant.PRODUCT_CODE_ITSO
+  641 |     },
+  642 |             actionCode = "VIEW",
+  643 |             productsCondition = ConditionEnum.OR)
+  644 |     @Operation(summary = "Inquiry task details by workflow task id")
+  645 |     public BaseResponse<TaskDetailResponseDTO> getTaskDetails(
+  646 |             @Parameter(hidden = true) HttpServletRequest request,
+  647 |             @PathVariable(name = "workflow-id") UUID workflowId) {
+  648 |         return BaseResponse.<TaskDetailResponseDTO>builder()
+  649 |                 .status(ResponseStatusEnum.SUCCESS)
+  650 |                 .data(localFundTransferService.getFundTransferTaskDetailsByWorkFlowId(workflowId))
+  651 |                 .build();
+  652 |     }
+```
+
+</details>
+
+<details>
+<summary>TaskDetailActionResolver.java — Penyaringan tombol menurut workflow dan entitlement pada jalur mobile.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java`
+
+[TaskDetailActionResolver.java:28](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/core/TaskDetailActionResolver.java#L28) · L28–L52
+
+```java
+   28 |     public List<TaskDetailAction> resolve(TaskDetailActionPolicy policy, TaskDetailContext ctx) {
+   29 |         List<ActionCandidate> candidates = policy.candidates(ctx.master(), ctx.workflowStateName());
+   30 |         if (candidates.isEmpty()) {
+   31 |             return List.of();
+   32 |         }
+   33 |         List<String> taskActions = ctx.workflowTask().getTaskActions();
+   34 |         if (taskActions == null || taskActions.isEmpty()) {
+   35 |             return List.of();
+   36 |         }
+   37 |         Set<String> entitled = entitlementReader.getEntitledActions(
+   38 |                 ctx.master().getProductCode(), ctx.master().getDebitAccountNo());
+   39 |         if (entitled.isEmpty()) {
+   40 |             return List.of();
+   41 |         }
+   42 |         return candidates.stream()
+   43 |                 .filter(candidate -> taskActions.contains(candidate.workflowAction()))
+   44 |                 .filter(candidate -> entitled.contains(candidate.actionType())
+   45 |                         || entitled.contains(candidate.workflowAction()))
+   46 |                 .sorted(Comparator.comparingInt(candidate -> ACTION_ORDER.indexOf(candidate.action())))
+   47 |                 .map(candidate -> TaskDetailAction.builder()
+   48 |                         .action(candidate.action())
+   49 |                         .actionType(candidate.actionType())
+   50 |                         .build())
+   51 |                 .toList();
+   52 |     }
+```
+
+</details>
+
+<details>
+<summary>LocalTransferBatchActionRequestDTO.java — Kontrak body untuk action batch.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/batch_transfer/LocalTransferBatchActionRequestDTO.java`
+
+[LocalTransferBatchActionRequestDTO.java:8](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/model/dto/batch_transfer/LocalTransferBatchActionRequestDTO.java#L8) · L8–L18
+
+```java
+    8 | @Data
+    9 | @NoArgsConstructor
+   10 | @AllArgsConstructor
+   11 | @JsonIgnoreProperties(ignoreUnknown = true)
+   12 | public class LocalTransferBatchActionRequestDTO {
+   13 |     private String masterTransactionId;
+   14 |     private String authorizationId;
+   15 |     private String authorizationStatus;
+   16 |     private String authorizationTransactionId;
+   17 |     private String authorizationTypeCode;
+   18 | }
+```
+
+</details>
+
+<details>
+<summary>LocalTransferBatchService.java — Otorisasi, audit action dan pemetaan status untuk konfirmasi.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java`
+
+[LocalTransferBatchService.java:225](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L225) · L225–L244
+
+```java
+  225 |         WorkflowAction workflowAction = WorkflowAction.valueOf(action);
+  226 |         RequestLocalTransferDTO<?> persisted = strategy.reloadPersistedRequest(masterId);
+  227 |         persisted.setAuthorizationId(request.getAuthorizationId());
+  228 |         persisted.setAuthorizationStatus(request.getAuthorizationStatus());
+  229 |         persisted.setAuthorizationTransactionId(request.getAuthorizationTransactionId());
+  230 |         persisted.setAuthorizationTypeCode(request.getAuthorizationTypeCode());
+  231 |
+  232 |         if (WorkflowAction.AUTH_APPROVE.equals(workflowAction)) {
+  233 |             ResponseLocalTransferDTO tacResponse = handleTac(persisted, action);
+  234 |             if (tacResponse != null) {
+  235 |                 return tacResponse;
+  236 |             }
+  237 |         }
+  238 |
+  239 |         WorkflowTaskDTO workflowTask = workflowService.startOrTransition(
+  240 |                 master, persisted, transferType, workflowAction, false, REQUIRES_REVIEW);
+  241 |         RequestHeader header = requestSynchronizationManager.getCurrentRequestHeader();
+  242 |         lftAuditLogService.saveTransferAuditLog(master, header, action, master);
+  243 |         return buildWorkflowResponse(master, action, workflowTask);
+  244 |     }
+```
+
+[LocalTransferBatchService.java:444](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L444) · L444–L508
+
+```java
+  444 |     private ResponseLocalTransferDTO handleTac(RequestLocalTransferDTO<?> request, String action) {
+  445 |         String transactionId = StringUtils.isBlank(request.getAuthorizationTransactionId())
+  446 |                 ? UUID.randomUUID().toString() : request.getAuthorizationTransactionId();
+  447 |         if (StringUtils.isBlank(request.getAuthorizationId())) {
+  448 |             localFundTransferTACService.requestTac(request, transactionId);
+  449 |         } else {
+  450 |             localFundTransferTACService.verifyTac(request, transactionId);
+  451 |         }
+  452 |         if (OtpStatus.TAC_REQUIRED.getStatus().equals(request.getAuthorizationStatus())) {
+  453 |             return buildTacResponse(request, action);
+  454 |         }
+  455 |         if (!OtpStatus.SUCCESS.getStatus().equals(request.getAuthorizationStatus())) {
+  456 |             throw new GenericAuthenticationException(FundTransferErrorCode.TAC_FAILURE,
+  457 |                     "TAC authentication failed for " + request.getCustomerReferenceNo());
+  458 |         }
+  459 |         return null;
+  460 |     }
+  461 |
+  462 |     private ResponseLocalTransferDTO buildTacResponse(RequestLocalTransferDTO<?> request, String action) {
+  463 |         return ResponseLocalTransferDTO.builder()
+  464 |                 .paymentMasterId(request.getPaymentMasterId())
+  465 |                 .action(action)
+  466 |                 .status(request.getAuthorizationStatus())
+  467 |                 .bankReferenceNo(request.getBankReferenceNo())
+  468 |                 .authorizationId(request.getAuthorizationId())
+  469 |                 .authorizationStatus(request.getAuthorizationStatus())
+  470 |                 .authorizationTransactionId(request.getAuthorizationTransactionId())
+  471 |                 .availableAuthorizationTypeCode(request.getAvailableAuthorizationTypeCode())
+  472 |                 .challengeCode(request.getChallengeCode())
+  473 |                 .maskedMobileNo(request.getMaskedMobileNo())
+  474 |                 .maskedEmailAddress(request.getMaskedEmailAddress())
+  475 |                 .authorizationTypeCode(request.getAuthorizationTypeCode())
+  476 |                 .requireChallengeCode(request.isRequireChallengeCode())
+  477 |                 .build();
+  478 |     }
+  479 |
+  480 |     private ResponseLocalTransferDTO buildWorkflowResponse(LocalFundTransfer master, String action,
+  481 |                                                            WorkflowTaskDTO workflowTask) {
+  482 |         return ResponseLocalTransferDTO.builder()
+  483 |                 .paymentMasterId(master.getPaymentMasterId())
+  484 |                 .action(action)
+  485 |                 .status(resolveResponseStatus(master, workflowTask))
+  486 |                 .bankReferenceNo(master.getBankRef())
+  487 |                 .workflowId(workflowTask != null ? workflowTask.getId() : master.getWorkflowTaskId())
+  488 |                 .workflowIdBbo(master.getBboWorkflowTaskId())
+  489 |                 .isRecurring(isRecurring(master))
+  490 |                 .recurringData(recurringData(master, master.getPaymentMasterId()))
+  491 |                 .build();
+  492 |     }
+  493 |
+  494 |     private String resolveResponseStatus(LocalFundTransfer master, WorkflowTaskDTO workflowTask) {
+  495 |         if (workflowTask != null && workflowTask.getState() != null) {
+  496 |             String state = workflowTask.getState().getStateName();
+  497 |             if ("PENDING_VERIFICATION".equals(state) || "PENDING_APPROVAL".equals(state)) {
+  498 |                 return LocalFundTransferStatusConstants.STATUS_PENDING;
+  499 |             }
+  500 |             if ("APPROVAL_IN_PROGRESS".equals(state) || "APPROVED".equals(state)) {
+  501 |                 return LocalFundTransferStatusConstants.STATUS_AUTHORISED;
+  502 |             }
+  503 |             if ("REJECTED".equals(state) || "CANCELLED".equals(state)) {
+  504 |                 return LocalFundTransferStatusConstants.STATUS_REJECTED;
+  505 |             }
+  506 |         }
+  507 |         return master.getBusinessStatusId();
+  508 |     }
+```
+
+</details>
+
+<details>
+<summary>SubmittedByResolver.java — Identitas submit dari workflow history untuk mobile.</summary>
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/SubmittedByResolver.java`
+
+[SubmittedByResolver.java:17](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/mobile/taskdetail/support/SubmittedByResolver.java#L17) · L17–L33
+
+```java
+   17 |     public static String resolve(WorkflowTaskWithHistoryDTO task) {
+   18 |         if (task == null) {
+   19 |             return null;
+   20 |         }
+   21 |         List<WorkflowTaskHistoryDTO> histories = task.getWorkflowTaskHistories();
+   22 |         if (histories != null && !histories.isEmpty()) {
+   23 |             WorkflowTaskHistoryDTO submit = null;
+   24 |             for (WorkflowTaskHistoryDTO history : histories) {
+   25 |                 if (history != null && SUBMIT_ACTIONS.contains(history.getTaskAction())) {
+   26 |                     submit = history;
+   27 |                 }
+   28 |             }
+   29 |             WorkflowTaskHistoryDTO pick = submit != null ? submit : histories.get(0);
+   30 |             return StringUtils.isBlank(pick.getTaskActionedByName()) ? null : pick.getTaskActionedByName();
+   31 |         }
+   32 |         return StringUtils.isBlank(task.getTaskActionedByName()) ? null : task.getTaskActionedByName();
+   33 |     }
+```
+
+</details>
+
 ## Kode yang terdampak pada commit `7e8355ab`
 
 Nomor baris di bawah mengikuti file hasil penerapan diff pada salinan sementara. Blob keempat file telah cocok dengan hash pascacommit di patch. Lampiran setelah bagian ini masih menunjukkan source snapshot workspace.
````
