package com.budgetMicroservice.model;

import com.budgetMicroservice.enumerator.MovementStatus;
import com.budgetMicroservice.enumerator.MovementType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Movement extends AbstractEntity {

    @Column(nullable = false)
    private String documentNumber;

    @Column(nullable = false)
    private LocalDate dateOfEmission;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private Double valueWithoutIva;

    private Double ivaValue;

    private Double ivaRate;

    private Double totalValue;

    @Enumerated(EnumType.STRING)
    private MovementStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementType type;

    @JoinColumn(name = "invoice_id")
    @OneToOne(cascade = CascadeType.ALL)
    private Invoice invoice;

    @ManyToOne
    @JoinColumn(name = "budget_subtype_id")
    private BudgetSubtype budgetSubtype;

    @ManyToOne
    @JoinColumn(name = "budget_type_id")
    private BudgetType budgetType;

    @ManyToOne
    private Supplier supplier;
}