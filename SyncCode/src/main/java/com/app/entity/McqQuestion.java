package com.app.entity;

import com.app.config.Auditable;
import com.app.util.constant.Difficulty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;


import java.io.Serializable;
import java.util.List;


@Entity
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("is_deleted = 0")
@Data
public class McqQuestion extends Auditable<String> implements Serializable {

    private String title;
    @Column(columnDefinition = "TEXT") // ✅ allow longer descriptions
    private String description;
    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;
    private int points;
    // ✅ Time limit to answer (in seconds)
    private int timeLimit;
    // ✅ Add relation to tags
    @OneToMany(mappedBy = "mcqQuestion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<McqQuestionTag> tags;
}

