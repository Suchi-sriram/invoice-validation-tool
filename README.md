# The Invoice That Almost Got Paid – Suchitra Sriram

## The problem, in my words

Council teams get hundreds of invoices as PDFs and scans. Manual entry causes mistakes, wrong totals, and duplicate payments.

I built an Invoice Validation Tool to extract invoice data, validate totals, flag duplicates, and help clerks decide: Safe to Approve or Needs Human Review — to save time, improve accuracy, and stop duplicate payments.

## Questions I asked (and the answers), and questions I'd still ask


Q: Should duplicate mean same Vendor + Invoice Number, or also same Amount + Date?
A : I treated same Vendor + Invoice Number as a duplicate, because suppliers reuse amounts and dates can be re-typed differently. On duplicate, Approve is blocked and clerk must use Needs Human Review.


Q: Should the tool auto-correct totals or just flag them?
A : Never auto-correct. The tool flags Subtotal + Tax != Total and Line Items != Subtotal, and forces human review. Clerk fixes the field — the tool never changes money on its own.


Q: Can low-confidence scans be auto-approved?
A : No. If required fields are missing or confidence is low, the verdict is always "Needs Human Review". A clerk must verify every field.

## Questions I'd still ask:
- If a duplicate is found, should a manager be able to override and approve it with a reason, or should it stay blocked?
- Should approved invoices be exported as CSV to the payment system, or just stored for audit?
- What is the real format of your invoices — GBP only, and are credit notes / part-payments in scope?

  ## Assumptions I made

1. Currency is GBP and dates are in DD/MM/YYYY format.
2. One file contains one invoice.
3. Duplicate means same Vendor Name + same Invoice Number, ignoring upper/lower case.
4. Subtotal + Tax / VAT should equal Grand Total, and sum of line items should equal Subtotal.
5. Clerks will verify every extracted field before approving - the tool only suggests, it never auto-approves or auto-corrects money.
6. Approved and reviewed invoices are stored in the browser only (localStorage) for this demo, not in a real database or payment system.
7. Credit notes, part-payments, and multi-page invoices are out of scope for this version.

## What I Built and How to Run It

**Frontend:** HTML, CSS and JavaScript.

**Backend:** Java Spring Boot.

**Database:** MySQL – invoicedb.

**Database tables:**
- invoices
- line_items
- audit_log

**Features:**
- PDF invoice upload.
- Invoice field extraction using PDF text extraction and Java regular expressions.
- Vendor, invoice number, invoice date and due date extraction.
- Line item and total validation.
- Duplicate detection using normalized vendor names and invoice numbers.
- Approve and Send for Review functionality.
- Duplicate approval protection.
- Audit logging of successful decisions.
- Invoice history retrieved from MySQL.

## How to run it

1. Create MySQL database: invoicedb, with tables: invoices, line_items, audit_log.
2. Update username, password and URL in application.properties.
3. Run Spring Boot app - backend starts at http://localhost:8080
4. Open index.html in Chrome.
5. Upload a PDF invoice, verify fields, then click Approve or Send for Review.

## How I Checked It Works

I tested the application using five sample invoice scenarios.

| Test | Scenario | Expected Result |
|---|---|---|
| 1 | Clean invoice – ABC Supplies, INV-1001 | SAFE |
| 2 | Upload the same invoice again | DUPLICATE |
| 3 | Invoice with mismatched subtotal, tax and total | NEEDS_REVIEW |
| 4 | Vendor name with lowercase and punctuation variations | DUPLICATE |
| 5 | Invoice with missing quantity | NEEDS_REVIEW |


## How I used AI tools

I used AI to help draft the parsing logic, validation rules, and UI layout for the tool.

I verified all AI suggestions myself by testing with clean, messy, duplicate, wrong-total, and missing-number invoices, and I fixed the regex, maths checks, and duplicate logic manually.

AI did not make final decisions. I am responsible for all code, logic, and validation in this project.



## What I'd do next with more time

1. Add OCR support for scanned image invoices, not just text-based PDFs.
2. Add manager override for duplicates with a reason, saved in audit log.
3. Add CSV export of approved invoices for the payment system.
4. Add per-field confidence scores so clerks can see which fields need extra checking.
5. Add support for credit notes, multi-page invoices, and multiple currencies.
6. Add login and role-based access for clerks and managers.


## Demo:  https://drive.google.com/file/d/1p9MDUXSIpD--yo7sJgq3tPAZO6kFBqq-/view?usp=sharing


