package com.app.entity;


import com.app.config.Auditable;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.Where;

import java.io.Serializable;

@Entity
@Data
@NoArgsConstructor
@SQLRestriction("is_deleted = 0")
public class ChatMessage extends Auditable<String> implements Serializable {
    private String content;
    @ManyToOne
    private User sender;
    @ManyToOne
    private Room room;
}
