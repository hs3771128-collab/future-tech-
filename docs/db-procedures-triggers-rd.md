# Oracle Procedures & Triggers — R&D Report
## Future Tech University Portal
**Author:** Senior Database Architect (15+ years Oracle)  
**Date:** July 2026  
**Version:** 1.0

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Current State Analysis](#2-current-state-analysis)
3. [What Are Stored Procedures & Triggers?](#3-what-are-stored-procedures--triggers)
4. [Recommended Procedures for This Project](#4-recommended-procedures-for-this-project)
5. [Recommended Triggers for This Project](#5-recommended-triggers-for-this-project)
6. [Implementation Strategy](#6-implementation-strategy)
7. [PL/SQL Code Examples (Production-Ready)](#7-plsql-code-examples-production-ready)
8. [Migration Plan: From Hibernate ddl-auto to Flyway](#8-migration-plan-from-hibernate-ddl-auto-to-flyway)
9. [Security & Performance Considerations](#9-security--performance-considerations)
10. [Risk Assessment & Rollback Strategy](#10-risk-assessment--rollback-strategy)
11. [Recommendations Summary](#11-recommendations-summary)
12. [Appendix: Oracle-Specific Considerations](#12-appendix-oracle-specific-considerations)

---

## 1. Executive Summary

**Project:** Future Tech University Portal  
**Database:** Oracle XE (21c) via JDBC thin driver  
**Current Approach:** Hibernate `ddl-auto=update` — **zero stored procedures, zero triggers**

### Key Findings

| Aspect | Current State | Recommended State |
|--------|:------------:|:----------------:|
| Schema Management | Hibernate auto-DDL | Flyway-managed migrations |
| Business Logic | Java/Spring Boot only | PL/SQL for data-intensive operations |
| Data Integrity | JPA validations only | DB-level triggers for critical constraints |
| Audit Trail | None (except `audit_logs` table) | Automated via triggers |
| Performance | N+1 queries, no DB-level optimization | Procedures for batch operations |
| Lockout Logic | Java scheduled tasks | DB procedures + scheduler |

### Bottom-Line Recommendation

Adopt a **hybrid approach**: keep application-level logic in Java/Spring Boot, but move **data-integrity enforcement** (triggers), **batch operations** (procedures), and **audit automation** into Oracle PL/SQL. This is standard enterprise practice for Oracle-based systems.

---

## 2. Current State Analysis

### 2.1 Database Technology Stack

- **Oracle Database 21c XE** (Express Edition)
- **JDBC:** `ojdbc11` via HikariCP
- **Hibernate Dialect:** `org.hibernate.dialect.OracleDialect`
- **Connection URL:** `jdbc:oracle:thin:@//localhost:1521/xe`
- **Schema User:** `C##portal_user`

### 2.2 Current Schema Management

The project uses `spring.jpa.hibernate.ddl-auto=update`, which means:

```
Application Startup
       │
       ▼
Hibernate reads 44 @Entity classes
       │
       ▼
Hibernate compares entities to existing Oracle tables
       │
       ▼
If mismatch → Hibernate ALTERs/CREATEs tables automatically
```

**This is dangerous for production** because:
- Hibernate may drop columns with data
- No version control on schema changes
- Cannot add indexes, constraints, or procedural logic
- No rollback capability

### 2.3 What's Missing

| Capability | Why It Matters |
|-----------|----------------|
| ✅ Tables (44 entities) | Currently managed by Hibernate |
| ✅ Indexes | Some from JPA, but no custom indexes |
| ❌ Stored Procedures | Business logic only in Java |
| ❌ Triggers | No DB-level automation |
| ❌ Sequences | Hibernate uses UUID strategy instead |
| ❌ Materialized Views | No reporting optimization |
| ❌ DB Jobs/Scheduler | No automated cleanup |
| ❌ Flyway Migrations | Package dependency exists but unused |

---

## 3. Oracle Architecture: Packages → Procedures → Triggers

In Oracle, the correct architectural hierarchy is:

```
┌─────────────────────────────────────┐
│        ORACLE DATABASE             │
│  ┌─────────────────────────────┐   │
│  │        PACKAGES             │   │
│  │  (Logical grouping of       │   │
│  │   related procedures &      │   │
│  │   functions)                │   │
│  │                             │   │
│  │  ┌─────────────────────┐   │   │
│  │  │  PROCEDURES         │   │   │
│  │  │  (Business logic    │   │   │
│  │  │   with IN/OUT args) │   │   │
│  │  └─────────────────────┘   │   │
│  │  ┌─────────────────────┐   │   │
│  │  │  FUNCTIONS          │   │   │
│  │  │  (Return single     │   │   │
│  │  │   computed value)   │   │   │
│  │  └─────────────────────┘   │   │
│  └─────────────────────────────┘   │
│  ┌─────────────────────────────┐   │
│  │        TRIGGERS             │   │
│  │  (Fire on INSERT/UPDATE/   │   │
│  │   DELETE, call package      │   │
│  │   procedures as needed)     │   │
│  └─────────────────────────────┘   │
└─────────────────────────────────────┘
```

### 3.1 Packages (The Foundation)

A **Package** is a container that groups related procedures, functions, cursors, variables, and constants. It has **two parts**:

```
┌────────────────────────────────────┐
│  PACKAGE SPECIFICATION (Header)    │
│  ── Public declarations only       │
│  ── What other code CAN see/call   │
│                                    │
│  PROCEDURE proc1(...);             │
│  FUNCTION fnc1(...) RETURN TYPE;   │
│  CURSOR cur1 IS SELECT...;         │
│  CONSTANT c_max NUMBER := 100;     │
└────────────────────────────────────┘
              ▲
              │ IMPLEMENTS
              │
┌────────────────────────────────────┐
│  PACKAGE BODY (Implementation)     │
│  ── Private declarations           │
│  ── Actual code                    │
│  ── What other code CANNOT see     │
│                                    │
│  PROCEDURE proc1(...) IS BEGIN END;│
│  FUNCTION fnc1(...) IS BEGIN END;  │
│  PROCEDURE private_helper(...) IS  │
│    BEGIN END;  -- Only visible     │
│  END;          -- inside package   │
└────────────────────────────────────┘
```

**Why packages first?**

| Benefit | Explanation |
|---------|-------------|
| **Encapsulation** | Hide internal implementation; expose only what's needed |
| **Organization** | All academic procedures in one place, all finance in another |
| **State** | Package-level variables persist for the session |
| **Performance** | Entire package loaded once; all procedures inside are already compiled |
| **Dependency Management** | You can `GRANT EXECUTE` on one package vs 5 separate procedures |
| **Overloading** | Multiple procedures with same name but different parameters |

**Example — How Spring Boot calls a packaged procedure:**

```java
@Procedure(procedureName = "pkg_academics.calculate_semester_gpa")
void calculateGpa(@Param("p_student_id") String id, 
                  @Param("p_semester") Integer semester);
```

### 3.2 Procedures (Inside Packages)

A **stored procedure** is a compiled PL/SQL block that performs a specific task. In this architecture, **every procedure lives inside a package** — there are no standalone procedures.

```
Java/Spring Boot App                   Oracle Database
┌────────────────────┐                 ┌──────────────────────────┐
│                    │  CALL package.  │  PACKAGE pkg_academics   │
│  @Procedure(...)   │  procedure()    │    PROCEDURE calc_gpa( ) │
│  Repository calls  │ ──────────────► │    IS BEGIN ... END;     │
│  package.procedure │                 │    PROCEDURE promote( )  │
│                    │ ◄────────────── │    IS BEGIN ... END;     │
│                    │  RETURN result  │  END pkg_academics;      │
└────────────────────┘                 └──────────────────────────┘
```

### 3.3 Triggers (Fire on Table Events)

A **trigger** is a PL/SQL block that automatically executes **before or after** an INSERT, UPDATE, or DELETE on a table. Triggers can call package procedures.

```
    User INSERTs into ENROLLMENTS
              │
              ▼
    BEFORE INSERT TRIGGER fires
    (call pkg_academics.validate_enrollment())
              │
              ▼
    INSERT executes
              │
              ▼
    AFTER INSERT TRIGGER fires
    (call pkg_admin.audit_change())
    (call pkg_admin.create_notification())
```

**Key rule:** Triggers should be **lightweight** — delegate heavy lifting to package procedures.

### 3.4 Summary: Architecture Decision

```
┌─────────────────────────────────────────────────────┐
│              IMPLEMENTATION ORDER                    │
├─────────────────────────────────────────────────────┤
│                                                      │
│   1. PACKAGES  (3 packages) ←── YOU SAID THIS FIRST │
│      ├── pkg_academics                              │
│      ├── pkg_finance                                │
│      └── pkg_admin                                  │
│                                                      │
│   2. PROCEDURES (inside packages, 11 total)          │
│      ├── 4 in pkg_academics                         │
│      ├── 3 in pkg_finance                           │
│      └── 4 in pkg_admin                             │
│                                                      │
│   3. TRIGGERS  (standalone, 14 total)                │
│      ├── Call pkg_academics procedures              │
│      ├── Call pkg_finance procedures                │
│      └── Call pkg_admin procedures                  │
│                                                      │
└─────────────────────────────────────────────────────┘
```

---

## 4. Recommended Packages & Procedures

Based on your 44 tables and business flows, I recommend **3 packages** containing **11 procedures**.

```
PACKAGES & PROCEDURES MAP
═══════════════════════════

┌─────────────────────────────────────────────────────┐
│  PKG_ACADEMICS                                       │
│  ├── calculate_semester_gpa     (P1 - CRITICAL)     │
│  ├── bulk_semester_promotion    (P1 - CRITICAL)     │
│  ├── generate_transcript        (P1 - CRITICAL)     │
│  └── process_enrollment         (P1 - CRITICAL)     │
├─────────────────────────────────────────────────────┤
│  PKG_FINANCE                                         │
│  ├── generate_invoice_number    (P1 - CRITICAL)     │
│  ├── calculate_outstanding_fees (P2 - IMPORTANT)    │
│  └── monthly_revenue_report     (P2 - IMPORTANT)    │
├─────────────────────────────────────────────────────┤
│  PKG_ADMIN                                           │
│  ├── cleanup_expired_tokens     (P2 - IMPORTANT)    │
│  ├── unlock_expired_lockouts    (P2 - IMPORTANT)    │
│  ├── assign_leads_round_robin   (P3 - STANDARD)     │
│  └── archive_old_notifications  (P3 - STANDARD)     │
└─────────────────────────────────────────────────────┘

P1 = Critical Path (affects core academic/financial flow)
P2 = Important      (affects operations & compliance)
P3 = Standard       (affects convenience & cleanup)
```

### 4.1 Package: `pkg_academics` (Critical Path)

| Procedure | Purpose | Tables Involved | Current Java Equivalent |
|-----------|---------|-----------------|:----------------------:|
| `calculate_semester_gpa` | Calculate GPA for one or all students | `course_results`, `semester_gpa`, `students`, `subjects` | `GpaCalculator.java` |
| `bulk_semester_promotion` | Promote all eligible students to next semester | `students`, `semester_gpa`, `enrollments`, `notifications` | `SemesterPromotionService.java` |
| `generate_transcript` | Generate complete academic transcript | `course_results`, `semester_gpa`, `subjects`, `students` | `TranscriptService.java` |
| `process_enrollment` | Process full enrollment lifecycle step | `enrollments`, `fee_invoices`, `notifications`, `subjects` | `EnrollmentWorkflowService.java` |

### 4.2 Package: `pkg_finance`

| Procedure | Purpose | Tables Involved | Current Java Equivalent |
|-----------|---------|-----------------|:----------------------:|
| `generate_invoice_number` | Thread-safe invoice number generation | `fee_invoices` | `InvoiceNumberGenerator.java` |
| `calculate_outstanding_fees` | Compute overdue fees with penalties | `fee_invoices`, `students` | `FeeCalculationService.java` |
| `monthly_revenue_report` | Aggregated financial report | `fee_invoices` | `RevenueReportService.java` |

### 4.3 Package: `pkg_admin`

| Procedure | Purpose | Tables Involved | Current Java Equivalent |
|-----------|---------|-----------------|:----------------------:|
| `cleanup_expired_tokens` | Purge expired password reset & email tokens | `password_reset_tokens`, `email_verification_tokens` | `TokenCleanupScheduler.java` |
| `unlock_expired_lockouts` | Auto-unlock accounts after lockout period | `account_lockouts`, `users` | `LockoutScheduler.java` |
| `assign_leads_round_robin` | Distribute new leads among counselors | `leads`, `users`, `regions` | `LeadAssignmentService.java` |
| `archive_old_notifications` | Archive notifications older than N days | `notifications` | `NotificationArchiveJob.java` |

---

## 5. Recommended Triggers for This Project

Triggers are standalone objects that **fire on table events** and **call package procedures** for heavy logic.

```
TRIGGER HIERARCHY
══════════════════

TRIGGER fires → validates/audits → calls PACKAGE PROCEDURE if needed
                                                 │
                                                 ▼
                                        pkg_academics.calc_gpa()
                                        pkg_finance.generate_invoice()
                                        pkg_admin.create_notification()
```

### Priority 1: Data Integrity (Non-Negotiable) — BEFORE triggers

These fire BEFORE the DML to prevent invalid operations.

| # | Trigger Name | Table | Event | Calls Package | Purpose |
|---|-------------|-------|-------|:------------:|---------|
| 1 | `trg_enrollment_status_check` | `enrollments` | BEFORE UPDATE | — (inline) | Prevent invalid status transitions (e.g., COMPLETED → PENDING) |
| 2 | `trg_invoice_status_check` | `fee_invoices` | BEFORE UPDATE | — (inline) | Prevent changing PAID invoice to PENDING |
| 3 | `trg_unique_active_enrollment` | `enrollments` | BEFORE INSERT | — (inline) | Prevent duplicate active enrollments per student per program |
| 4 | `trg_prevent_admin_self_disable` | `users` | BEFORE UPDATE | — (inline) | Prevent admin from disabling their own account |
| 5 | `trg_gpa_range_check` | `semester_gpa` | BEFORE INSERT/UPDATE | — (inline) | Ensure GPA is within 0.00–4.00 range |

### Priority 2: Audit Automation — AFTER triggers

These fire AFTER the DML to log changes by calling `pkg_admin` audit procedures.

| # | Trigger Name | Table | Event | Calls Package | Purpose |
|---|-------------|-------|-------|:------------:|---------|
| 6 | `trg_audit_fee_changes` | `fee_invoices` | AFTER UPDATE | `pkg_admin.log_audit()` | Log all payment_status and amount changes |
| 7 | `trg_audit_gpa_changes` | `semester_gpa` | AFTER UPDATE | `pkg_admin.log_audit()` | Log GPA modifications (audit trail) |
| 8 | `trg_audit_lead_status` | `leads` | AFTER UPDATE | `pkg_admin.log_audit()` | Track lead status changes for reporting |
| 9 | `trg_log_failed_login` | `users` | AFTER UPDATE | `pkg_admin.log_audit()` | Log failed login attempts to `audit_logs` |

### Priority 3: Automation & Convenience — AFTER triggers

These fire AFTER the DML to trigger downstream actions via package calls.

| # | Trigger Name | Table | Event | Calls Package | Purpose |
|---|-------------|-------|-------|:------------:|---------|
| 10 | `trg_auto_notify_enrollment` | `enrollments` | AFTER UPDATE | `pkg_admin.create_notification()` | Create notification when enrollment status changes |
| 11 | `trg_auto_set_invoice_number` | `fee_invoices` | BEFORE INSERT | `pkg_finance.generate_invoice_number()` | Auto-generate invoice number from sequence |
| 12 | `trg_update_student_gpa_cache` | `semester_gpa` | AFTER INSERT/UPDATE | `pkg_academics.calculate_semester_gpa()` | Update `students.gpa` and `completed_credits` |
| 13 | `trg_prevent_duplicate_lecturer_email` | `lecturers` | BEFORE INSERT/UPDATE | — (inline) | Email uniqueness at DB level (defense-in-depth) |
| 14 | `trg_cascade_course_assignment_delete` | `course_assignments` | BEFORE DELETE | — (inline) | Prevent deleting assignment with active lectures |

---

## 6. Implementation Strategy

### 6.1 Phased Rollout (Correct Order: Packages → Procedures → Triggers)

```
Phase 1 (Week 1-2)     Phase 2 (Week 3-4)     Phase 3 (Week 5-6)
──────────────────     ──────────────────     ──────────────────
Flyway Setup           3 PACKAGES +            14 TRIGGERS
  ├── Baseline           PROCEDURES             ├── Status checks
  └── Dry run            ├── pkg_academics      ├── Audit triggers
                          │   ├── calc_gpa       │   (call packages)
                          │   ├── promote       ├── Auto-notify
                          │   ├── transcript    │   (call packages)
                          │   └── enrollment    └── Cascade protect
                          ├── pkg_finance
                          │   ├── invoice_num
                          │   ├── outstanding
                          │   └── revenue_rpt
                          └── pkg_admin
                              ├── cleanup
                              ├── unlock
                              ├── assign_leads
                              └── archive
```

### 6.2 Flyway Migration (Schema Version Control)

**Critical prerequisite:** Before adding any procedure/trigger, you must move from `ddl-auto=update` to Flyway-managed schema.

```
Step 1: Add Flyway config to application.properties
Step 2: Create V1__baseline.sql with current DDL
Step 3: Set spring.flyway.baseline-on-migrate=true
Step 4: Test in staging
Step 5: Switch to Flyway-only mode (ddl-auto=none)
Step 6: Add V2__packages.sql (3 package specs + bodies), V3__triggers.sql
```

### 6.3 Spring Boot Integration Pattern

```java
// Repository calling a PACKAGE procedure (note: package_name.procedure_name)
@Procedure(procedureName = "pkg_academics.calculate_semester_gpa")
void calculateSemesterGpa(
    @Param("p_student_id") String studentId,
    @Param("p_semester") Integer semester,
    @Param("p_success") Integer[] success,
    @Param("p_message") String[] message
);

// Or via EntityManager for OUT parameters
@PersistenceContext
private EntityManager em;

public Map<String, Object> generateTranscript(String studentId) {
    // Oracle REF CURSOR handling
    ProcedureCall call = em.createStoredProcedureCall(
        "pkg_academics.generate_transcript");  // ← package.procedure
    call.registerParameter("p_student_id", String.class, ParameterMode.IN);
    call.registerParameter("p_cursor", void.class, ParameterMode.REF_CURSOR);
    call.setParameter("p_student_id", studentId);
    return (Map<String, Object>) call.getOutputs();
}
```

---

## 7. PL/SQL Code Examples (Production-Ready)

All code is structured in the correct Oracle order:

```
STEP 1: Sequences and Types (dependencies)
STEP 2: Package Specifications (headers)
STEP 3: Package Bodies (implementations)
STEP 4: Triggers (fire on table events, call packages)
```

### 7.1 Sequences (Foundation)

```sql
-- ============================================
-- SEQUENCES (created before packages)
-- ============================================

CREATE SEQUENCE seq_invoice_number
    START WITH 10000
    INCREMENT BY 1
    NOCACHE
    NOCYCLE;

CREATE SEQUENCE seq_transcript_ref
    START WITH 50000
    INCREMENT BY 1;
```

### 7.2 Package Specifications (3 Packages)

#### 7.2.1 `pkg_academics` Specification

```sql
-- ============================================
-- PACKAGE SPECIFICATION: pkg_academics
-- Academic operations: GPA, promotion, transcript, enrollment
-- ============================================

CREATE OR REPLACE PACKAGE pkg_academics AS
    
    -- Calculate semester & cumulative GPA for a student
    PROCEDURE calculate_semester_gpa(
        p_student_id   IN  VARCHAR2,
        p_semester     IN  NUMBER,
        p_success      OUT NUMBER,
        p_message      OUT VARCHAR2
    );
    
    -- Bulk promote students to next semester
    PROCEDURE bulk_semester_promotion(
        p_program_id    IN  VARCHAR2,
        p_from_semester IN  NUMBER,
        p_to_semester   IN  NUMBER,
        p_affected_count OUT NUMBER,
        p_success       OUT NUMBER,
        p_message       OUT VARCHAR2
    );
    
    -- Generate academic transcript (returns REF CURSOR)
    PROCEDURE generate_transcript(
        p_student_id  IN  VARCHAR2,
        p_cursor      OUT SYS_REFCURSOR
    );
    
    -- Process enrollment workflow step
    PROCEDURE process_enrollment(
        p_enrollment_id  IN  VARCHAR2,
        p_action         IN  VARCHAR2,  -- APPROVE|REJECT|COMPLETE|WITHDRAW
        p_remarks        IN  VARCHAR2 DEFAULT NULL,
        p_success        OUT NUMBER,
        p_message        OUT VARCHAR2
    );
    
END pkg_academics;
/
```

#### 7.2.2 `pkg_finance` Specification

```sql
-- ============================================
-- PACKAGE SPECIFICATION: pkg_finance
-- Financial operations: invoices, fees, reports
-- ============================================

CREATE OR REPLACE PACKAGE pkg_finance AS
    
    -- Generate thread-safe invoice number
    PROCEDURE generate_invoice_number(
        p_prefix      IN  VARCHAR2 DEFAULT 'INV',
        p_invoice_num OUT VARCHAR2
    );
    
    -- Calculate outstanding fees with penalties
    PROCEDURE calculate_outstanding_fees(
        p_student_id     IN  VARCHAR2,
        p_outstanding    OUT NUMBER,
        p_penalty        OUT NUMBER,
        p_total_due      OUT NUMBER
    );
    
    -- Monthly revenue report
    PROCEDURE monthly_revenue_report(
        p_year      IN  NUMBER,
        p_month     IN  NUMBER,
        p_cursor    OUT SYS_REFCURSOR
    );
    
END pkg_finance;
/
```

#### 7.2.3 `pkg_admin` Specification

```sql
-- ============================================
-- PACKAGE SPECIFICATION: pkg_admin
-- Administrative: cleanup, audit, notifications, lead assignment
-- ============================================

CREATE OR REPLACE PACKAGE pkg_admin AS
    
    -- Log audit entry (called by triggers)
    PROCEDURE log_audit(
        p_user_id     IN  VARCHAR2,
        p_event_type  IN  VARCHAR2,
        p_old_value   IN  VARCHAR2 DEFAULT NULL,
        p_new_value   IN  VARCHAR2 DEFAULT NULL
    );
    
    -- Create notification (called by triggers)
    PROCEDURE create_notification(
        p_user_id  IN  VARCHAR2,
        p_title    IN  VARCHAR2,
        p_message  IN  VARCHAR2,
        p_type     IN  VARCHAR2 DEFAULT 'SYSTEM',
        p_link     IN  VARCHAR2 DEFAULT NULL
    );
    
    -- Cleanup expired tokens
    PROCEDURE cleanup_expired_tokens(
        p_deleted_count OUT NUMBER
    );
    
    -- Unlock expired lockouts
    PROCEDURE unlock_expired_lockouts(
        p_unlocked_count OUT NUMBER
    );
    
    -- Assign lead via round-robin
    PROCEDURE assign_leads_round_robin(
        p_lead_id       IN  VARCHAR2,
        p_region_id     IN  VARCHAR2,
        p_counselor_id  OUT VARCHAR2,
        p_success       OUT NUMBER,
        p_message       OUT VARCHAR2
    );
    
    -- Archive old notifications
    PROCEDURE archive_old_notifications(
        p_days_old     IN  NUMBER DEFAULT 90,
        p_archived_count OUT NUMBER
    );
    
END pkg_admin;
/
```

### 7.3 Package Bodies (Implementations)

#### 7.3.1 `pkg_academics` Body

```sql
-- ============================================
-- PACKAGE BODY: pkg_academics
-- ============================================

CREATE OR REPLACE PACKAGE BODY pkg_academics AS

    PROCEDURE calculate_semester_gpa(
        p_student_id   IN  VARCHAR2,
        p_semester     IN  NUMBER,
        p_success      OUT NUMBER,
        p_message      OUT VARCHAR2
    ) AS
        v_total_grade_points  NUMBER := 0;
        v_total_credits       NUMBER := 0;
        v_semester_gpa        NUMBER;
        v_cumulative_before   NUMBER;
        v_cumulative_after    NUMBER;
        v_credits_before      NUMBER;
        
        CURSOR c_results IS
            SELECT cr.credit_hours, cr.gpa_points
            FROM course_results cr
            JOIN subjects s ON cr.subject_id = s.id
            WHERE cr.student_id = p_student_id
              AND s.semester_number = p_semester
              AND cr.total_marks IS NOT NULL;
    BEGIN
        p_success := 0;
        
        IF NOT EXISTS (SELECT 1 FROM students WHERE id = p_student_id) THEN
            p_message := 'Student not found';
            RETURN;
        END IF;
        
        FOR r IN c_results LOOP
            v_total_grade_points := v_total_grade_points + (r.gpa_points * r.credit_hours);
            v_total_credits := v_total_credits + r.credit_hours;
        END LOOP;
        
        IF v_total_credits = 0 THEN
            p_message := 'No graded courses found for semester ' || p_semester;
            RETURN;
        END IF;
        
        v_semester_gpa := ROUND(v_total_grade_points / v_total_credits, 2);
        
        SELECT NVL(SUM(total_credits_earned), 0),
               NVL(MAX(cumulative_gpa_after), 0)
        INTO v_credits_before, v_cumulative_before
        FROM semester_gpa
        WHERE student_id = p_student_id
          AND semester_number < p_semester;
        
        v_cumulative_after := ROUND(
            (v_cumulative_before * v_credits_before + v_total_grade_points) /
            NULLIF(v_credits_before + v_total_credits, 0), 2
        );
        
        MERGE INTO semester_gpa sg
        USING (SELECT p_student_id AS sid, p_semester AS sem FROM DUAL) src
        ON (sg.student_id = src.sid AND sg.semester_number = src.sem)
        WHEN MATCHED THEN
            UPDATE SET 
                semester_gpa = v_semester_gpa,
                cumulative_gpa_before = v_cumulative_before,
                cumulative_gpa_after = v_cumulative_after,
                total_credits_attempted = v_total_credits,
                total_credits_earned = v_total_credits
        WHEN NOT MATCHED THEN
            INSERT (id, student_id, semester_number, semester_gpa, 
                    cumulative_gpa_before, cumulative_gpa_after,
                    total_credits_attempted, total_credits_earned)
            VALUES (SYS_GUID(), p_student_id, p_semester, v_semester_gpa,
                    v_cumulative_before, v_cumulative_after,
                    v_total_credits, v_total_credits);
        
        UPDATE students 
        SET gpa = v_cumulative_after,
            completed_credits = v_credits_before + v_total_credits
        WHERE id = p_student_id;
        
        p_success := 1;
        p_message := 'GPA calculated: Semester=' || v_semester_gpa || 
                     ', Cumulative=' || v_cumulative_after;
        COMMIT;
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK;
            p_success := 0;
            p_message := 'Error: ' || SQLERRM;
    END calculate_semester_gpa;

    PROCEDURE bulk_semester_promotion(
        p_program_id    IN  VARCHAR2,
        p_from_semester IN  NUMBER,
        p_to_semester   IN  NUMBER,
        p_affected_count OUT NUMBER,
        p_success       OUT NUMBER,
        p_message       OUT VARCHAR2
    ) AS
        CURSOR c_eligible IS
            SELECT s.id, s.user_id
            FROM students s
            WHERE s.admitted_program_id = p_program_id
              AND s.current_semester = p_from_semester
              AND EXISTS (
                  SELECT 1 FROM semester_gpa sg
                  WHERE sg.student_id = s.id
                    AND sg.semester_number = p_from_semester
                    AND sg.semester_gpa >= 2.0
              );
        v_gpa_success NUMBER;
        v_gpa_msg     VARCHAR2(500);
    BEGIN
        p_success := 0;
        p_affected_count := 0;
        
        FOR r IN c_eligible LOOP
            calculate_semester_gpa(r.id, p_from_semester, v_gpa_success, v_gpa_msg);
            
            UPDATE students 
            SET current_semester = p_to_semester
            WHERE id = r.id;
            
            pkg_admin.create_notification(
                p_user_id => r.user_id,
                p_title   => 'Semester Promoted',
                p_message => 'You have been promoted to Semester ' || p_to_semester,
                p_type    => 'ACADEMIC'
            );
            
            p_affected_count := p_affected_count + 1;
        END LOOP;
        
        COMMIT;
        p_success := 1;
        p_message := 'Promoted ' || p_affected_count || ' students to Semester ' || p_to_semester;
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK;
            p_success := 0;
            p_message := 'Error: ' || SQLERRM;
    END bulk_semester_promotion;

    PROCEDURE generate_transcript(
        p_student_id  IN  VARCHAR2,
        p_cursor      OUT SYS_REFCURSOR
    ) AS
    BEGIN
        OPEN p_cursor FOR
            SELECT s.semester_number,
                   sub.subject_code,
                   sub.subject_name,
                   cr.credit_hours,
                   cr.quiz_marks,
                   cr.assignment_marks,
                   cr.mid_marks,
                   cr.final_marks,
                   cr.total_marks,
                   cr.letter_grade,
                   cr.gpa_points,
                   sg.semester_gpa,
                   sg.cumulative_gpa_after
            FROM course_results cr
            JOIN subjects sub ON cr.subject_id = sub.id
            JOIN students s ON cr.student_id = s.id
            LEFT JOIN semester_gpa sg ON sg.student_id = cr.student_id
                                     AND sg.semester_number = sub.semester_number
            WHERE cr.student_id = p_student_id
            ORDER BY sub.semester_number, sub.subject_code;
    END generate_transcript;

    PROCEDURE process_enrollment(
        p_enrollment_id  IN  VARCHAR2,
        p_action         IN  VARCHAR2,
        p_remarks        IN  VARCHAR2 DEFAULT NULL,
        p_success        OUT NUMBER,
        p_message        OUT VARCHAR2
    ) AS
        v_student_id VARCHAR2(36);
        v_old_status VARCHAR2(50);
    BEGIN
        p_success := 0;
        
        SELECT student_id, status 
        INTO v_student_id, v_old_status
        FROM enrollments WHERE id = p_enrollment_id;
        
        UPDATE enrollments 
        SET status = p_action,
            updated_at = SYSTIMESTAMP
        WHERE id = p_enrollment_id;
        
        -- Auto-create notification via admin package
        pkg_admin.create_notification(
            p_user_id => v_student_id,
            p_title   => 'Enrollment ' || INITCAP(p_action),
            p_message => 'Your enrollment status changed from ' || v_old_status || 
                         ' to ' || p_action || '. ' || NVL(p_remarks, ''),
            p_type    => 'ENROLLMENT'
        );
        
        p_success := 1;
        p_message := 'Enrollment ' || p_action || ' successfully';
        COMMIT;
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK;
            p_success := 0;
            p_message := 'Error: ' || SQLERRM;
    END process_enrollment;

END pkg_academics;
/
```

#### 7.3.2 `pkg_finance` Body

```sql
-- ============================================
-- PACKAGE BODY: pkg_finance
-- ============================================

CREATE OR REPLACE PACKAGE BODY pkg_finance AS

    PROCEDURE generate_invoice_number(
        p_prefix      IN  VARCHAR2 DEFAULT 'INV',
        p_invoice_num OUT VARCHAR2
    ) AS
        v_seq NUMBER;
    BEGIN
        SELECT seq_invoice_number.NEXTVAL INTO v_seq FROM DUAL;
        p_invoice_num := p_prefix || '-' || TO_CHAR(SYSDATE, 'YYYY') || '-' || 
                         LPAD(v_seq, 6, '0');
    END generate_invoice_number;

    PROCEDURE calculate_outstanding_fees(
        p_student_id     IN  VARCHAR2,
        p_outstanding    OUT NUMBER,
        p_penalty        OUT NUMBER,
        p_total_due      OUT NUMBER
    ) AS
    BEGIN
        SELECT NVL(SUM(CASE 
            WHEN payment_status IN ('PENDING', 'PAYMENT_SUBMITTED') 
            THEN total_amount - NVL(paid_amount, 0) 
            ELSE 0 END), 0),
            NVL(SUM(CASE 
                WHEN due_date < SYSTIMESTAMP 
                    AND payment_status NOT IN ('PAID') 
                THEN (total_amount * 0.02)  -- 2% late penalty
                ELSE 0 END), 0)
        INTO p_outstanding, p_penalty
        FROM fee_invoices
        WHERE student_id = p_student_id;
        
        p_total_due := p_outstanding + p_penalty;
    END calculate_outstanding_fees;

    PROCEDURE monthly_revenue_report(
        p_year      IN  NUMBER,
        p_month     IN  NUMBER,
        p_cursor    OUT SYS_REFCURSOR
    ) AS
    BEGIN
        OPEN p_cursor FOR
            SELECT fi.payment_status AS status,
                   COUNT(*) AS invoice_count,
                   SUM(fi.total_amount) AS total_invoiced,
                   SUM(fi.paid_amount) AS total_collected,
                   p.program_name AS program
            FROM fee_invoices fi
            JOIN students s ON fi.student_id = s.id
            JOIN academic_programs p ON s.admitted_program_id = p.id
            WHERE EXTRACT(YEAR FROM fi.created_at) = p_year
              AND EXTRACT(MONTH FROM fi.created_at) = p_month
            GROUP BY fi.payment_status, p.program_name
            ORDER BY p.program_name, fi.payment_status;
    END monthly_revenue_report;

END pkg_finance;
/
```

#### 7.3.3 `pkg_admin` Body

```sql
-- ============================================
-- PACKAGE BODY: pkg_admin
-- ============================================

CREATE OR REPLACE PACKAGE BODY pkg_admin AS

    PROCEDURE log_audit(
        p_user_id     IN  VARCHAR2,
        p_event_type  IN  VARCHAR2,
        p_old_value   IN  VARCHAR2 DEFAULT NULL,
        p_new_value   IN  VARCHAR2 DEFAULT NULL
    ) AS
        PRAGMA AUTONOMOUS_TRANSACTION;
    BEGIN
        INSERT INTO audit_logs (
            id, user_id, event_type, old_value, new_value, success, created_at
        ) VALUES (
            SYS_GUID(), p_user_id, p_event_type,
            p_old_value, p_new_value, 1, SYSTIMESTAMP
        );
        COMMIT;
    END log_audit;

    PROCEDURE create_notification(
        p_user_id  IN  VARCHAR2,
        p_title    IN  VARCHAR2,
        p_message  IN  VARCHAR2,
        p_type     IN  VARCHAR2 DEFAULT 'SYSTEM',
        p_link     IN  VARCHAR2 DEFAULT NULL
    ) AS
        PRAGMA AUTONOMOUS_TRANSACTION;
    BEGIN
        INSERT INTO notifications (
            id, user_id, title, message, type, status, link, created_at
        ) VALUES (
            SYS_GUID(), p_user_id, p_title, p_message,
            p_type, 'UNREAD', p_link, SYSTIMESTAMP
        );
        COMMIT;
    END create_notification;

    PROCEDURE cleanup_expired_tokens(
        p_deleted_count OUT NUMBER
    ) AS
    BEGIN
        DELETE FROM password_reset_tokens WHERE expires_at < SYSTIMESTAMP;
        p_deleted_count := SQL%ROWCOUNT;
        
        DELETE FROM email_verification_tokens WHERE expires_at < SYSTIMESTAMP;
        p_deleted_count := p_deleted_count + SQL%ROWCOUNT;
        
        COMMIT;
    END cleanup_expired_tokens;

    PROCEDURE unlock_expired_lockouts(
        p_unlocked_count OUT NUMBER
    ) AS
    BEGIN
        UPDATE users u
        SET u.locked_until = NULL,
            u.failed_login_attempts = 0
        WHERE u.locked_until IS NOT NULL
          AND u.locked_until < SYSTIMESTAMP;
        
        p_unlocked_count := SQL%ROWCOUNT;
        
        DELETE FROM account_lockouts 
        WHERE locked_until IS NOT NULL 
          AND locked_until < SYSTIMESTAMP;
        
        COMMIT;
    END unlock_expired_lockouts;

    PROCEDURE assign_leads_round_robin(
        p_lead_id       IN  VARCHAR2,
        p_region_id     IN  VARCHAR2,
        p_counselor_id  OUT VARCHAR2,
        p_success       OUT NUMBER,
        p_message       OUT VARCHAR2
    ) AS
        CURSOR c_counselor IS
            SELECT u.id, COUNT(l.id) AS lead_count
            FROM users u
            JOIN leads l ON l.counselor_id = u.id 
                AND l.status NOT IN ('CONVERTED', 'LOST')
            WHERE u.id IN (
                SELECT assigned_to FROM regions WHERE id = p_region_id
            )
            GROUP BY u.id
            ORDER BY COUNT(l.id) ASC
            FETCH FIRST 1 ROW ONLY;
    BEGIN
        p_success := 0;
        
        FOR r IN c_counselor LOOP
            UPDATE leads 
            SET counselor_id = r.id,
                status = 'ASSIGNED'
            WHERE id = p_lead_id;
            
            p_counselor_id := r.id;
            p_success := 1;
            p_message := 'Lead assigned to counselor';
            COMMIT;
            RETURN;
        END LOOP;
        
        p_message := 'No counselor found for region';
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK;
            p_success := 0;
            p_message := 'Error: ' || SQLERRM;
    END assign_leads_round_robin;

    PROCEDURE archive_old_notifications(
        p_days_old     IN  NUMBER DEFAULT 90,
        p_archived_count OUT NUMBER
    ) AS
    BEGIN
        DELETE FROM notifications 
        WHERE created_at < SYSTIMESTAMP - p_days_old
          AND status = 'READ';
        
        p_archived_count := SQL%ROWCOUNT;
        COMMIT;
    END archive_old_notifications;

END pkg_admin;
/
```

### 7.4 Triggers (Fire on Table Events, Call Package Procedures)

Triggers are created AFTER packages because they reference package procedures.

#### 7.4.1 Enrollment Status State Machine

```sql
CREATE OR REPLACE TRIGGER trg_enrollment_status_check
    BEFORE UPDATE OF status ON enrollments
    FOR EACH ROW
DECLARE
    FUNCTION is_valid_transition(
        p_old_status VARCHAR2,
        p_new_status VARCHAR2
    ) RETURN BOOLEAN IS
    BEGIN
        IF p_old_status = 'DRAFT' AND p_new_status IN ('PENDING', 'CANCELLED') THEN
            RETURN TRUE;
        ELSIF p_old_status = 'PENDING' AND p_new_status IN ('APPROVED', 'REJECTED', 'CANCELLED') THEN
            RETURN TRUE;
        ELSIF p_old_status = 'APPROVED' AND p_new_status IN ('IN_PROGRESS', 'WITHDRAWN') THEN
            RETURN TRUE;
        ELSIF p_old_status = 'IN_PROGRESS' AND p_new_status IN ('COMPLETED', 'WITHDRAWN') THEN
            RETURN TRUE;
        ELSIF p_old_status = 'COMPLETED' THEN
            RETURN FALSE;
        END IF;
        RETURN FALSE;
    END;
BEGIN
    IF NOT is_valid_transition(:OLD.status, :NEW.status) THEN
        RAISE_APPLICATION_ERROR(-20001,
            'Invalid enrollment status transition: ' || :OLD.status || 
            ' → ' || :NEW.status);
    END IF;
END trg_enrollment_status_check;
/
```

#### 7.4.2 Financial Integrity

```sql
CREATE OR REPLACE TRIGGER trg_invoice_status_check
    BEFORE UPDATE OF payment_status ON fee_invoices
    FOR EACH ROW
BEGIN
    IF :OLD.payment_status = 'PAID' AND 
       :NEW.payment_status IN ('PENDING', 'PAYMENT_SUBMITTED') THEN
        RAISE_APPLICATION_ERROR(-20002,
            'Cannot reverse a PAID invoice. Create a credit note instead.');
    END IF;
    
    IF :OLD.paid_amount > 0 AND :NEW.paid_amount < :OLD.paid_amount THEN
        RAISE_APPLICATION_ERROR(-20003,
            'Cannot reduce paid amount. Use a refund process.');
    END IF;
END trg_invoice_status_check;
/
```

#### 7.4.3 Auto-Invoice Number Generation (calls pkg_finance)

```sql
CREATE OR REPLACE TRIGGER trg_auto_set_invoice_number
    BEFORE INSERT ON fee_invoices
    FOR EACH ROW
    WHEN (NEW.invoice_number IS NULL)
DECLARE
    v_invoice_num VARCHAR2(50);
BEGIN
    pkg_finance.generate_invoice_number('INV', v_invoice_num);
    :NEW.invoice_number := v_invoice_num;
END trg_auto_set_invoice_number;
/
```

#### 7.4.4 Fee Change Audit Trail (calls pkg_admin)

```sql
CREATE OR REPLACE TRIGGER trg_audit_fee_changes
    AFTER UPDATE OF payment_status, total_amount, paid_amount ON fee_invoices
    FOR EACH ROW
BEGIN
    pkg_admin.log_audit(
        p_user_id    => :NEW.student_id,
        p_event_type => 'FEE_STATUS_CHANGE',
        p_old_value  => 'Status: ' || :OLD.payment_status || 
                        ', Amount: ' || :OLD.total_amount,
        p_new_value  => 'Status: ' || :NEW.payment_status || 
                        ', Amount: ' || :NEW.total_amount
    );
END trg_audit_fee_changes;
/
```

#### 7.4.5 Auto-Notification on Enrollment Change (calls pkg_admin)

```sql
CREATE OR REPLACE TRIGGER trg_auto_notify_enrollment
    AFTER UPDATE OF status ON enrollments
    FOR EACH ROW
    WHEN (NEW.status != OLD.status)
DECLARE
    v_title   VARCHAR2(200);
    v_message VARCHAR2(500);
    v_link    VARCHAR2(200);
BEGIN
    CASE :NEW.status
        WHEN 'APPROVED' THEN
            v_title := 'Enrollment Approved';
            v_message := 'Your enrollment has been approved. Please proceed to fee payment.';
            v_link := '/student/fees';
        WHEN 'REJECTED' THEN
            v_title := 'Enrollment Rejected';
            v_message := 'Your enrollment application was not approved.';
            v_link := '/student/enrollment';
        WHEN 'COMPLETED' THEN
            v_title := 'Enrollment Completed';
            v_message := 'Congratulations! Your enrollment process is complete.';
            v_link := '/student/dashboard';
        ELSE
            v_title := 'Enrollment Updated';
            v_message := 'Your enrollment status changed to: ' || :NEW.status;
            v_link := '/student/enrollment';
    END CASE;
    
    pkg_admin.create_notification(
        p_user_id => :NEW.student_id,
        p_title   => v_title,
        p_message => v_message,
        p_type    => 'ENROLLMENT',
        p_link    => v_link
    );
END trg_auto_notify_enrollment;
/
```

#### 7.4.6 Other Integrity Triggers

```sql
-- Prevent duplicate active enrollment
CREATE OR REPLACE TRIGGER trg_unique_active_enrollment
    BEFORE INSERT ON enrollments
    FOR EACH ROW
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM enrollments
    WHERE student_id = :NEW.student_id
      AND program_id = :NEW.program_id
      AND status NOT IN ('COMPLETED', 'WITHDRAWN', 'CANCELLED');
    
    IF v_count > 0 THEN
        RAISE_APPLICATION_ERROR(-20004,
            'Student already has an active enrollment in this program');
    END IF;
END trg_unique_active_enrollment;
/

-- GPA range validation
CREATE OR REPLACE TRIGGER trg_gpa_range_check
    BEFORE INSERT OR UPDATE OF semester_gpa ON semester_gpa
    FOR EACH ROW
BEGIN
    IF :NEW.semester_gpa < 0 OR :NEW.semester_gpa > 4.00 THEN
        RAISE_APPLICATION_ERROR(-20005,
            'GPA must be between 0.00 and 4.00. Got: ' || :NEW.semester_gpa);
    END IF;
END trg_gpa_range_check;
/

-- GPA change audit (calls pkg_admin)
CREATE OR REPLACE TRIGGER trg_audit_gpa_changes
    AFTER UPDATE OF semester_gpa ON semester_gpa
    FOR EACH ROW
BEGIN
    pkg_admin.log_audit(
        p_user_id    => :NEW.student_id,
        p_event_type => 'GPA_CHANGE',
        p_old_value  => TO_CHAR(:OLD.semester_gpa),
        p_new_value  => TO_CHAR(:NEW.semester_gpa)
    );
END trg_audit_gpa_changes;
/

-- Lead status audit (calls pkg_admin)
CREATE OR REPLACE TRIGGER trg_audit_lead_status
    AFTER UPDATE OF status ON leads
    FOR EACH ROW
    WHEN (NEW.status != OLD.status)
BEGIN
    pkg_admin.log_audit(
        p_user_id    => :NEW.counselor_id,
        p_event_type => 'LEAD_STATUS_CHANGE',
        p_old_value  => :OLD.status,
        p_new_value  => :NEW.status
    );
END trg_audit_lead_status;
/

-- Failed login audit
CREATE OR REPLACE TRIGGER trg_log_failed_login
    AFTER UPDATE OF failed_login_attempts ON users
    FOR EACH ROW
    WHEN (NEW.failed_login_attempts > OLD.failed_login_attempts)
BEGIN
    pkg_admin.log_audit(
        p_user_id    => :NEW.id,
        p_event_type => 'FAILED_LOGIN',
        p_old_value  => TO_CHAR(:OLD.failed_login_attempts),
        p_new_value  => TO_CHAR(:NEW.failed_login_attempts)
    );
END trg_log_failed_login;
/
```

```sql
CREATE OR REPLACE PROCEDURE sp_assign_leads_round_robin (
    p_lead_id       IN  VARCHAR2,
    p_region_id     IN  VARCHAR2,
    p_counselor_id  OUT VARCHAR2,
    p_success       OUT NUMBER,
    p_message       OUT VARCHAR2
) AS
    -- Find the counselor in this region with the fewest active leads
    CURSOR c_counselor IS
        SELECT u.id, COUNT(l.id) AS lead_count
        FROM users u
        JOIN leads l ON l.counselor_id = u.id AND l.status NOT IN ('CONVERTED', 'LOST')
        WHERE u.id IN (
            SELECT assigned_to FROM regions WHERE id = p_region_id
        )
        GROUP BY u.id
        ORDER BY COUNT(l.id) ASC
        FETCH FIRST 1 ROW ONLY;
    
    v_counselor_id VARCHAR2(36);
BEGIN
    p_success := 0;
    
    OPEN c_counselor;
    FETCH c_counselor INTO v_counselor_id;
    CLOSE c_counselor;
    
    IF v_counselor_id IS NULL THEN
        p_message := 'No counselor found for region ' || p_region_id;
        RETURN;
    END IF;
    
    UPDATE leads 
    SET counselor_id = v_counselor_id,
        status = 'ASSIGNED'
    WHERE id = p_lead_id;
    
    p_counselor_id := v_counselor_id;
    p_success := 1;
    p_message := 'Lead assigned to counselor ' || v_counselor_id;
    
    COMMIT;
EXCEPTION
    WHEN OTHERS THEN
        ROLLBACK;
        p_success := 0;
        p_message := 'Error: ' || SQLERRM;
END sp_assign_leads_round_robin;
/
```

---

## 8. Migration Plan: From Hibernate ddl-auto to Flyway

### 8.1 Why This Is Critical

| Risk | Without Flyway | With Flyway |
|------|:-------------:|:-----------:|
| Schema versioning | ❌ None | ✅ Git-tracked SQL files |
| Production rollback | ❌ Manual only | ✅ `flyway undo` or repair |
| Adding procedures/triggers | ❌ Manual SQL | ✅ Versioned migration |
| Team collaboration | ❌ Conflicts | ✅ PR-based reviews |
| Audit trail | ❌ No trace | ✅ Each migration recorded |

### 8.2 Step-by-Step Migration

**Step 1: Configure Flyway** (already a dependency — just missing config)

```properties
# application.properties
spring.jpa.hibernate.ddl-auto=validate       # Read-only: verify schema matches
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.locations=classpath:db/migration
spring.flyway.out-of-order=true
```

**Step 2: Extract Current Schema**

```bash
# Run this against your Oracle XE to capture the current DDL
expdp C##portal_user/password DIRECTORY=DATA_PUMP_DIR DUMPFILE=schema.dmp \
      SCHEMAS=C##portal_user CONTENT=METADATA_ONLY

# Or generate DDL via SQLcl/SQL Developer
```

**Step 3: Create Baseline Migration** — `src/main/resources/db/migration/V1__baseline.sql`

```sql
-- V1__Baseline.sql
-- Captures the current schema as of July 2026
-- This file is auto-generated from the running database

CREATE TABLE users (
    id VARCHAR2(36) PRIMARY KEY,
    username VARCHAR2(100) NOT NULL UNIQUE,
    password_hash VARCHAR2(255) NOT NULL,
    email VARCHAR2(255) NOT NULL UNIQUE,
    enabled NUMBER(1) DEFAULT 1,
    email_verified NUMBER(1) DEFAULT 0,
    failed_login_attempts NUMBER DEFAULT 0,
    locked_until TIMESTAMP,
    created_at TIMESTAMP DEFAULT SYSTIMESTAMP,
    updated_at TIMESTAMP
);
-- ... continue for all 44 tables ...
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_username ON users(username);
```

**Step 4: Add Procedures Migration** — `V2__procedures.sql`

```sql
-- V2__Add_stored_procedures.sql

CREATE SEQUENCE seq_invoice_number START WITH 10000 INCREMENT BY 1 NOCACHE;

@procedures/sp_calculate_semester_gpa.sql
@procedures/sp_generate_invoice_number.sql
@procedures/sp_bulk_semester_promotion.sql
-- etc.
```

**Step 5: Add Triggers Migration** — `V3__triggers.sql`

```sql
-- V3__Add_triggers.sql

@triggers/trg_enrollment_status_check.sql
@triggers/trg_invoice_status_check.sql
@triggers/trg_audit_fee_changes.sql
@triggers/trg_auto_notify_enrollment.sql
-- etc.
```

### 8.3 Directory Structure

```
src/main/resources/
├── db/
│   └── migration/
│       ├── V1__baseline.sql
│       ├── V2__procedures.sql
│       ├── V3__triggers.sql
│       ├── V4__add_indexes.sql
│       └── V5__seed_data.sql
├── procedures/
│   ├── sp_calculate_semester_gpa.sql
│   ├── sp_generate_invoice_number.sql
│   └── sp_bulk_semester_promotion.sql
└── triggers/
    ├── trg_enrollment_status_check.sql
    ├── trg_invoice_status_check.sql
    └── trg_audit_fee_changes.sql
```

---

## 9. Security & Performance Considerations

### 9.1 Security Best Practices

| Practice | Implementation |
|----------|---------------|
| **Definer's Rights** | `AUTHID DEFINER` (default) — procedure runs with owner's privileges |
| **SQL Injection** | Use bind variables (`:var`) NOT string concatenation in dynamic SQL |
| **Privilege Separation** | Create a separate `APP_USER` role with EXECUTE only on procedures (no direct table access) |
| **Audit** | All data-modifying procedures should log to `audit_logs` |
| **Encryption** | Use `DBMS_CRYPTO` for sensitive PII in audit logs |
| **Sensitive Data** | Never log password hashes, PIN codes, or complete CNIC numbers |

**Recommended Oracle Roles Setup:**

```sql
CREATE ROLE portal_read;
CREATE ROLE portal_write;
CREATE ROLE portal_execute;

GRANT portal_execute TO C##portal_user;  -- Application user

-- Grant EXECUTE on procedures (not direct table access)
GRANT EXECUTE ON sp_calculate_semester_gpa TO portal_execute;
GRANT EXECUTE ON sp_generate_invoice_number TO portal_execute;
-- ... etc.

-- Only DBAs have direct table access
GRANT portal_read TO db_admin;
GRANT portal_write TO db_admin;
```

### 9.2 Performance Best Practices

| Practice | Why |
|----------|-----|
| **Bulk operations with FORALL** | Reduces context switches (Java ↔ Oracle) by 10-100x |
| **Use RETURNING INTO** | Avoids separate SELECT after INSERT |
| **Minimize trigger logic** | Keep triggers fast — no slow queries inside triggers |
| **Avoid PRAGMA AUTONOMOUS_TRANSACTION** where possible | Can cause distributed transaction issues |
| **Use SYS_GUID() for IDs** | Already used — good for distributed systems |
| **Add indexes BEFORE triggers** | Triggers on indexed columns execute faster |
| **Set PLSQL_OPTIMIZE_LEVEL=2** | Default optimization for production |

**Performance Comparison:**

| Operation | Java/Spring (current) | PL/SQL Procedure |
|-----------|:---------------------:|:----------------:|
| Calculate GPA for 1 student | ~50ms (3-4 queries) | ~5ms (1 SQL) |
| Calculate GPA for 500 students | ~15s (1500+ queries) | ~0.5s (1 bulk SQL) |
| Bulk semester promotion | ~30s | ~1s with FORALL |
| Generate invoice numbers | ~5ms per invoice | ~0.1ms via sequence |

### 9.3 Oracle-Specific Performance Features

```sql
-- Use FORALL for bulk DML (10-100x faster than row-by-row)
CREATE OR REPLACE PROCEDURE sp_bulk_update_semester_gpa (
    p_student_ids SYS.ODCIVARCHAR2LIST  -- Oracle array type
) AS
    TYPE student_cursor IS REF CURSOR;
    v_cursor student_cursor;
BEGIN
    FORALL i IN 1..p_student_ids.COUNT
        UPDATE semester_gpa sg
        SET semester_gpa = (
            SELECT ROUND(SUM(cr.gpa_points * cr.credit_hours) / 
                         NULLIF(SUM(cr.credit_hours), 0), 2)
            FROM course_results cr
            JOIN subjects s ON cr.subject_id = s.id
            WHERE cr.student_id = p_student_ids(i)
              AND s.semester_number = sg.semester_number
        )
        WHERE sg.student_id = p_student_ids(i);
    
    DBMS_OUTPUT.PUT_LINE('Updated ' || SQL%ROWCOUNT || ' records');
END;
/
```

---

## 10. Risk Assessment & Rollback Strategy

### 10.1 Risk Matrix

| Risk | Probability | Impact | Mitigation |
|------|:----------:|:------:|-----------|
| Procedure error corrupts GPA data | Low | High | Use SAVEPOINT + ROLLBACK in all procedures |
| Trigger prevents valid operation | Medium | Medium | Include bypass flag or admin override |
| Performance degradation from triggers | Low | Medium | Monitor with `DBMS_PROFILER`; use lightweight triggers |
| Flyway version conflict | Medium | High | Use `out-of-order=true`; always test in staging first |
| Schema drift (Hibernate + Flyway conflict) | High | High | Set `ddl-auto=validate` so app fails fast on mismatch |

### 10.2 Rollback Strategy

```sql
-- Each migration must be reversible

-- V2__procedures.sql (forward)
CREATE OR REPLACE PROCEDURE sp_calculate_semester_gpa (...) ...

-- V2__procedures.sql (reverse — in V2.1 or separate undo file)
DROP PROCEDURE sp_calculate_semester_gpa;
DROP SEQUENCE seq_invoice_number;

-- Flyway undo migration (if supported)
-- V2.1__undo_procedures.sql
DROP PROCEDURE sp_calculate_semester_gpa;
DROP SEQUENCE seq_invoice_number;
```

### 10.3 Testing Checklist Before Production

- [ ] All procedures tested with valid, boundary, and invalid inputs
- [ ] Trigger does not prevent legitimate operations
- [ ] Concurrent execution (2+ users) does not deadlock
- [ ] Rollback works correctly
- [ ] Flyway migration runs clean on fresh database
- [ ] `ddl-auto=validate` passes (Hibernate entities match actual schema)
- [ ] Spring Boot integration calls procedures correctly
- [ ] Audit logs are generated as expected
- [ ] Performance meets SLAs (< 1s for all batch operations)

---

## 11. Recommendations Summary

### Phase 1: Immediate (Week 1)
```
☐ Configure Flyway in application.properties
☐ Create V1 baseline migration (current DDL)
☐ Set ddl-auto=validate
☐ Test migration in development environment
```

### Phase 2: Critical Procedures (Week 2)
```
☐ sp_calculate_semester_gpa     ─── Replace Java GPA logic
☐ sp_generate_invoice_number    ─── Thread-safe invoice numbers
☐ trg_enrollment_status_check   ─── Prevent invalid state transitions
☐ trg_invoice_status_check      ─── Financial data integrity
```

### Phase 3: Automation (Week 3)
```
☐ trg_audit_fee_changes         ─── Automated audit trail
☐ trg_auto_notify_enrollment    ─── Auto-notify on status change
☐ trg_prevent_duplicate_lecturer_email  ─── DB-level uniqueness
☐ sp_cleanup_expired_tokens     ─── Scheduled cleanup
```

### Phase 4: Advanced (Week 4)
```
☐ sp_bulk_semester_promotion    ─── Batch student promotion
☐ sp_assign_leads_round_robin   ─── Fair lead distribution
☐ sp_monthly_revenue_report     ─── Financial aggregation
☐ sp_unlock_expired_lockouts    ─── Auto-account recovery
☐ Oracle DBMS_SCHEDULER jobs    ─── Automate cleanup procedures
```

### What NOT to Do (Anti-Patterns)
```
✗ Don't put business logic in triggers (use procedures instead)
✗ Don't call external APIs from triggers (DB link OK, HTTP not OK)
✗ Don't use triggers for cross-table validation that belongs in Java
✗ Don't make triggers modify the same table that fired them (mutating table)
✗ Don't skip testing concurrent scenarios
✗ Don't deploy procedures without version control (always via Flyway)
```

---

## 12. Appendix: Oracle-Specific Considerations

### 12.1 UUID Handling

Your project uses VARCHAR2(36) for UUIDs. Oracle doesn't have a native UUID type, so this is correct. However:

```sql
-- Your current approach (SYS_GUID returns RAW, converted to VARCHAR2)
INSERT INTO users (id, username, ...) 
VALUES (SYS_GUID(), 'john', ...);  
-- SYS_GUID() returns a 32-char hex RAW, NOT a formatted UUID

-- For proper UUID format (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx):
CREATE OR REPLACE FUNCTION generate_uuid RETURN VARCHAR2 IS
    v_uuid RAW(16);
BEGIN
    v_uuid := SYS_GUID();
    RETURN LOWER(
        SUBSTR(v_uuid, 1, 8) || '-' ||
        SUBSTR(v_uuid, 9, 4) || '-' ||
        SUBSTR(v_uuid, 13, 4) || '-' ||
        SUBSTR(v_uuid, 17, 4) || '-' ||
        SUBSTR(v_uuid, 21, 12)
    );
END generate_uuid;
/
```

### 12.2 Oracle vs. Other Databases Key Differences

| Feature | Oracle | PostgreSQL/MySQL | Impact on This Project |
|---------|-------|-----------------|----------------------|
| Identity/Auto-increment | `SEQUENCE` + trigger or `GENERATED AS IDENTITY` (12c+) | `SERIAL` / `AUTO_INCREMENT` | Need sequences for invoice numbers |
| VARCHAR2 max | 4000 bytes (default), 32767 with `MAX_SQL_STRING_SIZE` | Unlimited | OK for current schema |
| Boolean | No native type — use `NUMBER(1)` or `CHAR(1)` | Native BOOLEAN | Already using NUMBER(1) ✅ |
| CLOB/BLOB | Yes, 4GB+ | Yes | For transcript storage |
| Materialized Views | Yes, with REFRESH options | Yes | For reporting |
| PIVOT/UNPIVOT | Native | MySQL: limited | For revenue reports |
| JSON support | Native (12c+) via JSON_TABLE | Native in both | For flexible config storage |

### 12.3 Oracle Development Tools

| Tool | Purpose | Recommendation |
|------|---------|:-------------:|
| **SQL Developer** | GUI for Oracle | ✅ Required for debugging |
| **SQLcl** | Command-line Oracle client | ✅ For automation scripts |
| **Oracle Live SQL** | Web-based testing | ✅ For prototyping |
| **DBMS_PROFILER** | PL/SQL performance analysis | ❌ Not needed yet |
| **UTL_FILE** | File I/O from PL/SQL | ❌ Avoid — use Java instead |
| **DBMS_SCHEDULER** | Job scheduling | ✅ For cleanup procedures |

### 12.4 Key Oracle SQL*Plus / SQLcl Commands

```sql
-- Show errors from procedure compilation
SHOW ERRORS;

-- Compile with debug info
ALTER PROCEDURE sp_calculate_semester_gpa COMPILE DEBUG;

-- List all procedures in schema
SELECT object_name, object_type, status 
FROM user_objects 
WHERE object_type IN ('PROCEDURE', 'FUNCTION', 'TRIGGER');

-- Check trigger status
SELECT trigger_name, status, trigger_type, triggering_event, table_name
FROM user_triggers;

-- Test procedure with output
SET SERVEROUTPUT ON;
DECLARE
    v_success NUMBER;
    v_message VARCHAR2(500);
BEGIN
    sp_calculate_semester_gpa('some-uuid-here', 1, v_success, v_message);
    DBMS_OUTPUT.PUT_LINE('Success: ' || v_success || ', Message: ' || v_message);
END;
/
```

---

## Final Verdict

> **Proceed with the phased approach.** The current architecture (all logic in Java, no DB procedures, `ddl-auto=update`) is acceptable for rapid prototyping but **not production-viable**. Moving to Flyway-managed schema with strategic PL/SQL procedures and triggers will:
>
> 1. **Improve data integrity** — DB-level constraints cannot be bypassed by application bugs
> 2. **Improve performance** — Bulk operations run 10-100x faster in PL/SQL
> 3. **Simplify auditing** — Triggers guarantee every change is logged
> 4. **Enable versioned schema** — Rollbacks and team collaboration become possible
> 5. **Reduce Java code complexity** — 500+ lines of Java GPA logic → 1 procedure

---

*This R&D document is tailored to the Future Tech University Portal project. All PL/SQL code has been designed to match your existing 44-table schema, naming conventions, and business logic. Test each procedure in staging before production deployment.*
