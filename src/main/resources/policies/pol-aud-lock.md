id: POL-AUD-LOCK
title: Active Audit Write-Lock Control (HTTP 423)
category: audit
tags: audit, lock, 423, compliance, immutability
---
While an AuditTask is open on a tenant ledger, mutating endpoints must reject writes with HTTP 423 Locked returning the active lockedTaskId until the assigned auditor closes or releases the lock.
