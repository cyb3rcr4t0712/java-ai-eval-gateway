package com.cyb3rcr4t.aigateway.rag;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PolicyCorpus {

    private final List<PolicyDocument> documents = List.of(
            new PolicyDocument(
                    "POL-TAX-194C",
                    "Contractor TDS Withholding (Section 194C)",
                    "tax",
                    List.of("tds", "194c", "contractor", "withholding", "vendor"),
                    "Under Section 194C, payments to resident contractors attract 1% TDS for individuals/HUF and 2% TDS for companies when a single invoice exceeds Rs. 30,000 or aggregate annual payments exceed Rs. 1,00,000."
            ),
            new PolicyDocument(
                    "POL-TAX-194O",
                    "E-Commerce Operator TDS (Section 194O)",
                    "tax",
                    List.of("tds", "194o", "ecommerce", "marketplace", "operator"),
                    "Under Section 194O, e-commerce operators must deduct 0.1% TDS on the gross amount of sales or services facilitated through a digital platform, with an exemption up to Rs. 5,00,000 for resident individuals/HUF furnishing PAN."
            ),
            new PolicyDocument(
                    "POL-GST-52",
                    "GST Tax Collected at Source (Section 52 TCS)",
                    "tax",
                    List.of("gst", "tcs", "section 52", "marketplace", "credit note"),
                    "Under Section 52 of the CGST Act, e-commerce operators collecting consideration must collect 0.5% TCS (0.25% CGST + 0.25% SGST, or 0.5% IGST) on net taxable supplies and issue GST credit notes for post-invoice refunds."
            ),
            new PolicyDocument(
                    "POL-INV-3WAY",
                    "Three-Way Invoice & PO Reconciliation",
                    "accounting",
                    List.of("invoice", "po", "three-way", "reconciliation", "variance"),
                    "All vendor invoices above Rs. 25,000 require three-way matching across Purchase Order, Goods Receipt Note (GRN), and vendor invoice. Line-item totals must match within a 0.5% tolerance or trigger manual finance approval."
            ),
            new PolicyDocument(
                    "POL-PAY-HOLD",
                    "Settlement Holdback & Counter Reconciliation Gate",
                    "settlement",
                    List.of("payout", "settlement", "holdback", "clawback", "reconciliation"),
                    "Marketplace payouts enforce a mandatory counter-close reconciliation gate and a 48-hour post-close holdback window paired with T+2 gateway settlement to prevent post-payout clawback deadlocks."
            ),
            new PolicyDocument(
                    "POL-AUD-LOCK",
                    "Active Audit Write-Lock Control (HTTP 423)",
                    "audit",
                    List.of("audit", "lock", "423", "compliance", "immutability"),
                    "While an AuditTask is open on a tenant ledger, mutating endpoints must reject writes with HTTP 423 Locked returning the active lockedTaskId until the assigned auditor closes or releases the lock."
            )
    );

    public List<PolicyDocument> findAll() {
        return documents;
    }
}
