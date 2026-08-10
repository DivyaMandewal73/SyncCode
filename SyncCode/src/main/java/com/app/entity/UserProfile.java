package com.app.entity;


import com.app.config.Auditable;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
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
public class UserProfile extends Auditable<String> implements Serializable {
    @OneToOne
    private User user;
    private String name;
    private int userRank;
    private String email;
    private int totalWin;
    private int totalLoss;
    private int totalBattle;
    private int score;
}
