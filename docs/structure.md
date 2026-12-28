# Project Structure

Last updated: 2026-04-12

This document describes the current repository structure focused on source and documentation files.

## Root

```text
/
├── BackEnd/
├── FrontEnd/
├── docs/
├── .gitignore
├── README.md
└── docker-compose.yml
```

## BackEnd

```text
BackEnd/
└── BE/
    ├── build.gradle
    ├── settings.gradle
    ├── gradlew
    ├── gradlew.bat
    ├── lombok.config
    ├── README.md
    ├── LOGOUT_IMPLEMENTATION.md
    ├── gradle/wrapper/
    └── src/
        ├── main/
        │   ├── java/com/eduaudit/be/
        │   │   ├── BeApplication.java
        │   │   ├── api/
        │   │   │   ├── auth/
        │   │   │   ├── guideline/
        │   │   │   ├── job/
        │   │   │   └── upload/
        │   │   ├── common/
        │   │   │   ├── dto/
        │   │   │   ├── exception/
        │   │   │   └── util/
        │   │   ├── config/
        │   │   ├── domain/
        │   │   │   ├── guideline/
        │   │   │   ├── job/
        │   │   │   └── user/
        │   │   ├── security/
        │   │   └── service/
        │   │       ├── audit/
        │   │       └── prompt/
        │   └── resources/
        │       ├── application.properties
        │       └── application-local.properties
        └── test/
            └── java/com/eduaudit/be/BeApplicationTests.java
```

## FrontEnd

```text
FrontEnd/
└── client/
    ├── package.json
    ├── package-lock.json
    ├── vite.config.ts
    ├── tailwind.config.js
    ├── postcss.config.js
    ├── eslint.config.js
    ├── tsconfig.json
    ├── tsconfig.app.json
    ├── tsconfig.node.json
    ├── index.html
    ├── public/
    │   ├── favicon.svg
    │   └── icons.svg
    └── src/
        ├── App.tsx
        ├── main.tsx
        ├── index.css
        ├── assets/
        ├── components/
        │   └── layout/AppLayout.tsx
        ├── hooks/
        ├── pages/
        ├── routes/
        ├── services/
        ├── stores/
        └── types/
```

## Docs

```text
docs/
├── AGENTS.md
├── feedback/
│   └── 2026-04-11-signup-approval-flow-feedback.md
├── structure.md
└── tasks/
    ├── 2026-04-11_logout_feature_task.md
    ├── 2026-04-11_logout_feature_complete.md
    ├── 2026-04-11_admin_auth_separation_complete.md
    ├── backend/
    │   └── 2026-04-11_signup_approval_flow_backend_task.md
    ├── frontend/
    │   └── 2026-04-11_signup_approval_flow_frontend_task.md
    └── debug/
        └── 2026-04-11_signup_approval_flow_debug_task.md
```

```text
docs/tasks/backend/
├── 2026-04-11_signup_approval_flow_backend_task.md
└── 2026-04-11_admin_auth_separation_backend_task.md

docs/tasks/frontend/
├── 2026-04-11_signup_approval_flow_frontend_task.md
└── 2026-04-11_admin_auth_separation_frontend_task.md

docs/tasks/debug/
├── 2026-04-11_signup_approval_flow_debug_task.md
└── 2026-04-11_admin_auth_separation_debug_task.md
```

## Notes

- The following generated or dependency directories are intentionally excluded from this structure file:
  - `FrontEnd/client/node_modules`
  - `FrontEnd/client/dist`
  - `BackEnd/BE/build`
  - `BackEnd/BE/.gradle`
  - `.git`

## Recent Additions (2026-04-11)

```text
BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/
├── Course.java
└── CourseRepository.java

BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/
├── InstructorCourseController.java
└── InstructorCourseService.java

BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/
├── InstructorCourseListResponse.java
└── InstructorCourseResponse.java

BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/
├── InstructorCourseServiceTest.java
└── InstructorPostServiceTest.java

docs/tasks/backend/
└── 2026-04-11_course_creation_flow_backend_task.md

docs/tasks/frontend/
└── 2026-04-11_course_creation_flow_frontend_task.md

docs/tasks/debug/
└── 2026-04-11_course_creation_flow_debug_task.md

docs/feedback/
└── 2026-04-11-course-creation-flow-feedback.md

docs/tasks/frontend/
└── 2026-04-11_recording_posting_ui_improvement_task.md
```

