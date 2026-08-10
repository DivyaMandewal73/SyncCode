package com.app.entity;

import com.app.config.Auditable;
import jakarta.persistence.Entity;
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
public class DropList extends Auditable<String> implements Serializable {
    String labelKey;
    String optionValue;
}
