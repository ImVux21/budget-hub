package com.budgetMicroservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class BudgetSubtype extends AbstractEntity {

    @Column(nullable = false)
    private String name;

    private Double availableFunds;

    @Column(nullable = false)
    private String description;

    @ManyToOne
    @JoinColumn(name = "budget_type_id")
    private BudgetType budgetType;
}
