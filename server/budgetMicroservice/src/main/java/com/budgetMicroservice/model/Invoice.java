package com.budgetMicroservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Invoice extends AbstractEntity {

    @Column(nullable = false)
    private LocalDate dateOfEmission;

    @Column(nullable = false)
    private String description;

    @OneToOne(cascade = CascadeType.ALL, mappedBy = "invoice")
    @JoinColumn(name = "movement_id")
    private Movement movement;

    private String fileKey;

    private String receiptUrl;
}