# Pratinjau diff pembaruan dokumentasi Payroll

Perubahan dokumen berdasarkan patch commit `7e8355ab8191f02938e374c06141f43410d135c8`.

````diff
diff --git a/docs/analisis-payroll-dan-manage-payroll.md b/docs/analisis-payroll-dan-manage-payroll.md
index 038248a..9ae8c3f 100644
--- a/docs/analisis-payroll-dan-manage-payroll.md
+++ b/docs/analisis-payroll-dan-manage-payroll.md
@@ -4,7 +4,7 @@
 
 Di snapshot ini, **Payroll Indonesia** adalah batch multi-penerima pada layanan Local Fund Transfer. **Manage Payroll** adalah nama keluarga produk FAST Management Payroll. Konsep Management Payroll juga muncul pada FAST SG dan GIRO/iGIRO. **Favorite Employee** menyediakan daftar penerima payroll IFT per organisasi. Masing-masing menggunakan kontrak dan workflow yang dijelaskan di bawah.
 
-[Payroll Indonesia](#payroll-indonesia-dari-draft-sampai-posting) · [FAST dan GIRO](#fast-manage-payroll-fast-payroll-dan-giroigiro) · [Favorite Employee](#payroll-favorite-employee) · [Temuan](#temuan-dari-inspeksi-statis) · [Lampiran kode](#inventaris-lampiran)
+[Payroll Indonesia](#payroll-indonesia-dari-draft-sampai-posting) · [Perubahan commit](#perubahan-batching-its-pada-commit-7e8355ab) · [FAST dan GIRO](#fast-manage-payroll-fast-payroll-dan-giroigiro) · [Favorite Employee](#payroll-favorite-employee) · [Temuan](#temuan-dari-inspeksi-statis) · [Lampiran kode](#inventaris-lampiran)
 
 | Fitur | Produk | Pintu masuk dan lokasi |
 |---|---|---|
@@ -24,8 +24,8 @@ Di snapshot ini, **Payroll Indonesia** adalah batch multi-penerima pada layanan
 
 | Tahap | Perilaku yang diimplementasikan | Lokasi |
 |---|---|---|
-| `SAVE` | Backend memaksa mode `BATCH`. Pemeriksaan batch dan setiap penerima berjalan sebelum penyimpanan. ID master dapat dibuat saat belum diberikan. Draft menyimpan master, merekonsiliasi detail lama, dan memulai atau melanjutkan workflow. Hook strategi untuk `SAVE` tidak mengunggah file. | [LocalTransferBatchController.java:30](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L30), [LocalTransferBatchService.java:94](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L94), [LocalTransferBatchService.java:292](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L292), [PayrollTransferStrategy.java:94](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L94) |
-| `SUBMIT` | Validasi batch dan detail diulang. Single access melewati pemeriksaan TAC. Service menyimpan atau memuat master, menyimpan detail, menjalankan hook upload, lalu memulai atau meneruskan workflow, mencatat ITS dan audit. Kode service bisa membentuk master ketika request tidak menyertakan ID. | [LocalTransferBatchController.java:51](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L51), [LocalTransferBatchService.java:139](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L139), [LocalTransferBatchService.java:349](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L349) |
+| `SAVE` | Backend memaksa mode `BATCH`. Pemeriksaan batch dan setiap penerima berjalan sebelum penyimpanan. ID master dapat dibuat saat belum diberikan. Draft menyimpan master, merekonsiliasi detail lama, dan memulai atau melanjutkan workflow. Hook strategi untuk `SAVE` tidak mengunggah file. Commit `7e8355ab` menambahkan sinkronisasi ITS ke jalur draft Payroll sebelum workflow. | [LocalTransferBatchController.java:30](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L30), [LocalTransferBatchService.java:94](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L94), [LocalTransferBatchService.java:292](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L292), [PayrollTransferStrategy.java:94](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L94) |
+| `SUBMIT` | Validasi batch dan detail diulang. Single access melewati pemeriksaan TAC. Service menyimpan atau memuat master, menyimpan detail, menjalankan hook upload, lalu memulai atau meneruskan workflow, mencatat ITS dan audit. Kode service bisa membentuk master ketika request tidak menyertakan ID. Commit `7e8355ab` menambah fallback pencocokan record ITS pada update batch. | [LocalTransferBatchController.java:51](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L51), [LocalTransferBatchService.java:139](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L139), [LocalTransferBatchService.java:349](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L349) |
 | `APPROVE`, `AUTH_APPROVE`, `REJECT`, `AUTH_REJECT`, `RECALL` | Action mencocokkan tipe produk dan ID master, memuat transaksi dari DB dan membawa data otorisasi. `AUTH_APPROVE` memeriksa TAC. Service meneruskan action ke workflow dan menulis audit. Perubahan status kemudian dapat diterapkan dari event workflow. | [LocalTransferBatchController.java:75](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalTransferBatchController.java#L75), [LocalTransferBatchService.java:201](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L201), [LocalFundTransferWorkflowEventListener.java:78](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/listener/LocalFundTransferWorkflowEventListener.java#L78) |
 | `CANCEL` | Jalur batch memeriksa organisasi pemilik dan menggunakan update kondisional untuk soft-delete master berstatus `NEW` atau `PENDING`. Detail tetap disimpan untuk audit. Cleanup Payroll mewarisi hook kosong. | [LocalTransferBatchService.java:62](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L62), [LocalTransferBatchService.java:267](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L267), [LocalFundTransferRepository.java:339](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/repository/LocalFundTransferRepository.java#L339), [LocalFundTransferStrategy.java:167](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferStrategy.java#L167) |
 | Detail transaksi | Endpoint task detail LFT mengambil workflow task, memeriksa organisasi dari detail workflow bila tersedia, lalu membaca hasil join master dan detail Payroll. Respons memakai bentuk batch jika detail lebih dari satu. Jalur dengan satu penerima membentuk respons detail bertipe `SINGLE`. | [LocalFundTransferController.java:632](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/LocalFundTransferController.java#L632), [LocalFundTransferService.java:1414](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1414), [LocalFundTransferService.java:1452](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1452), [LocalFundTransferService.java:1476](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferService.java#L1476), [LocalFundTransferDetailPayrollRepository.java:1](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/repository/LocalFundTransferDetailPayrollRepository.java#L1) |
@@ -37,6 +37,29 @@ Di snapshot ini, **Payroll Indonesia** adalah batch multi-penerima pada layanan
 - **Workflow.** Workflow `LOCAL_FUND_TRANSFER_MAKER_APPROVER` menyimpan task ID, versi, state, dan action. `PENDING_VERIFICATION` atau `PENDING_APPROVAL` dipetakan ke `PENDING`. `APPROVAL_IN_PROGRESS` atau `APPROVED` dipetakan ke `AUTHORISED`. `REJECTED` atau `CANCELLED` dipetakan ke `REJECTED`. Jalur batch memasukkan `requiresReview=false` saat memulai atau meneruskan workflow. Listener memeriksa identitas dan versi task sebelum mengubah status. [LocalTransferBatchService.java:67](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java#L67), [LocalFundTransferWorkflowService.java:47](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L47), [LocalFundTransferWorkflowService.java:142](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L142), [LocalFundTransferWorkflowService.java:230](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferWorkflowService.java#L230)
 - **Penerima favorit dan recurring.** Registrasi strategi simpan penerima LFT melewati produk Payroll jika strategi tidak tersedia. Favorite Employee memiliki API dan penyimpanan sendiri. Batch LFT juga memiliki infrastruktur recurring lintas produk, tetapi registry kebijakan pada snapshot ini tidak mengaktifkan Payroll sebagai produk recurring. [LftPayeeSaveService.java:23](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LftPayeeSaveService.java#L23), [SavePayeeContext.java:42](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/strategy/SavePayeeContext.java#L42), [RecurringProductPolicyRegistry.java:29](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/recurring/policy/RecurringProductPolicyRegistry.java#L29), [FavoriteEmployeeController.java:30](../ms-fund-transfer-svc/src/main/java/com/ocbc/ms/fundtransfer/svc/bv/corporate/controller/FavoriteEmployeeController.java#L30)
 
+### Perubahan batching ITS pada commit `7e8355ab`
+
+Commit ini mengubah cara Payroll dan produk batch yang berbagi `LocalTransferBatchService` menyimpan draft dan memperbarui **ITS (Integrated Transaction Store)**. Untuk Payroll, dampaknya ada pada `SAVE` dan pada pembaruan record ITS saat `SUBMIT` dari draft. Rute API yang terlibat tetap `/v1/local-fund-transfer/{transferType}/batch/{action}`. [Git diff lokal](../../../upload/7e8355ab8191f02938e374c06141f43410d135c8.diff)
+
+| Area | Sebelum commit | Perilaku pada commit dan lokasi |
+|---|---|---|
+| `SAVE` draft baru | Penyimpanan ITS berada di cabang strategi tanpa workflow batch. Payroll menjalankan workflow batch, sehingga `SAVE` Payroll melewati cabang ITS. | Sesudah master, detail, dan recurring diproses, service membuat grup ITS bila `masterTransactionId` bernilai `null`. Grup memakai UUID master sebagai group ID dan membuat satu record ITS per request penerima. Setelah itu, strategi dengan workflow melanjutkan `startOrTransition` dan menyimpan task draft. [`LocalTransferBatchService.java` L94–L139](#kode-localtransferbatchservice-pada-commit), [`LocalFundTransferITSGroupService.java` L153–L244](#kode-localfundtransferitsgroupservice-pada-commit), [PayrollTransferStrategy.java:85](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L85) |
+| `SAVE` draft yang sudah memiliki ID | Pencarian grup dan pembaruan record ITS saat `SAVE` juga berada di cabang strategi tanpa workflow batch. | `findById(masterTransactionId)` mengambil grup ITS, lalu `updateBatch(..., SAVE, ...)` memperbarui record dan root group sebelum workflow. [`LocalTransferBatchService.java` L115–L137](#kode-localtransferbatchservice-pada-commit), [`LocalFundTransferITSGroupService.java` L389–L454](#kode-localfundtransferitsgroupservice-pada-commit) |
+| `SUBMIT` dari draft | Service mencari dan memperbarui grup ITS setelah hook upload dan workflow. Record ITS dicocokkan menggunakan ID yang dikirim. | `SUBMIT` memakai implementasi `updateBatchRecords` yang sama dengan `SAVE`. ID eksplisit masih dicari di map. `null`, string kosong, dan whitespace dicocokkan berdasarkan urutan **record ITS tersisa**, setelah record yang ID-nya sudah disebut di request dicadangkan. [`LocalTransferBatchService.java` L141–L201](#kode-localtransferbatchservice-pada-commit), [`LocalFundTransferITSGroupService.java` L486–L518](#kode-localfundtransferitsgroupservice-pada-commit) |
+| Penulisan ke ITS | Record dikirim dengan `setDetail` serta metadata workflow, tanpa mengisi action pada bagian ini. | Record yang berhasil dicocokkan diberi `TransactionActionType.UPDATE_DETAIL` dan diteruskan ke `updateTransactionRecordForGroupId`. [`LocalFundTransferITSGroupService.java` L520–L534](#kode-localfundtransferitsgroupservice-pada-commit) |
+
+**Batas yang terlihat pada kode commit**
+
+- Jumlah penerima request harus sama dengan jumlah record ITS yang sudah ada (`LFT1609`). Jalur pembaruan ini hanya mengedit record yang sudah dibuat. Walaupun layer detail Payroll dapat merekonsiliasi penerima lokal, tambah atau hapus penerima pada draft dapat gagal di tahap ITS bila jumlahnya berbeda. [`LocalFundTransferITSGroupService.java` L466–L470](#kode-localfundtransferitsgroupservice-pada-commit), [LocalFundTransferErrorCode.java:348](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/enums/LocalFundTransferErrorCode.java#L348), [PayrollTransferStrategy.java:314](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L314)
+- Fallback bergantung pada urutan `existingGroup.getTransactionRecords()` dan urutan request. ID eksplisit dibandingkan dengan `TransactionRecordDTO.transactionRecordId`. `createBatchGroup` menghasilkan UUID ITS baru, sementara detail Payroll mempunyai `paymentDetailId` sendiri. ID eksplisit yang tidak cocok menghasilkan `LFT1611`. Key duplikat menghasilkan `LFT1610` dan record lama yang belum diproses menghasilkan `LFT1612`. [`LocalFundTransferITSGroupService.java` L216–L244 dan L456–L549](#kode-localfundtransferitsgroupservice-pada-commit), [PayrollTransferStrategy.java:268](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/PayrollTransferStrategy.java#L268)
+- Draft yang dibuat sebelum commit bisa belum memiliki grup ITS. Untuk `masterTransactionId` yang sudah terisi, kode langsung menjalankan `findById` dan `updateBatch`. Pemulihan grup yang hilang untuk draft lama bergantung pada data dan perilaku ITS. [`LocalTransferBatchService.java` L115–L123 dan L183–L190](#kode-localtransferbatchservice-pada-commit)
+- Urutan operasi `SUBMIT` tetap menempatkan upload Payroll dan workflow sebelum update ITS. Jika update ITS gagal, status efek samping pada SFTP dan workflow eksternal tidak bisa dipastikan dari transaksi DB lokal. Perubahan ini juga belum mencakup nominal detail pertama, claim teller, atau registrasi scheduler yang dicatat di bagian temuan. [`LocalTransferBatchService.java` L156–L190](#kode-localtransferbatchservice-pada-commit), [Temuan dari inspeksi statis](#temuan-dari-inspeksi-statis)
+
+**Cakupan pengujian yang ditambahkan**
+
+- Test baru menjalankan `updateBatchRecords(..., PAYROLL, SUBMIT, ...)` dengan satu record ITS dan request tanpa `transactionDetailId`. Assertion memeriksa `UPDATE_DETAIL` serta pemanggilan helper dengan record yang sama. [`LocalFundTransferITSGroupServiceTest.java` L56–L82](#kode-localfundtransferitsgroupservicetest-pada-commit)
+- Test batch BIFAST menambah mock request header dan assertion bahwa `SAVE` yang memakai workflow juga menjalankan `createBatchGroup`. Kedua perubahan test memeriksa alur baru melalui source dan mock. Kasus beberapa penerima dengan campuran ID eksplisit, perubahan jumlah penerima, dan draft lama tanpa grup ITS belum dicakup oleh perubahan test ini. [`LocalTransferBatchServiceTest.java` L649–L686](#kode-localtransferbatchservicetest-pada-commit)
+
 ### File engine, scheduler, Kafka, CMS dan repush
 
 1. `PayrollEngineBatchService` menyiapkan request dari master dan detail yang diurutkan berdasarkan `itemRef`. Generator membentuk pasangan `PH`/`PD` untuk IDR dan `FH`/`FD` untuk FCY. Nama dikembalikan ke master tanpa ekstensi. Upload SFTP menambahkan `.TXT`, mengirim header dahulu lalu detail. Nominal ditulis dalam sen. File diserialisasi sebagai ASCII dengan LF. Hash memakai chained SHA-1 atas record yang dikodekan dengan `Cp1140`. Pemetaan rail file adalah `IFT=A`, `RTGS=R`, `LLG=C`, `TT=S`, dan `BIFAST=B`. [PayrollEngineBatchService.java:31](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/payroll_engine/service/PayrollEngineBatchService.java#L31), [PayrollEngineBatchService.java:63](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/payroll_engine/service/PayrollEngineBatchService.java#L63), [PayrollEngineFileService.java:60](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/payroll_engine/service/PayrollEngineFileService.java#L60), [PayrollEngineFileService.java:166](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/payroll_engine/service/PayrollEngineFileService.java#L166), [PayrollEngineFileService.java:243](../ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/payroll_engine/service/PayrollEngineFileService.java#L243)
@@ -92,8 +115,549 @@ Dokumentasi yang sudah tersedia dapat dipakai sebagai referensi konteks. Perbeda
 
 Setiap blok kode lampiran mempunyai path relatif, rentang baris, dan angka sumber di sisi kiri. Buka bagian yang sesuai atau cari nama file dengan pencarian editor. Bagian awal memuat tautan langsung ke lokasi implementasi yang dirujuk.
 
+## Kode yang terdampak pada commit `7e8355ab`
+
+Nomor baris di bawah mengikuti file hasil penerapan diff pada salinan sementara. Blob keempat file telah cocok dengan hash pascacommit di patch. Lampiran setelah bagian ini masih menunjukkan source snapshot workspace.
+
+### Kode LocalTransferBatchService pada commit
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchService.java`
+
+`save` dan `submit` mencakup pembuatan, pencarian, pembaruan grup dan urutan pemanggilan workflow.
+
+**Baris 94–201**
+
+```java
+   94 |     @Transactional
+   95 |     public ResponseLocalTransferDTO save(LocalTransferBatchRequestDTO batch) {
+   96 |         LocalFundTransferStrategy strategy = strategy(batch);
+   97 |         List<RequestLocalTransferDTO<?>> requests = requests(batch);
+   98 |         strategy.preSubmitBatchValidation(batch);
+   99 |         validateBatchRecurring(batch);
+  100 |         validateRecords(requests, strategy);
+  101 |
+  102 |         UUID masterId = parseUuidOrElse(batch.getMasterTransactionId(), UUID.randomUUID());
+  103 |         LocalFundTransfer master = localFundTransferRepository.findById(masterId).orElse(null);
+  104 |         boolean newMaster = master == null;
+  105 |         if (newMaster) {
+  106 |             master = createMaster(requests, masterId, batch.getTransferType());
+  107 |         }
+  108 |         RecurringState previousRecurring = RecurringState.of(master);
+  109 |         copyBatchFields(master, batch);
+  110 |         applyBatchRecurringFlags(master, batch);
+  111 |         localFundTransferRepository.save(master);
+  112 |         persistDetails(strategy, masterId, requests);
+  113 |         synchronizeBatchRecurring(masterId, master, batch, newMaster, previousRecurring);
+  114 |
+  115 |         RequestHeader header = requestSynchronizationManager.getCurrentRequestHeader();
+  116 |         if (batch.getMasterTransactionId() == null) {
+  117 |             itsGroupService.createBatchGroup(batch, master, requests, batch.getTransferType(), header);
+  118 |         } else {
+  119 |             TransactionRecordGroupDTO oldTrxnRecordGroupDTO =
+  120 |                     transactionRecordGroupQueryService.findById(UUID.fromString(batch.getMasterTransactionId()));
+  121 |             itsGroupService.updateBatch(master, requests, batch.getTransferType(), WorkflowAction.SAVE,
+  122 |                     oldTrxnRecordGroupDTO, header);
+  123 |         }
+  124 |
+  125 |         if (!strategy.supportsBatchWorkflow()) {
+  126 |             return ResponseLocalTransferDTO.builder()
+  127 |                     .paymentMasterId(masterId).action(WorkflowAction.SAVE.name())
+  128 |                     .status(master.getBusinessStatusId()).bankReferenceNo(master.getBankRef())
+  129 |                     .isRecurring(isRecurring(master)).recurringData(recurringData(master, masterId)).build();
+  130 |         }
+  131 |
+  132 |         RequestLocalTransferDTO<?> first = requests.getFirst();
+  133 |         strategy.processSubmit(first, WorkflowAction.SAVE);
+  134 |         WorkflowTaskDTO workflowTask = workflowService.startOrTransition(master,
+  135 |                 strategy.reloadPersistedRequest(masterId), batch.getTransferType(),
+  136 |                 WorkflowAction.SAVE, false, REQUIRES_REVIEW);
+  137 |         workflowService.persistInitialWorkflowTask(master, workflowTask, WorkflowAction.SAVE);
+  138 |         return buildWorkflowResponse(master, WorkflowAction.SAVE.name(), workflowTask);
+  139 |     }
+  140 |
+  141 |     @Transactional
+  142 |     public ResponseLocalTransferDTO submit(LocalTransferBatchRequestDTO batch, boolean isSingleAccess) {
+  143 |         LocalFundTransferStrategy strategy = strategy(batch);
+  144 |         List<RequestLocalTransferDTO<?>> requests = requests(batch);
+  145 |         strategy.preSubmitBatchValidation(batch);
+  146 |         validateBatchRecurring(batch);
+  147 |         validateRecords(requests, strategy);
+  148 |
+  149 |         boolean workflowEnabled = strategy.supportsBatchWorkflow();
+  150 |         RequestLocalTransferDTO<?> first = requests.getFirst();
+  151 |         if (workflowEnabled && isSingleAccess) {
+  152 |             ResponseLocalTransferDTO tacResponse = handleTac(first, WorkflowAction.SUBMIT.name());
+  153 |             if (tacResponse != null) {
+  154 |                 return tacResponse;
+  155 |             }
+  156 |         }
+  157 |
+  158 |         // Snapshot for audit: non-null only when the batch already had a master (re-submit of a draft).
+  159 |         UUID providedMasterId = parseUuidOrElse(batch.getMasterTransactionId(), null);
+  160 |         LocalFundTransfer previous = providedMasterId == null ? null
+  161 |                 : localFundTransferRepository.findById(providedMasterId).orElse(null);
+  162 |         LocalFundTransfer master = saveLocalFundTransfer(strategy, requests, batch);
+  163 |         first.setPaymentMasterId(master.getPaymentMasterId());
+  164 |         strategy.processSubmit(first, WorkflowAction.SUBMIT);
+  165 |
+  166 |         // master is already persisted by saveLocalFundTransfer (single create); batchNo is set via
+  167 |         // copyBatchFields in that create. businessStatusId is owned by the workflow layer
+  168 |         // (persistInitialWorkflowTask -> resolveLocalStatus).
+  169 |
+  170 |         WorkflowTaskDTO workflowTask = null;
+  171 |         if (workflowEnabled) {
+  172 |             workflowTask = workflowService.startOrTransition(master,
+  173 |                     strategy.reloadPersistedRequest(master.getPaymentMasterId()),
+  174 |                     batch.getTransferType(), WorkflowAction.SUBMIT, isSingleAccess, REQUIRES_REVIEW);
+  175 |             workflowService.persistInitialWorkflowTask(master, workflowTask, WorkflowAction.SUBMIT);
+  176 |         }
+  177 |
+  178 |         if (LocalFundTransferTypeEnum.BIFAST.getCode().equals(batch.getTransferType())
+  179 |                 && !JsonPathUtils.isMobile(requestSynchronizationManager.getCurrentRequestHeader())) {
+  180 |             lftBillingDocumentService.persistBillingDocuments(master.getPaymentMasterId(), batch.getBillingDocuments());
+  181 |         }
+  182 |
+  183 |         RequestHeader header = requestSynchronizationManager.getCurrentRequestHeader();
+  184 |         if (batch.getMasterTransactionId() == null) {
+  185 |             itsGroupService.createBatchGroup(batch, master, requests, batch.getTransferType(), header);
+  186 |         } else {
+  187 |             TransactionRecordGroupDTO oldTrxnRecordGroupDTO = null;
+  188 |             oldTrxnRecordGroupDTO = transactionRecordGroupQueryService.findById(UUID.fromString(batch.getMasterTransactionId()));
+  189 |             itsGroupService.updateBatch(master, requests, batch.getTransferType(), WorkflowAction.SUBMIT, oldTrxnRecordGroupDTO, header);
+  190 |         }
+  191 |
+  192 |         if (workflowEnabled) {
+  193 |             lftAuditLogService.saveTransferAuditLog(master, header, AuditLogConstant.ACT_NEW, previous);
+  194 |             return buildWorkflowResponse(master, WorkflowAction.SUBMIT.name(), workflowTask);
+  195 |         }
+  196 |         return ResponseLocalTransferDTO.builder()
+  197 |                 .paymentMasterId(master.getPaymentMasterId()).action(WorkflowAction.SUBMIT.name())
+  198 |                 .status(master.getBusinessStatusId()).bankReferenceNo(master.getBankRef())
+  199 |                 .isRecurring(isRecurring(master)).recurringData(recurringData(master, master.getPaymentMasterId()))
+  200 |                 .build();
+  201 |     }
+```
+
+
+### Kode LocalFundTransferITSGroupService pada commit
+
+`ms-lib-fund-transfer-core/src/main/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferITSGroupService.java`
+
+`createBatchGroup`, `buildBatchRecordDto`, `updateBatch`, `updateBatchGroup`, `updateBatchRecords`, dan `getTransactionRecordKey`.
+
+**Baris 153–245**
+
+```java
+  153 |     public void createBatchGroup(LocalTransferBatchRequestDTO batch,
+  154 |                                   LocalFundTransfer master,
+  155 |                                   List<RequestLocalTransferDTO<?>> requests,
+  156 |                                   String transferType,
+  157 |                                   RequestHeader requestHeader) {
+  158 |         log.info("[createBatchGroup] Creating ITS batch group for {} with {} records, master {}",
+  159 |                 transferType, requests.size(), master.getPaymentMasterId());
+  160 |
+  161 |         LocalFundTransferGroupDTO groupDto = new LocalFundTransferGroupDTO();
+  162 |         groupDto.setTransactionRecordGroupId(master.getPaymentMasterId());
+  163 |         groupDto.setTransactionDate(LocalDateTime.now());
+  164 |         groupDto.setSaveHistoryFlag(true);
+  165 |         groupDto.setCifNumber(requestHeader != null ? requestHeader.getCifNo() : null);
+  166 |         groupDto.setCustomerId(master.getOrgCd());
+  167 |         groupDto.setCreatedBy(requestHeader != null ? requestHeader.getJwtSub() : DEFAULT_SYSTEM);
+  168 |         groupDto.setCreatedTime(OffsetDateTime.now());
+  169 |         groupDto.setLastUpdatedTime(OffsetDateTime.now());
+  170 |         groupDto.setLastUpdatedBy(requestHeader != null ? requestHeader.getJwtSub() : DEFAULT_SYSTEM);
+  171 |         groupDto.setStatusCode(StatusCode.ACTIVE);
+  172 |         groupDto.setCustomerType(CORPORATE);
+  173 |         groupDto.setGroupType(transferType);
+  174 |         groupDto.setTransactionType(transferType);
+  175 |         groupDto.setStatus(TransactionGroupStatusType.INACTIVE);
+  176 |         groupDto.setReferenceNumber(master.getBankRef());
+  177 |         groupDto.setTransactionEndDate(master.getEffectiveDate() != null ? master.getEffectiveDate().toLocalDate().atStartOfDay() : LocalDateTime.now());
+  178 |         groupDto.setGroupSchemaVersionDetail("v1");
+  179 |         groupDto.setSchemaVersionDetail("1");
+  180 |
+  181 |         BigDecimal totalAmount = requests.stream()
+  182 |                 .map(RequestLocalTransferDTO::getAmount)
+  183 |                 .filter(Objects::nonNull)
+  184 |                 .reduce(BigDecimal.ZERO, BigDecimal::add);
+  185 |
+  186 |         FastTransferGroupDetailDTO groupDetail = FastTransferGroupDetailDTO.builder()
+  187 |                 .customerReferenceNo(master.getClientRef())
+  188 |                 .orgId(master.getOrgCd())
+  189 |                 .batchNo(batch.getBatchNo())
+  190 |                 .totalAmount(totalAmount)
+  191 |                 .currencyCode(master.getPaymentCurrency())
+  192 |                 .valueDate(master.getEffectiveDate() != null ? master.getEffectiveDate().toLocalDate() : null)
+  193 |                 .workflowStatus(WorkflowState.DRAFT.getValue())
+  194 |                 .totalRecords(requests.size())
+  195 |                 .account(AccountDTO.builder()
+  196 |                         .accountNo(master.getDebitAccountNo())
+  197 |                         .accountName(master.getDebitAccountName())
+  198 |                         .currencyCode(master.getDebitAccountCcy())
+  199 |                         .build())
+  200 |                 .build();
+  201 |
+  202 |         groupDto.setGroupDetail(groupDetail);
+  203 |         groupDto.setDetail(new LinkedHashMap<String, Object>());
+  204 |
+  205 |         List<TransactionRecordDTO> recordDtos = new ArrayList<>();
+  206 |         for (RequestLocalTransferDTO<?> request : requests) {
+  207 |             recordDtos.add(buildBatchRecordDto(request, master, transferType, requestHeader));
+  208 |         }
+  209 |         groupDto.setTransactionRecords(recordDtos);
+  210 |
+  211 |         TransactionRecordGroupDTO saved = transactionRecordGroupCommandServiceHelper.createTransactionRecordGroup(groupDto);
+  212 |         log.info("[createBatchGroup] ITS batch group created: transactionRecordGroupId={}, records={}",
+  213 |                 saved.getTransactionRecordGroupId(), recordDtos.size());
+  214 |     }
+  215 |
+  216 |     private TransactionRecordDTO buildBatchRecordDto(RequestLocalTransferDTO<?> request,
+  217 |                                                      LocalFundTransfer master,
+  218 |                                                      String transferType,
+  219 |                                                      RequestHeader requestHeader) {
+  220 |         TransactionRecordDTO recordDto = new TransactionRecordDTO();
+  221 |         recordDto.setTransactionRecordId(UUID.randomUUID());
+  222 |         recordDto.setTransactionDate(LocalDateTime.now());
+  223 |         recordDto.setCifNumber(requestHeader != null ? requestHeader.getCifNo() : null);
+  224 |         recordDto.setCustomerId(master.getOrgId());
+  225 |         recordDto.setUserId(requestHeader != null ? requestHeader.getLoginId() : null);
+  226 |         recordDto.setCreatedBy(requestHeader != null ? requestHeader.getJwtSub() : DEFAULT_SYSTEM);
+  227 |         recordDto.setCreatedTime(OffsetDateTime.now());
+  228 |         recordDto.setLastUpdatedTime(OffsetDateTime.now());
+  229 |         recordDto.setLastUpdatedBy(requestHeader != null ? requestHeader.getJwtSub() : DEFAULT_SYSTEM);
+  230 |         recordDto.setStatusCode(StatusCode.ACTIVE);
+  231 |         recordDto.setTransactionType(transferType);
+  232 |         recordDto.setCustomerType(CORPORATE);
+  233 |         recordDto.setInWorkflow(true);
+  234 |         recordDto.setWorkflowType(IFTConstants.DEFAULT_WORKFLOW_TYPE);
+  235 |         recordDto.setReferenceNumber(request.getCustomerReferenceNo() != null
+  236 |                 ? request.getCustomerReferenceNo() : master.getBankRef());
+  237 |         recordDto.setValueDate(master.getEffectiveDate() != null ? master.getEffectiveDate().toLocalDate().atStartOfDay() : LocalDateTime.now());
+  238 |         recordDto.setSaveHistoryFlag(true);
+  239 |         recordDto.setSchemaVersionDetail("v1");
+  240 |         recordDto.setAction(TransactionActionType.ACTIVATE);
+  241 |
+  242 |         TransferTrxRecordDetailDTO recordDetail = populatesDetailData(request,master,transferType,requestHeader);
+  243 |         recordDto.setDetail(recordDetail);
+  244 |         return recordDto;
+  245 |     }
+```
+
+**Baris 389–549**
+
+```java
+  389 |     @Transactional
+  390 |     public TransactionRecordGroupDTO updateBatch(
+  391 |             LocalFundTransfer master,
+  392 |             List<RequestLocalTransferDTO<?>> requests,
+  393 |             String transferType,
+  394 |             WorkflowAction action,
+  395 |             TransactionRecordGroupDTO existingGroup,
+  396 |             RequestHeader requestHeader) {
+  397 |
+  398 |         updateBatchRecords(master, requests, transferType, action, existingGroup, requestHeader);
+  399 |
+  400 |         return updateBatchGroup(master, requests, action, existingGroup, requestHeader);
+  401 |     }
+  402 |
+  403 |
+  404 |     public TransactionRecordGroupDTO updateBatchGroup(
+  405 |             LocalFundTransfer master,
+  406 |             List<RequestLocalTransferDTO<?>> requests,
+  407 |             WorkflowAction action,
+  408 |             TransactionRecordGroupDTO existingGroup,
+  409 |             RequestHeader requestHeader) {
+  410 |         log.info("[updateBatchGroup] Updating ITS batch group {} action {}", existingGroup.getTransactionRecordGroupId(), action);
+  411 |
+  412 |         FastTransferGroupDetailDTO oldDetail = objectMapper.convertValue(existingGroup.getGroupDetail(), FastTransferGroupDetailDTO.class);
+  413 |
+  414 |         BigDecimal totalAmount = requests.stream()
+  415 |                 .map(RequestLocalTransferDTO::getAmount)
+  416 |                 .filter(Objects::nonNull)
+  417 |                 .reduce(BigDecimal.ZERO, BigDecimal::add);
+  418 |
+  419 |         FastTransferGroupDetailDTO newDetail =
+  420 |                 FastTransferGroupDetailDTO.builder()
+  421 |                         .customerReferenceNo(master.getClientRef())
+  422 |                         .orgId(master.getOrgCd())
+  423 |                         .totalAmount(totalAmount)
+  424 |                         .currencyCode(master.getPaymentCurrency())
+  425 |                         .valueDate(master.getEffectiveDate() != null ? master.getEffectiveDate().toLocalDate() : null)
+  426 |                         .totalRecords(requests.size())
+  427 |                         .account(
+  428 |                                 AccountDTO.builder()
+  429 |                                         .accountNo(master.getDebitAccountNo())
+  430 |                                         .accountName(master.getDebitAccountName())
+  431 |                                         .currencyCode(master.getDebitAccountCcy())
+  432 |                                         .build()
+  433 |                         )
+  434 |                         .build();
+  435 |
+  436 |         ObjectNode mergedNode = JsonObjectMergeUtils.mergeObjectWithoutSysData(oldDetail, newDetail, objectMapper);
+  437 |
+  438 |         FastTransferGroupDetailDTO mergedDetail = objectMapper.convertValue(mergedNode, FastTransferGroupDetailDTO.class);
+  439 |         mergedDetail.setWorkflowTaskId(oldDetail.getWorkflowTaskId());
+  440 |         mergedDetail.setWorkflowTaskVersion(oldDetail.getWorkflowTaskVersion());
+  441 |
+  442 |         mergedDetail.setCustomerReferenceNo(StringUtils.defaultIfBlank(mergedDetail.getCustomerReferenceNo(), existingGroup.getReferenceNumber()));
+  443 |
+  444 |         existingGroup.setGroupDetail(mergedDetail);
+  445 |         setTransactionRecordGroupCommonField(existingGroup, requestHeader);
+  446 |         existingGroup.setStatus(TransactionGroupStatusType.INACTIVE);
+  447 |         existingGroup.setLastUpdatedBy(StringUtils.defaultIfBlank(requestHeader.getJwtSub(), DEFAULT_SYSTEM));
+  448 |         existingGroup.setLastUpdatedTime(OffsetDateTime.now());
+  449 |
+  450 |         setLatestWorkflowDetail(mergedDetail, existingGroup);
+  451 |         existingGroup.setSaveHistoryFlag(false);
+  452 |
+  453 |         return transactionRecordGroupCommandServiceHelper.updateTransactionRecordGroupForRootDataOnly(existingGroup);
+  454 |     }
+  455 |
+  456 |     public void updateBatchRecords(
+  457 |             LocalFundTransfer master,
+  458 |             List<RequestLocalTransferDTO<?>> requests,
+  459 |             String transferType,
+  460 |             WorkflowAction action,
+  461 |             TransactionRecordGroupDTO existingGroup,
+  462 |             RequestHeader requestHeader) {
+  463 |
+  464 |         log.info("[updateBatchRecords] Updating records for group {} action {}", existingGroup.getTransactionRecordGroupId(), action);
+  465 |
+  466 |         List<TransactionRecordDTO> existingRecords = existingGroup.getTransactionRecords();
+  467 |
+  468 |         if (requests.size() != existingRecords.size()) {
+  469 |             throw new GenericBadException(LocalFundTransferErrorCode.TRANSACTION_RECORD_COUNT_MISMATCH);
+  470 |         }
+  471 |
+  472 |         Map<String, TransactionRecordDTO> recordsByKey =
+  473 |                 existingRecords.stream()
+  474 |                         .collect(Collectors.toMap(
+  475 |                                         this::getTransactionRecordKey,
+  476 |                                         Function.identity(),
+  477 |                                         (first, duplicate) -> {
+  478 |                                             log.error("[updateBatchRecords] Duplicate transaction record key {} " + "found in existing group {}", getTransactionRecordKey(first), existingGroup.getTransactionRecordGroupId());
+  479 |                                             throw new GenericBadException(LocalFundTransferErrorCode.DUPLICATE_TRANSACTION_RECORD_KEY);
+  480 |                                         },
+  481 |                                         LinkedHashMap::new
+  482 |                                 )
+  483 |                         );
+  484 |
+  485 |         // Requests without detail IDs are matched to the remaining group rows in batch order.
+  486 |         Set<String> requestedKeys = requests.stream()
+  487 |                 .map(RequestLocalTransferDTO::getTransactionDetailId)
+  488 |                 .filter(StringUtils::isNotBlank)
+  489 |                 .collect(Collectors.toSet());
+  490 |         List<TransactionRecordDTO> recordsForUnidentifiedRequests = existingRecords.stream()
+  491 |                 .filter(record -> !requestedKeys.contains(getTransactionRecordKey(record)))
+  492 |                 .toList();
+  493 |         int unidentifiedRecordIndex = 0;
+  494 |         Set<String> processedKeys = new HashSet<>();
+  495 |
+  496 |         LocalDateTime transactionDate =
+  497 |                 LocalDateTime.now(ZoneId.systemDefault());
+  498 |
+  499 |         for (RequestLocalTransferDTO<?> request : requests) {
+  500 |             String requestKey = request.getTransactionDetailId();
+  501 |             TransactionRecordDTO existingRecord;
+  502 |             if (StringUtils.isBlank(requestKey)) {
+  503 |                 if (unidentifiedRecordIndex >= recordsForUnidentifiedRequests.size()) {
+  504 |                     throw new GenericBadException(LocalFundTransferErrorCode.DUPLICATE_TRANSACTION_RECORD_KEY);
+  505 |                 }
+  506 |                 existingRecord = recordsForUnidentifiedRequests.get(unidentifiedRecordIndex++);
+  507 |                 requestKey = getTransactionRecordKey(existingRecord);
+  508 |             } else {
+  509 |                 existingRecord = recordsByKey.get(requestKey);
+  510 |             }
+  511 |
+  512 |             if (!processedKeys.add(requestKey)) {
+  513 |                 throw new GenericBadException(LocalFundTransferErrorCode.DUPLICATE_TRANSACTION_RECORD_KEY);
+  514 |             }
+  515 |
+  516 |             if (existingRecord == null) {
+  517 |                 throw new GenericBadException(LocalFundTransferErrorCode.TRANSACTION_RECORD_NOT_FOUND);
+  518 |             }
+  519 |
+  520 |             TransferTrxRecordDetailDTO newRecordDetail = populatesDetailData(request, master, transferType, requestHeader);
+  521 |
+  522 |             existingRecord.setDetail(newRecordDetail);
+  523 |             existingRecord.setAction(TransactionActionType.UPDATE_DETAIL);
+  524 |             existingRecord.setWorkflowType(action.name());
+  525 |             existingRecord.setTransactionType(TransactionType.BATCH.name());
+  526 |
+  527 |             existingRecord.setValueDate(resolveBatchValueDate(request, master, requestKey));
+  528 |
+  529 |             existingRecord.setUserId(requestHeader.getLoginId());
+  530 |             existingRecord.setTransactionDate(transactionDate);
+  531 |
+  532 |             manageTransactionRecordUsers(existingRecord, requestHeader);
+  533 |
+  534 |             transactionRecordGroupCommandServiceHelper.updateTransactionRecordForGroupId(existingGroup.getTransactionRecordGroupId(), existingRecord);
+  535 |         }
+  536 |
+  537 |         Set<String> unprocessedRecordKeys = new HashSet<>(recordsByKey.keySet());
+  538 |
+  539 |         unprocessedRecordKeys.removeAll(processedKeys);
+  540 |
+  541 |         if (!unprocessedRecordKeys.isEmpty()) {
+  542 |             throw new GenericBadException(LocalFundTransferErrorCode.BATCH_TRANSACTION_RECORD_MISSING);
+  543 |         }
+  544 |     }
+  545 |
+  546 |
+  547 |     private String getTransactionRecordKey(TransactionRecordDTO record) {
+  548 |         return record.getTransactionRecordId().toString();
+  549 |     }
+```
+
+
+### Kode LocalFundTransferITSGroupServiceTest pada commit
+
+`ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalFundTransferITSGroupServiceTest.java`
+
+File test baru, termasuk import, wiring mock, dan assertion Payroll tanpa ID detail.
+
+**Baris 1–83**
+
+```java
+    1 | package com.ocbc.ms.fundtransfer.lib.corporate.service.local_fund_transfer.service;
+    2 |
+    3 | import com.fasterxml.jackson.databind.ObjectMapper;
+    4 | import com.ocbc.ms.core.bean.RequestHeader;
+    5 | import com.ocbc.ms.fundtransfer.lib.corporate.entity.LocalFundTransfer;
+    6 | import com.ocbc.ms.fundtransfer.lib.corporate.model.dto.local_fund_transfer.request.RequestLocalTransferDTO;
+    7 | import com.ocbc.ms.fundtransfer.lib.corporate.model.enums.WorkflowAction;
+    8 | import com.ocbc.ms.fundtransfer.lib.corporate.service.CommonService;
+    9 | import com.ocbc.ms.fundtransfer.lib.corporate.service.common.helper.TransactionRecordGroupCommandServiceHelper;
+   10 | import com.ocbc.ms.fundtransfer.lib.mock.TestDataService;
+   11 | import com.ocbc.ms.lib.its.core.service.query.TransactionRecordGroupQueryService;
+   12 | import com.ocbc.ms.lib.its.model.dto.TransactionRecordDTO;
+   13 | import com.ocbc.ms.lib.its.model.dto.TransactionRecordGroupDTO;
+   14 | import com.ocbc.ms.lib.its.model.enums.TransactionActionType;
+   15 | import com.ocbc.ms.workflow.client.rest.WorkflowRestClient;
+   16 | import org.junit.jupiter.api.BeforeEach;
+   17 | import org.junit.jupiter.api.Test;
+   18 | import org.junit.jupiter.api.extension.ExtendWith;
+   19 | import org.mockito.Mock;
+   20 | import org.mockito.junit.jupiter.MockitoExtension;
+   21 |
+   22 | import java.math.BigDecimal;
+   23 | import java.util.List;
+   24 | import java.util.UUID;
+   25 |
+   26 | import static org.junit.jupiter.api.Assertions.assertEquals;
+   27 | import static org.mockito.ArgumentMatchers.eq;
+   28 | import static org.mockito.Mockito.same;
+   29 | import static org.mockito.Mockito.verify;
+   30 |
+   31 | @ExtendWith(MockitoExtension.class)
+   32 | class LocalFundTransferITSGroupServiceTest {
+   33 |
+   34 |     @Mock
+   35 |     private TransactionRecordGroupCommandServiceHelper groupCommandServiceHelper;
+   36 |     @Mock
+   37 |     private WorkflowRestClient workflowRestClient;
+   38 |     @Mock
+   39 |     private CommonService commonService;
+   40 |     @Mock
+   41 |     private TransactionRecordGroupQueryService groupQueryService;
+   42 |
+   43 |     private LocalFundTransferITSGroupService itsGroupService;
+   44 |
+   45 |     @BeforeEach
+   46 |     void setUp() {
+   47 |         itsGroupService = new LocalFundTransferITSGroupService(
+   48 |                 groupCommandServiceHelper,
+   49 |                 workflowRestClient,
+   50 |                 commonService,
+   51 |                 new ObjectMapper(),
+   52 |                 groupCommandServiceHelper,
+   53 |                 groupQueryService);
+   54 |     }
+   55 |
+   56 |     @Test
+   57 |     void updateBatchRecordsMatchesTheOnlyExistingRecordWhenDetailIdIsMissing() {
+   58 |         UUID paymentMasterId = UUID.randomUUID();
+   59 |         TransactionRecordDTO existingRecord = new TransactionRecordDTO();
+   60 |         existingRecord.setTransactionRecordId(UUID.randomUUID());
+   61 |
+   62 |         TransactionRecordGroupDTO existingGroup = new TransactionRecordGroupDTO();
+   63 |         existingGroup.setTransactionRecordGroupId(paymentMasterId);
+   64 |         existingGroup.setTransactionRecords(List.of(existingRecord));
+   65 |
+   66 |         LocalFundTransfer master = new LocalFundTransfer();
+   67 |         master.setPaymentMasterId(paymentMasterId);
+   68 |         master.setPaymentAmount(new BigDecimal("3006"));
+   69 |         master.setPaymentCurrency("IDR");
+   70 |
+   71 |         RequestLocalTransferDTO<?> request = new RequestLocalTransferDTO<>();
+   72 |         request.setPaymentMasterId(paymentMasterId);
+   73 |
+   74 |         RequestHeader requestHeader = TestDataService.generateTestRequestHeaderDeviceIsWeb();
+   75 |
+   76 |         itsGroupService.updateBatchRecords(master, List.of(request), "PAYROLL",
+   77 |                 WorkflowAction.SUBMIT, existingGroup, requestHeader);
+   78 |
+   79 |         assertEquals(TransactionActionType.UPDATE_DETAIL, existingRecord.getAction());
+   80 |         verify(groupCommandServiceHelper)
+   81 |                 .updateTransactionRecordForGroupId(eq(paymentMasterId), same(existingRecord));
+   82 |     }
+   83 | }
+```
+
+
+### Kode LocalTransferBatchServiceTest pada commit
+
+`ms-lib-fund-transfer-core/src/test/java/com/ocbc/ms/fundtransfer/lib/corporate/service/local_fund_transfer/service/LocalTransferBatchServiceTest.java`
+
+Skenario BIFAST `SAVE` dan assertion ke ITS serta workflow.
+
+**Baris 649–686**
+
+```java
+  649 |     @Test
+  650 |     @DisplayName("BIFAST batch save starts a workflow task in the save state")
+  651 |     void testBifastBatchSaveStartsWorkflow() {
+  652 |         LocalTransferBatchRequestDTO batch = bifastBatchWithAccount();
+  653 |         batch.setMasterTransactionId(null);
+  654 |
+  655 |         when(strategyRegistry.getStrategy("BIFAST")).thenReturn(strategy);
+  656 |         when(strategy.getTransferType()).thenReturn("BIFAST");
+  657 |         when(strategy.supportsBatchWorkflow()).thenReturn(true);
+  658 |         when(strategy.reloadPersistedRequest(any())).thenReturn(new RequestLocalTransferDTO<>());
+  659 |
+  660 |         RequestLocalTransferDTO<?> convertedRequest = new RequestLocalTransferDTO<>();
+  661 |         convertedRequest.setAmount(new BigDecimal("1000000"));
+  662 |         when(requestConverter.toRequests(batch)).thenReturn(List.of(convertedRequest));
+  663 |
+  664 |         when(localFundTransferRepository.findById(any(UUID.class))).thenReturn(Optional.empty());
+  665 |         LocalFundTransfer master = new LocalFundTransfer();
+  666 |         master.setBusinessStatusId(LocalFundTransferStatusConstants.STATUS_NEW);
+  667 |         master.setBankRef("IDFAST001");
+  668 |         when(localFundTransferConverter.toLocalFundTransfer(any(), eq("BIFAST"))).thenReturn(master);
+  669 |         when(localFundTransferRepository.getSequenceNumberByProductCode("IDFAST")).thenReturn("IDFAST001");
+  670 |         when(localFundTransferRepository.save(any(LocalFundTransfer.class))).thenAnswer(inv -> inv.getArgument(0));
+  671 |         when(requestSynchronizationManager.getCurrentRequestHeader())
+  672 |                 .thenReturn(TestDataService.generateTestRequestHeaderDeviceIsWeb());
+  673 |
+  674 |         WorkflowTaskDTO task = workflowTask("DRAFT");
+  675 |         when(workflowService.startOrTransition(any(), any(), eq("BIFAST"), eq(WorkflowAction.SAVE),
+  676 |                 eq(false), eq(false))).thenReturn(task);
+  677 |
+  678 |         ResponseLocalTransferDTO response = batchService.save(batch);
+  679 |
+  680 |         verify(workflowService).startOrTransition(any(), any(), eq("BIFAST"), eq(WorkflowAction.SAVE),
+  681 |                 eq(false), eq(false));
+  682 |         verify(workflowService).persistInitialWorkflowTask(eq(master), eq(task), eq(WorkflowAction.SAVE));
+  683 |         verify(itsGroupService).createBatchGroup(eq(batch), eq(master), anyList(), eq("BIFAST"), any());
+  684 |         assertNotNull(response.getWorkflowId());
+  685 |         assertEquals(task.getId(), response.getWorkflowId());
+  686 |     }
+```
+
 ## Inventaris lampiran
 
+Jumlah pada tabel mencakup lampiran snapshot workspace. Cuplikan dari empat file pascacommit tersedia pada bagian sebelumnya.
+
 | Kelompok | File | Baris sumber yang ditampilkan |
 |---|---:|---:|
 | Kode sumber khusus Payroll dan Favorite Employee | 45 | 3,885 |
````
