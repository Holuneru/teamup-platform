package com.teamup.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "resume_projects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 300)
    private String link;

    @Column(length = 140)
    private String role;

    @Column(length = 1000)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
