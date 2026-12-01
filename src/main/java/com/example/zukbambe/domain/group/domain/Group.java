package com.example.zukbambe.domain.group.domain;

import com.example.zukbambe.domain.group.domain.enums.GroupType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@Getter
@Table(name = "tbl_groups")
@EntityListeners(AuditingEntityListener.class)
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long groupId;

    @Column(length = 255, nullable = false, name = "title")
    private String title;

    @Column(length = 255, name = "introduce")
    private String introduce;

    @Column(nullable = false, name = "type")
    @Enumerated(EnumType.STRING)
    private GroupType type;

    @CreatedDate
    @Column(nullable = false, updatable = false, name = "created_at")
    private LocalDateTime createdAt;

    public static Group of(String title, String introduce, GroupType type) {
        return Group.builder()
                .title(title)
                .introduce(introduce)
                .type(type)
                .build();
    }

    public void update(String title, String introduce, GroupType type) {
        this.title = title;
        this.introduce = introduce;
        this.type = type;
    }
}
