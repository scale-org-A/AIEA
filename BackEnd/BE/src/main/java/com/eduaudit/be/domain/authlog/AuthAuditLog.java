package com.eduaudit.be.domain.authlog;

import com.eduaudit.be.domain.user.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "auth_audit_logs",
        indexes = {
                @Index(name = "idx_auth_audit_logs_created_at", columnList = "createdAt"),
                @Index(name = "idx_auth_audit_logs_actor_role", columnList = "actorRole"),
                @Index(name = "idx_auth_audit_logs_event_name", columnList = "eventName")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AuthAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String eventName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AuthAuditOutcome outcome;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private UserRole actorRole;

    private Long actorUserId;

    @Column(length = 64)
    private String errorCode;

    @Column(length = 64)
    private String emailHash;

    @Column(length = 32)
    private String accessTokenFp;

    @Column(length = 32)
    private String refreshTokenFp;

    @Column(length = 64)
    private String clientIp;

    @Column(length = 512)
    private String userAgent;

    @Column(length = 128)
    private String endpoint;

    @Column(length = 64)
    private String requestId;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
