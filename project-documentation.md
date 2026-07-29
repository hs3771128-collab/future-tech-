# Future Tech University Portal — Full Project Documentation

> **Version:** 0.0.1-SNAPSHOT  
> **Spring Boot:** 3.2.4 | **Java:** 17 | **Database:** Oracle XE 21c  
> **Build:** Maven | **Frontend:** Thymeleaf + Bootstrap 5 + Vanilla JS  

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [System Architecture](#2-system-architecture)
3. [Tech Stack & Dependencies](#3-tech-stack--dependencies)
4. [Application Configuration](#4-application-configuration)
5. [Module Directory Structure](#5-module-directory-structure)
6. [Database Schema — All Entities](#6-database-schema--all-entities)
   - 6.1 Academics Module
   - 6.2 Auth Module
   - 6.3 Lecturer Module
   - 6.4 LMS Module
   - 6.5 Student Module
   - 6.6 Finance Module
   - 6.7 Canteen Module
   - 6.8 Notification Module
7. [REST API Reference](#7-rest-api-reference)
   - 7.1 Auth API
   - 7.2 Academics API
   - 7.3 Student API
   - 7.4 Lecturer API
   - 7.5 LMS API
   - 7.6 Finance API
   - 7.7 Canteen API
   - 7.8 Notification API
   - 7.9 Admin API (Features & Promotion)
8. [View Controllers & Page Routing](#8-view-controllers--page-routing)
9. [Security Architecture](#9-security-architecture)
10. [Service Layer — Business Logic](#10-service-layer--business-logic)
11. [Frontend Architecture](#11-frontend-architecture)
12. [Data Initializers & Seed Data](#12-data-initializers--seed-data)
13. [Exception Handling](#13-exception-handling)
14. [Notifications System](#14-notifications-system)
15. [Application.properties Reference](#15-applicationproperties-reference)

---

## 1. Project Overview

**Future Tech University Portal** is a modular, domain-driven University Management System built with Spring Boot 3 and Oracle Database. It provides a comprehensive digital platform for managing all university operations including student enrollment, academic programs, learning management (LMS), fee management, canteen ordering, lecturer course management, notifications, and role-based access control.

### Key Features

| Feature | Description |
|---------|-------------|
| **Academic Programs** | CRUD for programs with admission type filtering, seat limits, fee configuration |
| **Enrollment Workflow** | 8-step enrollment flow: Initiate → Eligibility → Subject Selection → Invoice → Payment → Verification → Active |
| **Admission Types** | FRESH, LATERAL, ADP, TRANSFER, REGULAR with type-specific validation |
| **Transfer Credits** | Submit transcripts → Admin evaluation → Credits approved → Enrollment cap |
| **LMS (Learning Management)** | Lectures, Assignments, Quizzes, Exams (MID/FINAL), Attendance tracking, Grade calculation |
| **Grade Entry (Lecturer)** | Lecturers grade assignment submissions and exam descriptive answers |
| **Fee Management** | Invoices, payment submission with receipt upload, admin verification |
| **Canteen** | Menu management, student ordering, payment tracking |
| **Notifications** | In-app + Email notifications with preference management |
| **Role-Based Access** | ADMIN, STUDENT, LECTURER, FINANCE, CANTEEN_STAFF, STAFF with granular authorities |
| **Semester Registration** | Subsequent semester enrollment and subject registration |
| **Transcripts & Results** | GPA calculation, course results, semester-wise transcripts |

---

## 2. System Architecture

The application follows a **modular hexagonal (ports & adapters) architecture** within the `com.futuretech` package:

```
┌─────────────────────────────────────────────────────────────────┐
│                        Presentation Layer                        │
│  ┌─────────────────┐  ┌────────────────┐  ┌─────────────────┐  │
│  │ REST Controllers │  │ View Controllers│  │   WebSocket/    │  │
│  │  (/api/**)       │  │  (Thymeleaf)    │  │   SSE (future)  │  │
│  └────────┬────────┘  └───────┬─────────┘  └─────────────────┘  │
├───────────┴──────────────────┴──────────────────────────────────┤
│                       Application Layer                          │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │                   Service Classes                            │ │
│  │  AuthService │ AcademicsService │ StudentService             │ │
│  │  LecturerService │ LmsService │ FinanceService                │ │
│  │  CanteenService │ NotificationService │ EmailService          │ │
│  │  FeatureService │ AttendanceService │ TranscriptService       │ │
│  │  GradeCalculator                                               │ │
│  └────────────────────────┬────────────────────────────────────┘ │
├───────────────────────────┴──────────────────────────────────────┤
│                        Domain Layer                              │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │       Entities (JPA) │ Enums │ Domain Logic                  │ │
│  │  26+ entities across 8 modules with business methods         │ │
│  └────────────────────────┬────────────────────────────────────┘ │
├───────────────────────────┴──────────────────────────────────────┤
│                     Infrastructure Layer                         │
│  ┌────────────────┐  ┌──────────────┐  ┌──────────────────────┐ │
│  │  JPA Repos     │  │  Security    │  │  Config & Init       │ │
│  │  (Spring Data)  │  │  (JWT/Form) │  │  DataInitializers    │ │
│  └────────────────┘  └──────────────┘  └──────────────────────┘ │
├──────────────────────────────────────────────────────────────────┤
│                         Data Layer                                │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │         Oracle XE 21c (via ojdbc11)                         │ │
│  │         Schema: C##PORTAL_USER                               │ │
│  │         DDL: spring.jpa.hibernate.ddl-auto=update            │ │
│  └─────────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────┘
```

### Module Dependency Graph

```
  auth (no dependencies)
    │
    ├── student (depends on auth)
    ├── lecturer (depends on auth)
    │
    ├── academics ──┬── student
    │               ├── finance
    │               ├── lms
    │               └── notification
    │
    ├── lms ──┬── academics
    │         ├── student
    │         └── lecturer
    │
    ├── finance ──┬── academics
    │              └── student
    │
    ├── canteen ──┬── student
    │             └── auth
    │
    └── notification ──┬── auth
                       └── (standalone event system)

  shared (cross-cutting: config, security, exceptions, utils)
```

---

## 3. Tech Stack & Dependencies

### Build Configuration (pom.xml)

| Property | Value |
|----------|-------|
| GroupId | `com.future-tech` |
| ArtifactId | `university-portal` |
| Java Version | 17 |
| Spring Boot | 3.2.4 |

### Key Dependencies

| Dependency | Version | Purpose |
|---|---|---|
| `spring-boot-starter-web` | 3.2.4 | REST controllers, embedded Tomcat |
| `spring-boot-starter-validation` | 3.2.4 | Bean Validation (Jakarta) |
| `spring-boot-starter-aop` | 3.2.4 | Aspect-Oriented Programming |
| `spring-boot-starter-security` | 3.2.4 | Auth, RBAC, form login |
| `spring-boot-starter-data-jpa` | 3.2.4 | JPA/Hibernate ORM |
| `spring-boot-starter-mail` | 3.2.4 | SMTP email sending |
| `spring-boot-starter-thymeleaf` | 3.2.4 | Server-side HTML templates |
| `thymeleaf-extras-springsecurity6` | 3.1.2 | Security in templates |
| `ojdbc11` | 23.3.0.23.09 | Oracle JDBC driver |
| `jjwt-api / impl / jackson` | 0.12.5 | JWT token generation |
| `lombok` | 1.18.30 | Boilerplate reduction |
| `modelmapper` | 3.2.0 | Entity↔DTO mapping |
| `springdoc-openapi-starter-webmvc-ui` | 2.3.0 | Swagger/OpenAPI docs |

---

## 4. Application Configuration

Full `src/main/resources/application.properties`:

```properties
spring.application.name=FutureTechUniversityPortal
server.port=8080

# Oracle Connection
spring.datasource.url=jdbc:oracle:thin:@//localhost:1521/xe
spring.datasource.username=C##PORTAL_USER
spring.datasource.password=enroll123
spring.datasource.driver-class-name=oracle.jdbc.OracleDriver

# Hikari Connection Pool
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
spring.datasource.hikari.max-lifetime=1800000

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.database-platform=org.hibernate.dialect.OracleDialect
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect.oracle.use_native_boolean=false
spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl

# Thymeleaf
spring.thymeleaf.prefix=classpath:/templates/
spring.thymeleaf.suffix=.html
spring.thymeleaf.cache=false

# Logging
logging.level.com.futuretech=DEBUG
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
logging.file.name=logs/future-tech.log

# File Upload
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=5MB
upload.path=uploads/receipts

# Mail
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${SMTP_USERNAME:hs3771128@gmail.com}
spring.mail.password=${SMTP_PASSWORD:fnmi kpyp ufqg jpkg}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# Session
server.servlet.session.timeout=30m
```

### Key Configuration Notes

- **Oracle Native BOOLEAN disabled:** `hibernate.dialect.oracle.use_native_boolean=false` — forces `NUMBER(1)` instead of Oracle 23c native BOOLEAN, ensuring compatibility with Oracle XE 21c.
- **Physical Naming Strategy:** `PhysicalNamingStrategyStandardImpl` — preserves Java camelCase names as-is (no underscore conversion).
- **DDL Auto:** `update` — Hibernate auto-creates/updates tables on startup.
- **Session:** Form-based login with 30-minute timeout, max 2 concurrent sessions.

---

## 5. Module Directory Structure

All source paths relative to `src/main/java/com/futuretech/` (140 Java files total):

```
com/futuretech/
├── FutureTechApplication.java
│
├── academics/          # Academic programs, enrollments, subjects, features, transfer credits
│   ├── api/controller/   AcademicsController.java
│   ├── api/dto/          (11 DTOs)
│   ├── application/      AcademicsService.java, FeatureService.java
│   ├── domain/           4 entities + 2 enums
│   └── infrastructure/   5 repositories
│
├── auth/               # Authentication, users, roles, JWT
│   ├── api/controller/   AuthController.java
│   ├── api/dto/          (6 DTOs)
│   ├── application/      AuthService.java
│   ├── domain/           User.java, Role.java
│   └── infrastructure/   UserRepository, RoleRepository
│
├── student/            # Student profiles, settings
│   ├── api/             StudentController, StudentSettingsController, StudentViewController
│   ├── api/dto/         (7 DTOs)
│   ├── application/     StudentService.java
│   ├── domain/          Student.java
│   └── infrastructure/  StudentRepository
│
├── lecturer/           # Lecturer management, course assignments
│   ├── api/             LecturerController.java, LecturerViewController.java
│   ├── api/dto/         (4 DTOs)
│   ├── application/     LecturerService.java
│   ├── domain/          Lecturer.java, CourseAssignment.java
│   └── infrastructure/  LecturerRepository, CourseAssignmentRepository
│
├── lms/                # Learning Management System
│   ├── api/             LmsRestController, LmsViewController, AttendanceRestController
│   ├── api/dto/         2 DTOs
│   ├── application/     LmsService, AttendanceService, GradeCalculator, TranscriptService
│   ├── domain/          13 entities
│   └── infrastructure/  13 repositories
│
├── finance/            # Fee management, invoices
│   ├── api/             FinanceController, FinanceViewController
│   ├── api/dto/         (5 DTOs)
│   ├── application/     FinanceService.java
│   ├── domain/          Fee.java, FeeInvoice.java
│   └── infrastructure/  FeeInvoiceRepository
│
├── canteen/            # Canteen menu & orders
│   ├── api/             CanteenController, CanteenViewController
│   ├── api/dto/         (6 DTOs)
│   ├── application/     CanteenService.java
│   ├── domain/          MenuItem.java, Order.java
│   └── infrastructure/  MenuItemRepository, OrderRepository
│
├── notification/       # Notifications & email
│   ├── api/             NotificationController
│   ├── api/dto/         2 DTOs
│   ├── application/     NotificationService, EmailService
│   ├── application/event/  NotificationEvent, NotificationEventListener
│   ├── domain/          Notification, NotificationPreference, 2 enums
│   └── infrastructure/  NotificationRepository, NotificationPreferenceRepository
│
├── shared/             # Cross-cutting
│   ├── api/             ApiResponse.java
│   ├── api/controller/  AdminViewController, AdminFeatureRestController, 
│   │                    AdminPromoteRestController, LoginViewController, ViewController
│   ├── config/          AcademicsDataInitializer, CanteenDataInitializer,
│   │                    NotificationPreferenceInitializer, RoleAndUserInitializer
│   ├── exceptions/      RestExceptionHandler.java
│   ├── infrastructure/  SecurityConfig, WebMvcConfig, GlobalNotificationAdvice
│   └── utils/           SecurityUtils, StudentOwnershipChecker
│
└── uploads/            # File upload controller
    └── UploadController.java
```

---

## 6. Database Schema — All Entities

### 6.1 Academics Module

#### `academic_programs`

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| id | VARCHAR(36) | PK | UUID |
| program_code | VARCHAR(255) | NOT NULL, UNIQUE | e.g., "BSCS", "BBA" |
| program_name | VARCHAR(255) | NOT NULL | |
| description | CLOB | | |
| total_credits | INT | NOT NULL | |
| program_fee | NUMBER(10,2) | NOT NULL | Total program fee |
| duration_years | INT | NOT NULL | |
| active | NUMBER(1) | NOT NULL | Boolean |
| minimum_marks | NUMBER(5,2) | | Eligibility threshold |
| max_seats | INT | | Default 100 |
| credits_per_semester | INT | | Default 21 |
| min_credits_per_semester | INT | | Default 12 |
| enrollment_start_date | DATE | | |
| enrollment_end_date | DATE | | |
| late_enrollment_fee | NUMBER(10,2) | | |
| semester_fee | NUMBER(10,2) | | Per-semester fee |
| total_semesters | INT | | |

#### `program_admission_types` (child table via @ElementCollection)

| Column | Type | Notes |
|--------|------|-------|
| program_id | VARCHAR(36) | FK → academic_programs.id |
| admission_type | VARCHAR(50) | FRESH, LATERAL, ADP, TRANSFER, REGULAR |

#### `subjects`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| program_id | VARCHAR(36) | FK → academic_programs.id |
| subject_code | VARCHAR(255) | NOT NULL, UNIQUE (with program_id) |
| subject_name | VARCHAR(255) | NOT NULL |
| credit_hours | INT | NOT NULL |
| semester_number | INT | NOT NULL |
| active | NUMBER(1) | NOT NULL |

#### `enrollments`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| program_id | VARCHAR(36) | NOT NULL |
| entry_semester | INT | NOT NULL |
| semester_number | INT | |
| status | VARCHAR(50) | NOT NULL → INITIATED → ELIGIBILITY_VERIFIED → SUBJECTS_CONFIRMED → INVOICE_GENERATED → PAYMENT_SUBMITTED → PAYMENT_VERIFIED → ACTIVE / REJECTED |
| admission_type | VARCHAR(50) | NOT NULL |
| payment_status | VARCHAR(50) | NOT NULL, default "PENDING" |
| fee_amount | NUMBER(10,2) | |
| paid_amount | NUMBER(10,2) | |
| invoice_number | VARCHAR(255) | |
| payment_reference | VARCHAR(255) | |
| payment_date | DATE | |
| payment_method | VARCHAR(255) | |
| transaction_id | VARCHAR(255) | |
| receipt_url | VARCHAR(255) | |
| current_step | INT | NOT NULL, default 1 |
| created_at | TIMESTAMP | NOT NULL |
| eligibility_checked_at | TIMESTAMP | |
| subjects_confirmed_at | TIMESTAMP | |
| invoice_generated_at | TIMESTAMP | |
| payment_submitted_at | TIMESTAMP | |
| payment_verified_at | TIMESTAMP | |
| verified_by | VARCHAR(36) | |
| activated_at | TIMESTAMP | |
| rejection_reason | VARCHAR(500) | |
| admin_remarks | VARCHAR(500) | |

#### `enrollment_subjects` (join table)

| Column | Type |
|--------|------|
| enrollment_id | VARCHAR(36) |
| subject_id | VARCHAR(36) |

#### `transfer_credit_evaluations`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| enrollment_id | VARCHAR(36) | |
| prior_institution | VARCHAR(255) | NOT NULL |
| total_credits_claimed | INT | NOT NULL |
| credits_approved | INT | Default 0 |
| transcript_file_url | VARCHAR(255) | |
| status | VARCHAR(255) | PENDING / APPROVED / REJECTED |
| evaluated_by | VARCHAR(36) | |
| evaluated_at | TIMESTAMP | |
| remarks | VARCHAR(500) | |
| created_at | TIMESTAMP | NOT NULL |

#### `university_features`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| title | VARCHAR(255) | NOT NULL |
| description | CLOB | |
| icon | VARCHAR(255) | NOT NULL (Font Awesome class) |
| sort_order | INT | Default 0 |
| active | NUMBER(1) | NOT NULL |

---

### 6.2 Auth Module

#### `users`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| username | VARCHAR(255) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL (BCrypt) |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| enabled | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

#### `roles`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| name | VARCHAR(50) | UNIQUE, NOT NULL |

#### `user_roles` (join table)

| Column | Type |
|--------|------|
| user_id | VARCHAR(36) |
| role_id | VARCHAR(36) |

**Predefined Roles:** STUDENT, ADMIN, FINANCE, CANTEEN_STAFF, STAFF, LECTURER

---

### 6.3 Lecturer Module

#### `lecturers`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| user_id | VARCHAR(36) | UNIQUE, NOT NULL |
| name | VARCHAR(255) | NOT NULL |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| department | VARCHAR(255) | NOT NULL |
| designation | VARCHAR(255) | NOT NULL |
| phone | VARCHAR(255) | |
| active | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

#### `course_assignments`

| Column | Type | Constraints |
|--------|------|-------------|
| id | VARCHAR(36) | PK |
| lecturer_id | VARCHAR(36) | FK → lecturers.id, NOT NULL |
| subject_id | VARCHAR(36) | NOT NULL |
| semester_code | VARCHAR(255) | NOT NULL |
| active | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

UNIQUE: (lecturer_id, subject_id, semester_code)

---

### 6.4 LMS Module

#### `lectures`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| course_assignment_id | VARCHAR(36) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| description | CLOB | |
| video_url | VARCHAR(255) | |
| attachment_url | VARCHAR(255) | |
| week_number | INT | NOT NULL |
| lecture_order | INT | NOT NULL |
| active | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

#### `assignments`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| course_assignment_id | VARCHAR(36) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| description | CLOB | |
| attachment_url | VARCHAR(255) | |
| max_marks | NUMBER(5,2) | NOT NULL |
| due_date | TIMESTAMP | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

#### `assignment_submissions`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| assignment_id | VARCHAR(36) | NOT NULL |
| student_id | VARCHAR(36) | NOT NULL |
| submission_url | VARCHAR(255) | NOT NULL |
| student_comments | VARCHAR(1000) | |
| submitted_at | TIMESTAMP | NOT NULL |
| marks_obtained | NUMBER(5,2) | |
| lecturer_feedback | VARCHAR(1000) | |
| status | VARCHAR(255) | SUBMITTED / GRADED / REJECTED |
| graded_at | TIMESTAMP | |

UNIQUE: (student_id, assignment_id)

#### `quizzes`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| course_assignment_id | VARCHAR(36) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| description | VARCHAR(255) | |
| time_limit_minutes | INT | NOT NULL |
| max_marks | NUMBER(5,2) | NOT NULL |
| active | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |

#### `quiz_questions`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| quiz_id | VARCHAR(36) | NOT NULL |
| question_text | CLOB | NOT NULL |
| question_type | VARCHAR(255) | MCQ / DESCRIPTIVE |
| option_a / option_b / option_c / option_d | VARCHAR(255) | |
| correct_option | VARCHAR(10) | |
| marks | NUMBER(4,2) | Default 10 |

#### `quiz_attempts`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| quiz_id | VARCHAR(36) | NOT NULL |
| student_id | VARCHAR(36) | NOT NULL |
| score | NUMBER(5,2) | |
| started_at | TIMESTAMP | NOT NULL |
| submitted_at | TIMESTAMP | |
| status | VARCHAR(255) | STARTED / SUBMITTED / EVALUATED |

UNIQUE: (student_id, quiz_id)

#### `quiz_answers`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| quiz_attempt_id | VARCHAR(36) | NOT NULL |
| question_id | VARCHAR(36) | NOT NULL |
| selected_option | VARCHAR(10) | |
| is_correct | NUMBER(1) | NOT NULL |
| marks_obtained | NUMBER(4,2) | NOT NULL |

UNIQUE: (quiz_attempt_id, question_id)

#### `exams`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| course_assignment_id | VARCHAR(36) | NOT NULL |
| exam_type | VARCHAR(255) | NOT NULL (MID / FINAL) |
| title | VARCHAR(255) | NOT NULL |
| description | VARCHAR(255) | |
| time_limit_minutes | INT | NOT NULL |
| max_marks | NUMBER(5,2) | NOT NULL |
| active | NUMBER(1) | NOT NULL |
| exam_date | DATE | |
| start_time | TIME | |
| location | VARCHAR(200) | |
| created_at | TIMESTAMP | NOT NULL |

UNIQUE: (course_assignment_id, exam_type)

#### `exam_questions`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| exam_id | VARCHAR(36) | NOT NULL |
| question_text | CLOB | NOT NULL |
| question_type | VARCHAR(255) | MCQ / DESCRIPTIVE |
| option_a / option_b / option_c / option_d | VARCHAR(255) | |
| correct_option | VARCHAR(10) | |
| marks | NUMBER(4,2) | Default 10 |

#### `exam_attempts`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| exam_id | VARCHAR(36) | NOT NULL |
| student_id | VARCHAR(36) | NOT NULL |
| score | NUMBER(5,2) | |
| started_at | TIMESTAMP | NOT NULL |
| submitted_at | TIMESTAMP | |
| status | VARCHAR(255) | STARTED / SUBMITTED / EVALUATED |
| graded_by | VARCHAR(36) | |
| graded_at | TIMESTAMP | |

UNIQUE: (student_id, exam_id)

#### `exam_answers`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| exam_attempt_id | VARCHAR(36) | NOT NULL |
| question_id | VARCHAR(36) | NOT NULL |
| selected_option | VARCHAR(10) | A/B/C/D for MCQ |
| descriptive_answer | CLOB | For descriptive questions |
| marks_obtained | NUMBER(4,2) | |
| graded | NUMBER(1) | NOT NULL |

UNIQUE: (exam_attempt_id, question_id)

#### `attendance`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| lecture_id | VARCHAR(36) | NOT NULL |
| student_id | VARCHAR(36) | NOT NULL |
| status | VARCHAR(20) | NOT NULL |
| marked_by | VARCHAR(36) | |
| marked_at | TIMESTAMP | NOT NULL |
| notes | VARCHAR(500) | |

UNIQUE: (lecture_id, student_id)

#### `course_results`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| subject_id | VARCHAR(36) | NOT NULL |
| enrollment_id | VARCHAR(36) | NOT NULL |
| semester_number | INT | NOT NULL |
| quiz_marks | NUMBER(5,2) | |
| assignment_marks | NUMBER(5,2) | |
| mid_marks | NUMBER(5,2) | |
| final_marks | NUMBER(5,2) | |
| total_marks | NUMBER(5,2) | |
| max_marks | NUMBER(5,2) | |
| percentage | NUMBER(5,2) | |
| letter_grade | VARCHAR(3) | |
| gpa_points | NUMBER(3,2) | |
| credit_hours | INT | NOT NULL |
| status | VARCHAR(10) | NOT NULL (PASSED / FAILED) |

UNIQUE: (student_id, subject_id, enrollment_id)

#### `semester_gpa`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| enrollment_id | VARCHAR(36) | NOT NULL |
| semester_number | INT | NOT NULL |
| total_credit_hours | INT | NOT NULL |
| earned_credit_hours | INT | NOT NULL |
| total_grade_points | NUMBER(5,2) | NOT NULL |
| gpa | NUMBER(3,2) | NOT NULL |
| cgpa | NUMBER(3,2) | NOT NULL |
| total_earned_credits | INT | NOT NULL |
| status | VARCHAR(20) | NOT NULL |

UNIQUE: (student_id, semester_number, enrollment_id)

---

### 6.5 Student Module

#### `students`

| Column | Type | Notes |
|--------|------|-------|
| id | VARCHAR(36) | PK |
| user_id | VARCHAR(36) | UNIQUE, NOT NULL |
| name | VARCHAR(255) | NOT NULL |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| phone | VARCHAR(255) | |
| date_of_birth | DATE | |
| gender | VARCHAR(50) | |
| address | VARCHAR(500) | |
| city | VARCHAR(255) | |
| province | VARCHAR(255) | |
| nationality | VARCHAR(255) | |
| cnic | VARCHAR(50) | |
| father_name | VARCHAR(255) | |
| father_cnic | VARCHAR(50) | |
| father_phone | VARCHAR(50) | |
| mother_name | VARCHAR(255) | |
| guardian_name | VARCHAR(255) | |
| guardian_phone | VARCHAR(50) | |
| emergency_contact | VARCHAR(100) | |
| roll_number | VARCHAR(50) | UNIQUE |
| admission_date | DATE | |
| entry_semester | INT | |
| current_semester | INT | |
| admitted_program_id | VARCHAR(36) | |
| prior_institution | VARCHAR(255) | For TRANSFER |
| prior_qualification | VARCHAR(255) | For LATERAL/ADP |
| intermediate_marks | NUMBER(5,2) | |
| transfer_credits | INT | |
| profile_picture_url | VARCHAR(500) | |
| active | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | |

---

### 6.6 Finance Module

#### `fees`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| program_id | VARCHAR(36) | NOT NULL |
| fee_type | VARCHAR(50) | NOT NULL (ADMISSION, SEMESTER, LAB, LIBRARY) |
| amount | NUMBER(10,2) | NOT NULL |
| description | VARCHAR(200) | |
| active | NUMBER(1) | NOT NULL |
| academic_year | INT | NOT NULL |
| semester_number | INT | |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | |

#### `fee_invoices`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| enrollment_id | VARCHAR(36) | |
| invoice_number | VARCHAR(255) | UNIQUE, NOT NULL |
| description | VARCHAR(255) | |
| total_amount | NUMBER(10,2) | NOT NULL |
| paid_amount | NUMBER(10,2) | |
| payment_status | VARCHAR(255) | NOT NULL |
| due_date | DATE | NOT NULL |
| payment_date | DATE | |
| payment_reference | VARCHAR(255) | |
| created_at | TIMESTAMP | NOT NULL |
| semester_number | INT | |
| payment_method | VARCHAR(255) | |
| transaction_id | VARCHAR(255) | |
| receipt_url | VARCHAR(500) | |
| payment_submitted_at | TIMESTAMP | |

---

### 6.7 Canteen Module

#### `menu_items`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| name | VARCHAR(255) | NOT NULL |
| description | VARCHAR(255) | |
| price | NUMBER(10,2) | NOT NULL |
| category | VARCHAR(255) | NOT NULL |
| available | NUMBER(1) | NOT NULL |
| image_url | VARCHAR(255) | |

#### `canteen_orders`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| student_id | VARCHAR(36) | NOT NULL |
| order_type | VARCHAR(255) | NOT NULL |
| payment_mode | VARCHAR(255) | NOT NULL |
| delivery_address | VARCHAR(255) | |
| total_amount | NUMBER(10,2) | NOT NULL |
| status | VARCHAR(255) | NOT NULL (PENDING) |
| order_reference | VARCHAR(30) | UNIQUE |
| payment_reference | VARCHAR(255) | |
| receipt_url | VARCHAR(255) | |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | |

#### `order_items` (join table)

| Column | Type |
|--------|------|
| order_id | VARCHAR(36) |
| menu_item_id | VARCHAR(36) |

---

### 6.8 Notification Module

#### `notifications`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| user_id | VARCHAR(36) | NOT NULL |
| title | VARCHAR(255) | NOT NULL |
| message | CLOB | NOT NULL |
| type | VARCHAR(50) | NOT NULL |
| reference_type | VARCHAR(50) | |
| reference_id | VARCHAR(36) | |
| link | VARCHAR(500) | |
| is_read | NUMBER(1) | NOT NULL |
| created_at | TIMESTAMP | NOT NULL |
| read_at | TIMESTAMP | |

#### `notification_preferences`

| Column | Type |
|--------|------|
| id | VARCHAR(36) | PK |
| user_id | VARCHAR(36) | UNIQUE, NOT NULL |
| email_enabled | NUMBER(1) | NOT NULL |
| in_app_enabled | NUMBER(1) | NOT NULL |
| notify_enrollment | NUMBER(1) | NOT NULL |
| notify_payment | NUMBER(1) | NOT NULL |
| notify_grades | NUMBER(1) | NOT NULL |
| notify_canteen | NUMBER(1) | NOT NULL |
| notify_general | NUMBER(1) | NOT NULL |

---

## 7. REST API Reference

### 7.1 Auth API — `AuthController` (`/api/auth`)

| Method | Path | Auth | Request | Response | Description |
|--------|------|------|---------|----------|-------------|
| POST | `/api/auth/register` | Public | `RegisterRequest` | `ApiResponse<UserDTO>` | Register new user |
| POST | `/api/auth/login` | Public | `LoginRequest` | `ApiResponse<LoginResponse>` | Login with JWT |
| GET | `/api/auth/session-check` | Authenticated | - | `ApiResponse<Map>` | Check session validity |
| GET | `/api/auth/users` | `user:read` | - | `ApiResponse<List<UserDTO>>` | List all users |
| GET | `/api/auth/users/{id}` | `user:read` | - | `ApiResponse<UserDTO>` | Get user by ID |
| PUT | `/api/auth/users/{id}` | `user:write` | `UserUpdateRequest` | `ApiResponse<UserDTO>` | Update user |
| DELETE | `/api/auth/users/{id}` | `user:write` | - | `ApiResponse<Void>` | Delete user |
| GET | `/api/auth/roles` | `user:read` | - | `ApiResponse<List<RoleDTO>>` | List all roles |
| POST | `/api/auth/users/{id}/roles` | `user:write` | Role list | `ApiResponse<UserDTO>` | Assign roles |
| DELETE | `/api/auth/users/{id}/roles/{roleId}` | `user:write` | - | `ApiResponse<UserDTO>` | Remove role |

### 7.2 Academics API — `AcademicsController` (`/api/academics`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/academics/programs` | `academics:write` | Create program |
| GET | `/api/academics/programs` | `academics:read` | List all programs (with enrolled counts) |
| GET | `/api/academics/programs/active` | `academics:read` | Active programs (optional `?admissionType=FRESH`) |
| GET | `/api/academics/programs/{id}` | `academics:read` | Get program by ID |
| PUT | `/api/academics/programs/{id}` | `academics:write` | Update program |
| DELETE | `/api/academics/programs/{id}` | `academics:write` | Delete program |
| POST | `/api/academics/subjects` | `academics:write` | Create subject |
| GET | `/api/academics/subjects` | `academics:read` | List all subjects |
| GET | `/api/academics/subjects/{id}` | `academics:read` | Get subject |
| GET | `/api/academics/subjects/semester/{sem}` | `academics:read` | Subjects by semester |
| GET | `/api/academics/subjects/program/{pid}` | `academics:read` | Subjects by program |
| GET | `/api/academics/subjects/program/{pid}/semester/{sem}` | `academics:read` | Subjects by program+semester |
| PUT | `/api/academics/subjects/{id}` | `academics:write` | Update subject |
| DELETE | `/api/academics/subjects/{id}` | `academics:write` | Delete subject |
| POST | `/api/academics/enrollments/initiate` | `enrollment:write` | Step 1: Initiate enrollment |
| POST | `/api/academics/enrollments/select-subjects` | `enrollment:write` | Step 2: Select subjects |
| POST | `/api/academics/enrollments/{id}/invoice` | `enrollment:approve` | Step 3: Generate invoice |
| POST | `/api/academics/enrollments/{id}/payment` | `enrollment:write` | Step 4: Submit payment |
| PATCH | `/api/academics/enrollments/{id}/status` | `enrollment:approve` | Update enrollment status |
| GET | `/api/academics/enrollments/{id}` | `enrollment:read` | Get enrollment |
| GET | `/api/academics/enrollments/student/{sid}` | `enrollment:read` | Student's enrollments |
| GET | `/api/academics/enrollments/status/{status}` | `enrollment:approve` | By status |
| POST | `/api/academics/enrollments/complete` | `enrollment:write` | Complete enrollment (single-call) |
| POST | `/api/academics/enrollments/{id}/submit-payment` | `enrollment:write` | Submit payment proof |
| POST | `/api/academics/enrollments/{id}/verify-payment` | `enrollment:approve` | Admin verify payment |
| GET | `/api/academics/enrollments/pending-verification` | `enrollment:approve` | Pending verifications |
| GET | `/api/academics/enrollments/pending-payment` | `enrollment:approve` | Pending payments |
| POST | `/api/academics/enrollments/{id}/payment-proof` | `enrollment:approve` | Simulate payment proof |
| GET | `/api/academics/enrollments/{id}/details` | `enrollment:read` | Enrollment details |
| GET | `/api/academics/next-semester/subjects` | `profile:read` | Next sem subjects |
| GET | `/api/academics/next-semester/pending-enrollment` | `profile:read` | Pending sem enrollment |
| POST | `/api/academics/next-semester/register` | `enrollment:write` | Register next semester |
| POST | `/api/academics/transfer-credits` | `enrollment:write` | Submit transfer credits |
| GET | `/api/academics/transfer-credits/student/{sid}` | `enrollment:read` | Student's evaluations |
| GET | `/api/academics/transfer-credits/pending` | `enrollment:approve` | Pending evaluations |
| GET | `/api/academics/transfer-credits/{id}` | `enrollment:read` | Get evaluation |
| POST | `/api/academics/transfer-credits/{id}/approve` | `enrollment:approve` | Approve evaluation |
| POST | `/api/academics/transfer-credits/{id}/reject` | `enrollment:approve` | Reject evaluation |

### 7.3 Student API — `StudentController` (`/api/students`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/students` | `student:write` | Create student profile |
| GET | `/api/students` | `student:read` | List all students |
| GET | `/api/students/{id}` | `student:read` | Get student by ID |
| GET | `/api/students/by-user/{userId}` | `student:read` | Get student by user ID |
| GET | `/api/students/profile` | `profile:read` | Current user's profile |
| PUT | `/api/students/{id}` | `student:write` | Update student |
| DELETE | `/api/students/{id}` | `student:write` | Delete student |
| GET | `/api/students/roll/{rollNumber}` | `student:read` | By roll number |
| GET | `/api/students/active` | `student:read` | Active students |
| POST | `/api/students/{id}/credits` | `student:write` | Update credits |
| POST | `/api/students/{id}/gpa` | `student:write` | Update GPA |
| POST | `/api/students/{id}/semester` | `student:write` | Advance semester |
| GET | `/api/students/{id}/enrollments` | `enrollment:read` | Student's enrollments |

### 7.4 Lecturer API — `LecturerController` (`/api/lecturers`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/lecturers` | `student:write` | Register lecturer |
| GET | `/api/lecturers` | `lecturer:read` | List all lecturers |
| GET | `/api/lecturers/{id}` | `lecturer:read` | Get lecturer |
| GET | `/api/lecturers/by-user/{userId}` | `lecturer:read` | By user ID |
| PUT | `/api/lecturers/{id}` | `lecturer:write` | Update lecturer |
| DELETE | `/api/lecturers/{id}` | `lecturer:write` | Delete lecturer |
| GET | `/api/lecturers/active` | `lecturer:read` | Active lecturers |
| POST | `/api/lecturers/assign` | `lecturer:write` | Assign course to lecturer |
| GET | `/api/lecturers/{id}/courses` | `lecturer:read` | Lecturer's courses |
| GET | `/api/lecturers/courses/{caId}/students` | `lecturer:read` | Students in course |
| GET | `/api/lecturers/courses/{caId}/assignments` | `lecturer:read` | Course assignments |
| GET | `/api/lecturers/courses/{caId}/exams` | `lecturer:read` | Course exams |
| POST | `/api/lecturers/assignments/{id}/grade` | `lecturer:write` | Grade submission |
| POST | `/api/lecturers/exams/{attemptId}/grade` | `lecturer:write` | Grade exam answer |

### 7.5 LMS API — `LmsRestController` (`/api/lms`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/lms/lectures/{caId}` | Authenticated | Lectures for course |
| GET | `/api/lms/assignments/{caId}` | Authenticated | Assignments for course |
| GET | `/api/lms/assignments/{aid}/submission` | Authenticated | Student's submission |
| POST | `/api/lms/assignments/{aid}/submit` | Authenticated | Submit assignment |
| GET | `/api/lms/quizzes/{caId}` | Authenticated | Quizzes for course |
| POST | `/api/lms/quizzes/{qid}/start` | Authenticated | Start quiz |
| POST | `/api/lms/quizzes/{qid}/answer` | Authenticated | Answer quiz question |
| POST | `/api/lms/quizzes/{qid}/finish` | Authenticated | Finish quiz |
| GET | `/api/lms/quizzes/{qid}/result` | Authenticated | Quiz result |
| GET | `/api/lms/exams/{caId}` | Authenticated | Exams for course |
| POST | `/api/lms/exams/{eid}/start` | Authenticated | Start exam |
| POST | `/api/lms/exams/{eid}/answer` | Authenticated | Answer exam question |
| POST | `/api/lms/exams/{eid}/finish` | Authenticated | Finish exam |
| GET | `/api/lms/exams/{eid}/result` | Authenticated | Exam result |
| GET | `/api/lms/results/{enrollmentId}` | Authenticated | Course results |
| GET | `/api/lms/transcript/{enrollmentId}` | Authenticated | Full transcript |

#### Attendance REST API — `AttendanceRestController` (`/api/attendance`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/attendance/mark` | `lecturer:write` | Mark attendance |
| GET | `/api/attendance/lecture/{lectureId}` | `lecturer:read` | Get lecture attendance |
| GET | `/api/attendance/student/{studentId}/course/{caId}` | Authenticated | Student's attendance for course |

### 7.6 Finance API — `FinanceController` (`/api/finance`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/finance/fees` | `finance:write` | Create fee structure |
| GET | `/api/finance/fees` | `finance:read` | List fees |
| GET | `/api/finance/fees/{id}` | `finance:read` | Get fee |
| PUT | `/api/finance/fees/{id}` | `finance:write` | Update fee |
| DELETE | `/api/finance/fees/{id}` | `finance:manage` | Delete fee |
| POST | `/api/finance/invoices` | `finance:write` | Create invoice |
| GET | `/api/finance/invoices` | `finance:read` | List invoices |
| GET | `/api/finance/invoices/{id}` | `finance:read` | Get invoice |
| GET | `/api/finance/invoices/student/{sid}` | `finance:read` | Student invoices |
| GET | `/api/finance/invoices/pending` | `finance:read` | Pending invoices |
| PUT | `/api/finance/invoices/{id}` | `finance:write` | Update invoice |
| GET | `/api/finance/invoices/{id}/payment` | `finance:manage` | Get payment details |
| POST | `/api/finance/invoices/{id}/verify` | `finance:manage` | Verify payment |
| GET | `/api/finance/students/{sid}/fees` | `finance:read` | Student fee summary |

### 7.7 Canteen API — `CanteenController` (`/api/canteen`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/canteen/menu` | `canteen:write` | Add menu item |
| GET | `/api/canteen/menu` | `canteen:read` | List menu (optional ?category=) |
| GET | `/api/canteen/menu/{id}` | `canteen:read` | Get menu item |
| PUT | `/api/canteen/menu/{id}` | `canteen:write` | Update menu item |
| DELETE | `/api/canteen/menu/{id}` | `canteen:manage` | Delete menu item |
| POST | `/api/canteen/orders` | `canteen:write` | Place order |
| GET | `/api/canteen/orders` | `canteen:read` | List orders (role-based) |
| GET | `/api/canteen/orders/{id}` | `canteen:read` | Get order |
| PUT | `/api/canteen/orders/{id}/status` | `canteen:manage` | Update order status |
| POST | `/api/canteen/orders/{id}/payment` | `canteen:write` | Submit payment |
| GET | `/api/canteen/orders/pending-payment` | `canteen:manage` | Pending payments |

### 7.8 Notification API — `NotificationController` (`/api/notifications`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/notifications` | `notification:read` | User's notifications |
| GET | `/api/notifications/unread-count` | `notification:read` | Unread count |
| PUT | `/api/notifications/{id}/read` | `notification:write` | Mark as read |
| PUT | `/api/notifications/read-all` | `notification:write` | Mark all as read |
| GET | `/api/notifications/preferences` | `notification:read` | Get preferences |
| PUT | `/api/notifications/preferences` | `notification:write` | Update preferences |

### 7.9 Admin API

#### Features — `AdminFeatureRestController` (`/api/admin/features`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/admin/features` | `academics:read` | List all features |
| POST | `/api/admin/features` | `academics:write` | Create feature |
| PUT | `/api/admin/features/{id}` | `academics:write` | Update feature |
| DELETE | `/api/admin/features/{id}` | `academics:write` | Delete feature |

#### Promotion — `AdminPromoteRestController` (`/api/admin/promote`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/admin/promote/candidates?page=&size=` | `student:write` | Students eligible for promotion |
| POST | `/api/admin/promote` | `student:write` | Promote student to next semester |
| POST | `/api/admin/promote/bulk` | `student:write` | Bulk promote students |

---

## 8. View Controllers & Page Routing

### `LoginViewController` — Public Pages

| Route | Template | Description |
|-------|----------|-------------|
| `/login` | `auth/login.html` | Login page with floating particles |
| `/signup` | `auth/signup.html` | Registration page with floating particles |

### `ViewController` — Public & Landing

| Route | Template | Auth | Description |
|-------|----------|------|-------------|
| `/` | `index.html` | Public | Landing page (redirects if auth'd) |
| `/index` | `index.html` | Authenticated | Redirect from login |

### `AdminViewController` — Admin Panel (`/admin/**`)

| Route | Template | Description |
|-------|----------|-------------|
| `/admin/dashboard` | `admin/dashboard.html` | Admin overview with KPI cards |
| `/admin/programs` | `admin/programs.html` | CRUD academic programs |
| `/admin/subjects` | `admin/subjects.html` | CRUD subjects |
| `/admin/enrollments` | `admin/enrollments.html` | Manage enrollments |
| `/admin/students` | `admin/students.html` | Student list & management |
| `/admin/lecturers` | `admin/lecturers.html` | Lecturer list & course assign |
| `/admin/users` | `admin/users.html` | User management |
| `/admin/fees` | `admin/fees.html` | Fee structure management |
| `/admin/verify-payments` | `admin/verify-payments.html` | Payment verification queue |
| `/admin/features` | `admin/features.html` | University features CRUD |
| `/admin/transcript` | `admin/transcript.html` | Transcript management |
| `/admin/reports` | `admin/reports.html` | Reports dashboard |
| `/admin/notifications` | `admin/notifications.html` | Admin notifications |
| `/admin/fee-receipt` | `admin/fee-receipt.html` | Fee receipt generation |
| `/admin/canteen/menu` | `admin/canteen/menu.html` | Canteen menu management |
| `/admin/canteen/orders` | `admin/canteen/orders.html` | Canteen order management |

### `StudentViewController` — Student Portal (`/student/**`)

| Route | Template | Description |
|-------|----------|-------------|
| `/student/dashboard` | `student/dashboard.html` | Student home |
| `/student/enrollment` | `student/enrollment.html` | New enrollment wizard |
| `/student/my-enrollments` | `student/my-enrollments.html` | View enrollment history |
| `/student/fees` | `student/fees.html` | Fees & invoices |
| `/student/profile` | `student/profile.html` | View/edit profile |
| `/student/settings` | `student/settings.html` | Account & notification settings |
| `/student/notifications` | `student/notifications.html` | In-app notifications |
| `/student/search-results` | `student/search-results.html` | Program search results |
| `/student/semester-registration` | `student/semester-registration.html` | Next semester enrollment |
| `/student/lms/dashboard` | `student/lms/dashboard.html` | LMS home |
| `/student/lms/course-view` | `student/lms/course-view.html` | Course detail view |
| `/student/lms/lecture-viewer` | `student/lms/lecture-viewer.html` | Lecture player |
| `/student/lms/assignment-view` | `student/lms/assignment-view.html` | Assignment detail & submit |
| `/student/lms/quiz-taker` | `student/lms/quiz-taker.html` | Quiz taking interface |
| `/student/lms/exam-taker` | `student/lms/exam-taker.html` | Exam taking interface |
| `/student/lms/performance-report` | `student/lms/performance-report.html` | Grades & performance |
| `/student/lms/transcript` | `student/lms/transcript.html` | Academic transcript |
| `/student/lms/date-sheet` | `student/lms/date-sheet.html` | Exam date sheet |

### `LecturerViewController` — Lecturer Portal (`/lecturer/**`)

| Route | Template | Description |
|-------|----------|-------------|
| `/lecturer/dashboard` | `lecturer/dashboard.html` | My Courses overview |
| `/lecturer/grades` | `lecturer/grades.html` | Grade Entry overview (with pending counts) |
| `/lecturer/course/{caId}` | `lecturer/course-view.html` | Course detail with assignments/exams |
| `/lecturer/submissions/{assignmentId}` | `lecturer/submissions-grading.html` | Grade assignment submissions |
| `/lecturer/exam-grading/{examId}` | `lecturer/exam-grading.html` | Grade exam answers |
| `/lecturer/notifications` | `lecturer/notifications.html` | Lecturer notifications |

### `FinanceViewController` — Finance Portal (`/finance/**`)

| Route | Template | Description |
|-------|----------|-------------|
| `/finance/dashboard` | `finance/dashboard.html` | Finance dashboard |

### `CanteenViewController` — Canteen Portal (`/canteen/**`)

| Route | Template | Description |
|-------|----------|-------------|
| `/canteen/dashboard` | `canteen/dashboard.html` | Canteen staff dashboard |
| `/canteen/menu` | `canteen/menu.html` | Menu management |
| `/canteen/orders` | `canteen/orders.html` | Order management |

### Error Pages

| Route | Template | HTTP Status |
|-------|----------|-------------|
| `/error/403` | `error/403.html` | 403 Forbidden |
| `/error/404` | `error/404.html` | 404 Not Found |
| `/error/500` | `error/500.html` | 500 Server Error |

### Layout Template

`layout.html` provides role-specific sidebars via Thymeleaf fragments:
- `layout :: admin-sidebar(page)` — Admin navigation
- `layout :: student-sidebar(page)` — Student navigation (with LMS sub-menu)
- `layout :: lecturer-sidebar(page)` — Lecturer navigation

---

## 9. Security Architecture

### Authentication Flow

```
User → /login (form) → UsernamePasswordAuthenticationFilter
  → UserDetailsService (load by email) → BCryptPasswordEncoder matches
  → AuthenticationSuccessHandler (role-based redirect)
  → JSESSIONID cookie created
  → Redirect: /admin/dashboard | /student/dashboard | /lecturer/dashboard | etc.
```

### Role → Authority Mapping

| Role | Authorities (Spring Security GrantedAuthority) |
|------|------------------------------------------------|
| **ADMIN** | `ROLE_ADMIN`, `enrollment:read/write/approve`, `finance:read/write/manage`, `canteen:read/write/manage`, `academics:read/write`, `student:read/write`, `reports:read`, `profile:read/write`, `user:read/write`, `notification:read/write` |
| **STUDENT** | `ROLE_STUDENT`, `enrollment:read/write`, `finance:read/write`, `canteen:read/write`, `academics:read`, `student:read`, `profile:read/write`, `notification:read/write` |
| **LECTURER** | `ROLE_LECTURER`, `lecturer:read/write`, `profile:read/write`, `notification:read/write` |
| **FINANCE** | `ROLE_FINANCE`, `finance:read/write/manage`, `profile:read/write` |
| **CANTEEN_STAFF** | `ROLE_CANTEEN_STAFF`, `canteen:read/write/manage`, `profile:read/write` |
| **STAFF** | `ROLE_STAFF`, `enrollment:read`, `finance:read`, `canteen:read`, `academics:read`, `student:read/write`, `profile:read/write`, `user:read` |

### Security Configuration Key Points

- **CSRF:** Disabled for `/api/**`, `/lecturer/**`, `/student/**` endpoints
- **Session:** `IF_REQUIRED`, 30-min timeout, max 2 sessions/user
- **Public paths:** `/`, `/index`, `/login`, `/signup`, `/favicon.ico`, `/error`, `/css/**`, `/js/**`, `/images/**`, `/api/auth/**`
- **Role-based path access:**
  - `/lecturer/**` → `ROLE_LECTURER`
  - `/student/**` → `profile:read`
  - `/admin/**` → `student:write` OR `enrollment:approve` OR `finance:manage` OR `canteen:manage` OR `academics:write`
  - `/canteen/**` → `canteen:read`
  - `/finance/**` → `ROLE_FINANCE`
  - `/api/**` → Authenticated (method-level `@PreAuthorize` handles granularity)
- **Password:** BCrypt (`$2a$...`)
- **Session Fixation:** Default protection
- **Headers:** `frame-options: SAMEORIGIN`, cache disabled for secured pages

### Ownership Checking

`StudentOwnershipChecker` ensures students can only access their own data. Used in controllers:
```java
ownershipChecker.requireOwnership(studentId, "enrollment:approve", "academics:write");
```
- If user has `enrollment:approve` or `academics:write` (admin), ownership check is bypassed.
- Otherwise, the authenticated user's user ID must match the student's user ID.

---

## 10. Service Layer — Business Logic

### `AuthService`

- **registerUser(RegisterRequest):** Creates User with BCrypt password, assigns role
- **authenticate(LoginRequest):** Validates credentials, generates JWT
- **getUserById / getAllUsers / updateUser / deleteUser:** Standard CRUD
- **assignRoles / removeRole:** Role management

### `AcademicsService`

Core service with ~40 methods. Key business logic:

- **createProgram / getProgramById / getAllPrograms / updateProgram / deleteProgram:** CRUD
- **getActiveProgramsByAdmissionType(AdmissionType):** Filters by admission type; programs with empty `allowedAdmissionTypes` shown to all
- **completeEnrollment(studentId, programId, entrySemester, subjectIds, admissionType):** Single-transaction enrollment with admission-type-specific validation:
  - FRESH/REGULAR: Standard eligibility + subjects must match semester
  - LATERAL: Entry ≥ semester 3, prior qualification required, subjects from entry semester onwards
  - ADP: Entry semesters 1-4, prior qualification required
  - TRANSFER: Prior institution required, valid credit evaluation needed, no semester restriction on subjects
- **initiateEnrollment → selectSubjects → generateInvoice → submitPayment → verifyPayment:** Stepwise enrollment flow
- **submitTransferCredits / approveTransferCredits / rejectTransferCredits:** Credit evaluation lifecycle
- **registerNextSemester:** Subsequent semester registration with min/max credit validation
- **prepopulateExemptedSemesters:** For LATERAL/ADP, auto-creates SemesterGpa entries for exempted semesters

### `FeatureService`

- **getAllFeatures / getActiveFeatures:** For "Why Choose Us" landing page section
- **createFeature / updateFeature / deleteFeature:** Admin CRUD

### `StudentService`

- **createStudent / updateStudent / getStudentById:** CRUD
- **getStudentByUserId:** Links auth user to student profile
- **getActiveStudents / searchStudents:** Query helpers
- **advanceSemester / updateTransferCredits:** Student lifecycle updates
- **checkOwnership / resolveCurrentStudent:** Ownership & context resolution

### `LecturerService`

- **registerLecturer / updateLecturer:** CRUD with user creation
- **getAssignedCoursesByLecturer:** Active course assignments
- **getAssignmentsByCourse / getSubmissionsForAssignment:** Course content
- **gradeAssignment(submissionId, marks, feedback):** Grade workflow (status → GRADED)
- **getExamsByCourse / getSubmissionsForExam / gradeExamAnswer(attemptId, answerId, marks):** Exam grading
- **getLecturesByCourse:** Lecture list for course

### `LmsService`

Massive service handling the entire LMS. Key capabilities:

- **Lecture management:** getLecturesByCourse
- **Assignment management:** getAssignmentsByCourse, submitAssignment, getSubmission
- **Quiz system:** getQuizzesByCourse, startQuiz, answerQuestion, finishQuiz, calculateScore (auto-grades MCQs)
- **Exam system:** getExamsByCourse, startExam, answerQuestion, finishExam
- **Results & Grades:** calculateCourseResults, getSemesterResults, getTranscript
- **Date sheet:** getUpcomingExams
- **YouTube URL embedding:** Convert various YouTube URL formats to embed URLs

### `GradeCalculator`

- **calculateGrade(percentage):** Maps percentage to letter grade + GPA points:
  - ≥ 90: A+ (4.00), ≥ 85: A (3.70), ≥ 80: A- (3.33)
  - ≥ 75: B+ (3.00), ≥ 70: B (2.70), ≥ 65: B- (2.33)
  - ≥ 60: C+ (2.00), ≥ 55: C (1.70), ≥ 50: C- (1.33)
  - ≥ 45: D+ (1.00), ≥ 40: D (0.70), < 40: F (0.00)

### `TranscriptService`

- **getOrGenerateTranscript(enrollmentId):** Builds semester-wise GPA and CGPA
- **getTranscriptData:** Aggregates all course results and semester GPAs

### `AttendanceService`

- **markAttendance(lectureId, studentId, status):** Single student mark
- **markBulkAttendance(lectureId, List<AttendanceRecord>):** Batch mark
- **getAttendanceForLecture / getAttendanceForStudentInCourse:** Query methods

### `FinanceService`

- **createFee / getAllFees / updateFee / deleteFee:** Fee structure CRUD
- **createInvoice / getInvoice / getInvoicesByStudent / getPendingInvoices:** Invoice management
- **verifyPayment:** Payment verification flow
- **getStudentFeeSummary:** Aggregated fee data

### `CanteenService`

- **createMenuItem / updateMenuItem / deleteMenuItem / getMenuItems:** Menu CRUD
- **placeOrder(studentId, items, orderType, paymentMode):** Order placement
- **getOrders (role-based):** Students see own orders; canteen staff sees all
- **updateOrderStatus / submitPayment:** Order lifecycle

### `NotificationService`

- **sendNotification(userId, title, message, type):** Creates in-app notification
- **sendWithLink:** Notification with deep link
- **getUserNotifications / getUnreadCount:** Query
- **markAsRead / markAllAsRead:** Read tracking
- **getPreferences / updatePreferences:** Per-user notification settings

### `EmailService`

- **sendEmail(to, subject, body):** Sends via Gmail SMTP
- Used by `NotificationEventListener` to send email when `email_enabled` preference is on

---

## 11. Frontend Architecture

### Template Engine

Thymeleaf 3 with:
- Layout dialect for sidebars (via `th:replace="~{layout :: admin-sidebar('page')}"`)
- Spring Security extras for `sec:authorize` in templates
- No JavaScript framework — vanilla JS + Bootstrap 5

### Static Assets

| Path | Files | Size |
|------|-------|------|
| `static/css/` | 7 CSS files | ~2,100 lines total |
| `static/js/` | 1 JS file (common.js) | 903 lines |
| `static/favicon.ico` | 1 file | |

### CSS Architecture

| File | Lines | Purpose |
|------|-------|---------|
| `common-styles.css` | 1,092 | Design tokens, dark mode, sidebar, buttons, forms, toasts, loading states, responsive, accessibility, scrollbar, clock widget, transcript, photo upload, session expired modal |
| `layout.css` | 252 | Core layout: sidebar, page-header, cards, buttons, badges, skeleton loading |
| `student-dashboard.css` | 449 | Welcome banner, quick actions, metric cards, stepper, courses |
| `admin-dashboard.css` | 139 | KPI cards, stat cards, dark mode |
| `student-profile.css` | 165 | Identity hero, info grid, form groups, fixed footer |
| `fees.css` | 43 | Charges table, invoices |
| `style.css` | 5 | Minimal basic styles |

### JavaScript (`common.js`) — 903 lines

| Feature | Description |
|---------|-------------|
| Fetch interceptor | Catches 401 on API calls, redirects to `/login?expired=true` |
| Session keeper | Periodic AJAX keepalive to prevent session timeout |
| Idle countdown | Shows "Session Expired" modal after inactivity |
| Mobile sidebar toggle | Hamburger menu for responsive layout |
| Toast notifications | Success/error/warning/info toasts |
| Confirmation dialogs | `showConfirm(title, message, callback)` |
| Loading states | `showLoading(element)` / `hideLoading(element)` with spinner overlay |
| Form validation | Client-side required field checking |
| API helper | `apiCall(url, method, body, successCallback, errorCallback)` |
| Currency formatter | `formatCurrency(amount)` — uses `en-PK` locale, PKR symbol |
| Date formatter | `formatDate(dateString)` — DD-MMM-YYYY |
| Debounce | `debounce(func, wait)` utility |
| Empty state | `showEmptyState(container, message, icon)` |
| Notifications badge | Admin/lecturer pending badge updater |
| Count-up animation | Animated number counters for KPI cards |
| Dark mode toggle | Theme switcher with local storage |
| Live clock | Header clock updated via `setInterval` |
| Banner parallax | Scroll-based hero section effect |
| Staggered card entrance | Animated card reveal on scroll |
| Button ripple effect | Material-style ripple on click |

### Template Count by Role

| Role | Pages |
|------|-------|
| Public | 3 (index, login, signup) |
| Admin | 15 |
| Student | 17 (8 portal + 9 LMS) |
| Lecturer | 6 |
| Finance | 1 |
| Canteen | 3 |
| Error | 3 |
| Shared fragments | 2 (layout, logout) |
| **Total** | **52 HTML templates** |

---

## 12. Data Initializers & Seed Data

Four `CommandLineRunner` implementations run at startup (ordered by `@Order`):

### `RoleAndUserInitializer` (Order 1)

Creates default roles and users if not present:

| Username | Email | Password | Role(s) |
|----------|-------|----------|---------|
| `admin` | `admin@futuretech.edu` | `password` | ADMIN |
| `student` | `student@futuretech.edu` | `password` | STUDENT |
| `lecturer` | `lecturer@futuretech.edu` | `password` | LECTURER (+ Lecturer profile "Dr. Ali Khan", CS dept) |
| `finance@futuretech.edu` | `finance@futuretech.edu` | `password` | FINANCE |
| `canteen@futuretech.edu` | `canteen@futuretech.edu` | `password` | CANTEEN_STAFF |

Also includes `encodeExistingPasswords()` to re-encode any plain-text passwords.

### `AcademicsDataInitializer` (Order 2)

- **correctProgramSpellingErrors():** Fixes common typos ("BACHEALORS" → "BACHELORS", "BUISNESS" → "BUSINESS")
- **initializeSubjectsForPrograms():** Auto-seeds subjects for active programs based on program code pattern:
  - `ADP*` → 4 semesters × 6 subjects each (24 total)
  - `CS*`, `SE*`, `AI*`, `DS*`, `IT*` → 6 semesters × 6 subjects each (36 total)
  - `BA*`, `BBA*`, `AF*`, `ACC*` → 4 semesters × 6 subjects each (24 total)
  - Other → 2 semesters × 6 subjects each (12 total)

### `CanteenDataInitializer` (Order 3)

Seeds sample canteen menu items across categories:
- Fast Food (Zinger Burger, Club Sandwich, Fries, Nuggets)
- Pakistani (Biryani, Nihari, Karahi, Daal Chawal)
- Beverages (Tea, Coffee, Lassi, Shakes)
- Desserts (Gulab Jamun, Kheer, Ice Cream)
- Chinese (Fried Rice, Manchurian, Noodles)

### `NotificationPreferenceInitializer` (Order 4)

Creates default notification preferences (all enabled) for any user that doesn't have them.

---

## 13. Exception Handling

`RestExceptionHandler` — a `@RestControllerAdvice` (scoped to `@RestController`-annotated classes only, so view controllers show HTML error pages instead of JSON):

| Exception | HTTP Status | Response |
|-----------|-------------|----------|
| `NoResourceFoundException` (favicon.ico) | 204 No Content | Silently ignored |
| `NoResourceFoundException` (other) | 404 Not Found | Empty |
| `AccessDeniedException` | 403 Forbidden | `ApiResponse.error("Security Restriction: ...")` |
| `IllegalArgumentException` | 400 Bad Request | `ApiResponse.error(message)` |
| `IllegalStateException` | 400 Bad Request | `ApiResponse.error(message)` |
| `EntityNotFoundException` | 404 Not Found | `ApiResponse.error("Resource Not Found: ...")` |
| `MethodArgumentNotValidException` | 400 Bad Request | `ApiResponse.error("Validation failed", [field errors])` |
| `ConstraintViolationException` | 400 Bad Request | `ApiResponse.error("Constraint validation failed", [errors])` |
| `HttpMediaTypeNotSupportedException` | 415 Unsupported Media Type | `ApiResponse.error("Content-Type not supported")` |
| `DataAccessException` | 500 Internal Server | `ApiResponse.error("Database Error: ...")` |
| `Exception` (catch-all) | 500 Internal Server | `ApiResponse.error("An unexpected error occurred: ...")` |

---

## 14. Notifications System

### Event-Driven Architecture

```
Service (AcademicsService etc.)
  → eventPublisher.publishEvent(new NotificationEvent(...))
    → NotificationEventListener (async)
      → 1. NotificationService.sendWithLink(...) → saves to DB
      → 2. Check NotificationPreference.email_enabled
        → EmailService.sendEmail(...) → Gmail SMTP
```

### `NotificationEvent` Fields

| Field | Description |
|-------|-------------|
| `userId` | Target user UUID |
| `title` | Short title |
| `message` | Body text |
| `type` | NotificationType enum (ENROLLMENT, PAYMENT, GRADE, CANTEEN, GENERAL) |
| `link` | Deep link URL |
| `referenceType` | Entity type ("ENROLLMENT", etc.) |
| `referenceId` | Entity UUID |

### Notification Types (`NotificationType`)

- **ENROLLMENT** — Enrollment status changes, transfer credit updates
- **PAYMENT** — Payment submission, verification, rejection
- **GRADE** — Grade published (future use)
- **CANTEEN** — Order status updates
- **GENERAL** — System announcements

### Where Notifications Are Published

| Service | Event | Type |
|---------|-------|------|
| `AcademicsService.initiateEnrollment` | "Enrollment Initiated" | ENROLLMENT |
| `AcademicsService.verifyPaymentByAdmin` (approved) | "Enrollment Approved" | ENROLLMENT |
| `AcademicsService.verifyPaymentByAdmin` (rejected) | "Enrollment Rejected" | ENROLLMENT |
| `AcademicsService.submitTransferCredits` | "Transfer Credits Submitted" | ENROLLMENT |
| `AcademicsService.approveTransferCredits` | "Transfer Credits Approved" | ENROLLMENT |
| `AcademicsService.rejectTransferCredits` | "Transfer Credits Rejected" | ENROLLMENT |

---

## 15. application.properties Reference

| Key | Value | Purpose |
|-----|-------|---------|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:oracle:thin:@//localhost:1521/xe` | Oracle XE connection |
| `spring.datasource.username` | `C##PORTAL_USER` | DB schema user |
| `spring.datasource.password` | `enroll123` | DB password |
| `spring.datasource.hikari.maximum-pool-size` | `10` | Connection pool max |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto DDL generation |
| `spring.jpa.properties.hibernate.dialect.oracle.use_native_boolean` | `false` | Force NUMBER(1) for booleans |
| `spring.thymeleaf.cache` | `false` | Dev mode (no caching) |
| `logging.level.com.futuretech` | `DEBUG` | App debug logging |
| `logging.file.name` | `logs/future-tech.log` | Log file path |
| `spring.servlet.multipart.max-file-size` | `5MB` | Upload limit |
| `upload.path` | `uploads/receipts` | Receipt file storage |
| `spring.mail.username` | `hs3771128@gmail.com` | SMTP sender |
| `spring.mail.password` | `fnmi kpyp ufqg jpkg` | SMTP app password |
| `server.servlet.session.timeout` | `30m` | Session duration |

---

*Generated: June 16, 2026 | Future Tech University Portal v0.0.1-SNAPSHOT*
