package br.com.panelward.modules.targets.schema;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdateTargetRequest(
    @NotNull(message = "Informe o valor da meta.")
    @DecimalMin(value = "0.01", message = "O valor deve ser positivo.")
    @Digits(integer = 5, fraction = 2, message = "Use até 5 dígitos inteiros e duas casas decimais.")
    BigDecimal value,

    @NotNull(message = "Informe o ano.")
    @Min(value = 2023, message = "O ano mínimo é 2023.")
    @Max(value = 2029, message = "O ano máximo é 2029.")
    Integer year
) {}
