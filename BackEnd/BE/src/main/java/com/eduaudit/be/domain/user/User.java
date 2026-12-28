package com.eduaudit.be.domain.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column
    private String school;

    @Column
    private String department;

    @Enumerated(EnumType.STRING)
    @Column
    private ApprovalStatus approvalStatus;

    @Column
    private Integer studentGrade;

    @Column
    private Integer studentClass;

    @Column
    private Integer studentNumber;

    @Column
    private String schoolLevel;

    @Column
    private Integer studentId;

    @Column
    private LocalDateTime privacyPolicyAgreedAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public void updatePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    public void updateApprovalStatus(ApprovalStatus status) {
        this.approvalStatus = status;
    }
}
