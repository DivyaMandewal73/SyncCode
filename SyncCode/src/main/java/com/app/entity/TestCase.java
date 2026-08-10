package com.app.entity;

import com.app.config.Auditable;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;


import java.io.Serializable;


@Entity
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("is_deleted = 0")
@Data
public class TestCase extends Auditable<String> implements Serializable {

    @ManyToOne
    private CodingQuestion codingQuestion;
    private String inputData;
    private String expectedOutput;
    private boolean isSample; // true for public sample test cases
    private int orderIndex;
    private String explanation;
}

