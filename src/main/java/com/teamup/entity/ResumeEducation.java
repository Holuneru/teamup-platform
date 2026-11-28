package com.teamup.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "resume_education")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeEducation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    @Column(nullable = false, length = 140)
    private String institution;

    @Column(length = 140)
    private String program;

    @Column(name = "start_period", length = 7)
    private String startPeriod;

    @Column(name = "end_period", length = 7)
    private String endPeriod;

    @Column(length = 1000)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
