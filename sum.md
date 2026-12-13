# audit-log

## 📖 Summary
Add audit trail lookup for ONFX reports and channel information for regular virtual account (VA) payment history.

## 🛠️ Changes
- Retrieve ONFX audit events by bank reference within the caller's organization.
- List billers and export regular VA payment history as PDF or CSV.
- Match payment references to audit records to identify the transaction channel.

## 📝 Notes
- The internal channel lookup accepts up to 500 references per request.

---

# bill-payment

## 📖 Summary
Allow users to download regular VA payment history or save it to the report repository.

## 🛠️ Changes
- List billers and filter payments by date range, biller, and permitted account.
- Support PDF and CSV exports and expose payment data to the audit-log service.
- Add merchant category columns and a local test data script.

## 📝 Notes
- The export uses Jakarta time and limits payment history to the past year.
- The demo mapping displays merchant ID `28` as biller code `1234`.

---

# forex

## 📖 Summary
Allow users to view ONFX transaction details and download a PDF report with the audit trail.

## 🛠️ Changes
- Retrieve transaction details by ID and restrict access to the caller's organization.
- Fetch audit events by bank reference and send them with the trade details to the report service.

## 📝 Notes
- Report downloads require a bank reference and access to both the audit-log and report services.

---

# report

## 📖 Summary
Add regular VA payment history exports and ONFX transaction reports.

## 🛠️ Changes
- Generate regular VA payment history in PDF and CSV formats.
- Render ONFX trade details and audit events in a PDF.
- Map the regular VA report to Virtual Account in the Customer Transaction dropdown.

## 📝 Notes
- Migration `V2.07` updates the report mapping. The payment product code remains `BP`.

---

# timedeposit

## 📖 Summary
Validate deposit ownership and settlement account details before processing a rollover.

## 🛠️ Changes
- Verify that the completed deposit opening belongs to the caller's organization.
- Match the settlement account to the deposit currency and retrieve missing account details.
- Add tests for cross-organization access, ambiguous matches, and incomplete or conflicting account details.

## 📝 Notes
- The authorized transaction scheduler runs only when `com.ocbc.ms.tdo.scheduler.enabled=true`.
