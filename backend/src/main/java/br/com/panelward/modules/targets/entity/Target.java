package br.com.panelward.modules.targets.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.SQLRestriction;

import br.com.panelward.shared.exception.InvalidInputException;
import br.com.panelward.shared.persistence.SoftDeletableEntity;

@Entity
@Table(name = "targets", schema = "panel_ward")
@SQLRestriction("delete_at IS NULL")
public class Target extends SoftDeletableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "indicator_type", nullable = false, length = 50, updatable = false)
    private TargetType indicatorType;

    @Column(name = "value", nullable = false, precision = 9, scale = 2)
    private BigDecimal value;

    @Column(name = "year", nullable = false)
    private int year;

    protected Target() {
        // Exigido pelo JPA
    }

    public Target(TargetType indicatorType, BigDecimal value, int year) {
        if (indicatorType == null) {
            throw new InvalidInputException("Informe o indicador.");
        }
        this.indicatorType = indicatorType;
        change(value, year);
    }

    public void change(BigDecimal value, int year) {
        if (year < 2023 || year > 2029) {
            throw new InvalidInputException("Informe um ano entre 2023 e 2029");
        }
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0
                || value.compareTo(new BigDecimal("10000")) > 0) {
            throw new InvalidInputException("Informe um valor positivo de até 10.000");
        }
        BigDecimal normalized;
        try {
            normalized = value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new InvalidInputException("Informe no máximo duas casas decimais");
        }
        if (indicatorType == TargetType.BAPTISM
                && normalized.stripTrailingZeros().scale() > 0) {
            throw new InvalidInputException("A meta de batismos dever ser um numéro inteiro");
        }

        this.value = normalized;
        this.year = year;
    }

    public UUID getId() {
        return this.id;
    }

    public TargetType getIndicatorType() {
        return this.indicatorType;
    }

    public BigDecimal getValue() {
        return this.value;
    }

    public int getYear() {
        return this.year;
    }
}