## Recent Additions (2026-04-11 Enrollment + Q&A Flow)

```text
BackEnd/BE/src/main/java/com/eduaudit/be/domain/enrollment/
├── Enrollment.java
├── EnrollmentRepository.java
└── EnrollmentStatus.java

BackEnd/BE/src/main/java/com/eduaudit/be/domain/qna/
├── QnaTargetType.java
└── QnaVisibility.java

BackEnd/BE/src/main/java/com/eduaudit/be/service/qna/
└── QnaAiAnswerService.java

BackEnd/BE/src/main/java/com/eduaudit/be/api/student/
├── StudentEnrollmentController.java
├── StudentEnrollmentService.java
└── StudentQnaService.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/
├── InstructorEnrollmentController.java
├── InstructorEnrollmentService.java
└── InstructorQnaService.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/api/student/dto/
├── StudentEnrollmentCreateRequest.java
├── StudentEnrollmentListResponse.java
├── StudentEnrollmentResponse.java
├── StudentQnaListResponse.java (updated)
└── StudentQnaUpsertResponse.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/
├── InstructorEnrollmentActionRequest.java
├── InstructorEnrollmentActionResponse.java
├── InstructorEnrollmentListResponse.java
├── InstructorQnaResolvedRequest.java
├── InstructorQnaResolvedResponse.java
└── InstructorQnaListResponse.java (updated)

BackEnd/BE/src/test/java/com/eduaudit/be/api/student/
└── StudentEnrollmentServiceTest.java

BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/
└── InstructorQnaServiceTest.java

FrontEnd/client/src/pages/
├── StudentEnrollmentPage.tsx
├── InstructorEnrollmentPage.tsx
├── StudentQnaPage.tsx (updated)
└── InstructorQnaPage.tsx (updated)

FrontEnd/client/src/services/
├── studentService.ts (updated)
└── instructorService.ts (updated)

FrontEnd/client/src/types/
├── student.ts (updated)
└── instructor.ts (updated)

FrontEnd/client/src/components/layout/
└── AppLayout.tsx (updated)

FrontEnd/client/src/routes/
└── router.tsx (updated)

docs/tasks/backend/
└── 2026-04-11_enrollment_qna_flow_backend_task.md

docs/tasks/frontend/
└── 2026-04-11_enrollment_qna_flow_frontend_task.md

docs/tasks/debug/
└── 2026-04-11_enrollment_qna_flow_debug_task.md

docs/
└── api-spec.md (updated)
```

## Recent Additions (2026-04-12 Demo Mode Sync)

```text
BackEnd/BE/src/main/java/com/eduaudit/be/api/config/
├── RuntimeConfigController.java
├── RuntimeConfigService.java
└── dto/RuntimeConfigResponse.java

BackEnd/BE/src/test/java/com/eduaudit/be/api/config/
└── RuntimeConfigServiceTest.java

FrontEnd/client/src/services/
└── instructorService.ts (updated: fetchRuntimeConfig)

FrontEnd/client/src/pages/
└── DashboardPage.tsx (updated: 서버 demoMode 기준 업로드 허용 확장자 결정)

docs/tasks/backend/
└── 2026-04-12_demo_png_mode_sync_backend_task.md

docs/tasks/frontend/
└── 2026-04-12_demo_png_mode_sync_frontend_task.md

docs/tasks/debug/
└── 2026-04-12_demo_png_mode_sync_debug_task.md

docs/feedback/
└── 2026-04-12-demo-png-mode-sync-feedback.md
```

## Recent Additions (2026-04-12 Signup Privacy Policy Consent)

```text
BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/
└── AuthService.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/
└── RegisterRequest.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/
└── ErrorCode.java (updated)

BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/
└── User.java (updated)

BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/
└── AuthServiceTest.java (updated)

FrontEnd/client/src/pages/
└── AuthPage.tsx (updated)

FrontEnd/client/src/services/
└── authService.ts (updated)

docs/tasks/
├── 2026-04-12_signup_privacy_policy_consent_feature_task.md
├── 2026-04-12_signup_privacy_policy_consent_feature_complete.md
└── 2026-04-12_signup_privacy_policy_scroll_gate_feature_task.md
```
