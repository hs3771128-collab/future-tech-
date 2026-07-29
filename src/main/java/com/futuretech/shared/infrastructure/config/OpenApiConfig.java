package com.futuretech.shared.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
            .info(new Info()
                .title("Future Tech University Portal API")
                .version("1.0.0")
                .description("REST API for Future Tech University Portal - Authentication, Student Management, LMS, Finance, and more.")
                .contact(new Contact()
                    .name("Future Tech Dev Team")
                    .email("dev@futuretech.edu")))
            .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
            .components(new Components()
                .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                    .name(securitySchemeName)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Enter your JWT token")))
            .tags(List.of(
                new Tag().name("Authentication").description("Login, Register, Password Reset, Email Verification"),
                new Tag().name("Users").description("User CRUD, Password Change, Role & Authority Management"),
                new Tag().name("Students").description("Student profile, enrollment, testimonials"),
                new Tag().name("Lecturers").description("Lecturer management"),
                new Tag().name("Academics").description("Programs, Subjects, semesters"),
                new Tag().name("LMS").description("Courses, Assignments, Exams, Quizzes, Attendance, Lectures, Transcript"),
                new Tag().name("Finance").description("Fee management, challans, payments"),
                new Tag().name("Counselor").description("Counseling sessions, student guidance"),
                new Tag().name("Canteen").description("Canteen menu, orders"),
                new Tag().name("Notifications").description("Notification management"),
                new Tag().name("Admin - Lockout").description("Account lockout management"),
                new Tag().name("Admin - Leads").description("Lead management"),
                new Tag().name("Admin - CRM").description("CRM management"),
                new Tag().name("Uploads").description("File uploads")
            ));
    }
}
