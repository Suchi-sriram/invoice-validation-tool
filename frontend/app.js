
const API = "http://localhost:8080/api/invoices";

let currentId = null;
let currentStatus = null;


// Escape invoice data before displaying it in HTML
function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}


// Parse API response safely
async function readResponse(res) {
    const text = await res.text();

    if (!text) return {};

    try {
        return JSON.parse(text);
    } catch (e) {
        return { message: text };
    }
}


// --------------------------------------
// 1. UPLOAD INVOICE
// --------------------------------------

async function upload() {

    const file = document.getElementById("fileInput").files[0];

    if (!file) {
        alert("Please select a PDF first");
        return;
    }

    if (!file.name.toLowerCase().endsWith(".pdf")) {
        alert("Please upload a PDF file only");
        return;
    }

    document.getElementById("loading").style.display = "block";

    const form = new FormData();
    form.append("file", file);

    try {

        const res = await fetch(API + "/upload", {
            method: "POST",
            body: form
        });

        const data = await readResponse(res);

        if (!res.ok) {
            throw new Error(
                data.detail || data.message || "Invoice upload failed"
            );
        }

        currentId = data.id;
        currentStatus = data.status;

        showResult(data);

        document.getElementById("decideMsg").innerText = "";

        await loadHistory();

    } catch (e) {

        alert("Error: " + e.message);

    } finally {

        document.getElementById("loading").style.display = "none";
    }
}


// --------------------------------------
// 2. DISPLAY INVOICE RESULT
// --------------------------------------

function showResult(d) {

    document.getElementById("resultCard").style.display = "block";

    currentStatus = d.status;

    document.getElementById("rVendor").innerText =
        d.vendor || "NOT FOUND";

    document.getElementById("rInvNo").innerText =
        d.invoiceNumber || "NOT FOUND";

    document.getElementById("rDate").innerText =
        d.invoiceDate || "-";

    document.getElementById("rDue").innerText =
        d.dueDate || "-";

    document.getElementById("rSub").innerText =
        "£" + (d.subtotal ?? "-");

    document.getElementById("rTax").innerText =
        "£" + (d.tax ?? "-");

    document.getElementById("rTotal").innerText =
        "£" + (d.total ?? "-");

    document.getElementById("rFile").innerText =
        d.fileName || "";

    // Status badge

    const badge = document.getElementById("badge");

    if (d.status === "SAFE") {

        badge.innerText = "🟢 SAFE";
        badge.className = "badge-safe";

    } else if (d.status === "DUPLICATE") {

        badge.innerText = "🔴 DUPLICATE - DON'T PAY";
        badge.className = "badge-duplicate";

    } else if (d.status === "DON'T_APPROVE") {

        badge.innerText = "🔴 DON'T APPROVE";
        badge.className = "badge-duplicate";

    } else if (d.status === "APPROVED") {

        badge.innerText = "🟢 APPROVED";
        badge.className = "badge-safe";

    } else if (d.status === "SENT_FOR_REVIEW") {

        badge.innerText = "🟡 SENT FOR REVIEW";
        badge.className = "badge-review";

    } else {

        badge.innerText = "🟡 NEEDS REVIEW";
        badge.className = "badge-review";
    }

    // Display duplicate reason

    document.getElementById("rReason").innerText =
        d.duplicateReason || "";

    // Display line items

    const tbl = document.getElementById("itemsTable");

    tbl.innerHTML = `
        <tr>
            <th>Description</th>
            <th>Qty</th>
            <th>Unit Price</th>
            <th>Line Total</th>
        </tr>
    `;

    const items = d.lineItems || [];

    items.forEach(it => {

        tbl.innerHTML += `
            <tr>
                <td>${escapeHTML(it.description)}</td>
                <td>${escapeHTML(it.qty)}</td>
                <td>£${escapeHTML(it.unitPrice)}</td>
                <td>£${escapeHTML(it.lineTotal)}</td>
            </tr>
        `;
    });

    if (items.length === 0) {

        tbl.innerHTML += `
            <tr>
                <td colspan="4">
                    No line items found - check PDF format
                </td>
            </tr>
        `;
    }

    // Enable/disable approval button if it has the expected ID

    const approveButton = document.getElementById("approveBtn");

    if (approveButton) {
        approveButton.disabled = d.status !== "SAFE";
    }
}


// --------------------------------------
// 3. APPROVE / SEND FOR REVIEW
// --------------------------------------

async function decide(action) {

    if (!currentId) {

        alert("Please upload an invoice first");
        return;
    }

    // Frontend approval protection

    if (action === "approve" && currentStatus !== "SAFE") {

        document.getElementById("decideMsg").innerText =
            "Approval blocked! Only SAFE invoices can be approved.";

        return;
    }

    try {

        const res = await fetch(
            `${API}/${currentId}/${action}`,
            {
                method: "POST"
            }
        );

        const data = await readResponse(res);

        // Handle HTTP errors including 409 Conflict

        if (!res.ok) {

            const message =
                data.detail ||
                data.message ||
                data.error ||
                "Request failed";

            document.getElementById("decideMsg").innerText =
                "Approval blocked (HTTP " +
                res.status +
                "): " +
                message;

            await loadHistory();

            return;
        }

        // Successful decision

        currentStatus = data.status;

        document.getElementById("decideMsg").innerText =
            "Saved successfully! New status: " +
            data.status +
            " - Check audit_log table in MySQL";

        // Update result badge

        showResult(data);

        // Refresh database history

        await loadHistory();

    } catch (e) {

        document.getElementById("decideMsg").innerText =
            "Error: " + e.message;
    }
}


// --------------------------------------
// 4. LOAD INVOICE HISTORY FROM MYSQL
// --------------------------------------

async function loadHistory() {

    try {

        const res = await fetch(API);

        if (!res.ok) {
            throw new Error("Unable to load invoice history");
        }

        const list = await res.json();

        const tbl = document.getElementById("historyTable");

        tbl.innerHTML = `
            <tr>
                <th>ID</th>
                <th>Vendor</th>
                <th>Inv No</th>
                <th>Total</th>
                <th>Status</th>
            </tr>
        `;

        list.forEach(i => {

            tbl.innerHTML += `
                <tr>
                    <td>${escapeHTML(i.id)}</td>
                    <td>${escapeHTML(i.vendor || "-")}</td>
                    <td>${escapeHTML(i.invoiceNumber || "-")}</td>
                    <td>£${escapeHTML(i.total ?? "-")}</td>
                    <td>${escapeHTML(i.status)}</td>
                </tr>
            `;
        });

    } catch (e) {

        console.error("History error:", e.message);
    }
}


// --------------------------------------
// 5. INITIAL LOAD
// --------------------------------------

loadHistory();
