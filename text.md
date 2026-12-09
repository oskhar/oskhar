[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
```markdown
## 📖 Summary


[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
Update the rollover transit flow so makers can edit rejected or recalled tasks, save their changes, and resubmit the existing task for approval. This change also supports legacy `valueDate` values and adjusts account information in the workflow payload.

## 🛠️ Changes

- Register the `EDIT` strategy for tasks in `REJECTED` or `RECALLED` status and validate task ownership.

[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
- Add the `SAVE` action and update `SUBMIT` through the transit endpoint. Both actions update `newRolloverType` using the existing task ID and version.

[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
- Map the `DELETE` action to `CANCEL` and allow deletion from `DRAFT`, `SAVED`, `REJECTED`, and `RECALLED` states.
- Require a `rejectReason` for `AUTH_REJECT` and store it in the group detail.
- Support legacy date-only `valueDate` values when deserializing `LocalDateTime`.

[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
- Add `recipientName` and `beneficiaryBankName` to the workflow group detail and adjust mobile account detail handling.
- Expose `SAVE`, `SUBMIT`, and `DELETE` actions to the task owner for saved rollover tasks.

[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
- Add unit tests covering rollover transit, input validation, legacy dates, and the workflow payload.

## 📝 Notes

- The initial submit creates a task. After editing, use the transit endpoint for `SAVE` and `SUBMIT`.
- The workflow `DRAFT` state is recognized as a saved state.

[12/9, 5:18 PM] Osk 2: Tuan, Codex #5 · Job #133 · Jawaban Codex
- Changes and unit tests were reviewed statically. Tests have not been executed in accordance with the repository policy.
- Workflow responses are mocked in the unit tests. Transitions against the deployed workflow engine remain to be verified.
```