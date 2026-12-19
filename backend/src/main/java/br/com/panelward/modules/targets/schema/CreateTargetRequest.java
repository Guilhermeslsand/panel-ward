package br.com.panelward.modules.targets.schema;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import br.com.panelward.modules.targets.entity.TargetType;

public record CreateTargetRequest(
        @NotNull(message = "Informe o indicador.") TargetType indicatorType,

        @NotNull(message = "Informe o valor da meta.") @DecimalMin(value = "0.01", message = "O valor deve ser positivo.") @Digits(integer = 5, fraction = 2, message = "Use até 5 digitos inteiros") BigDecimal value,

        @NotNull(message = "Informe o ano") @Min(value = 2023, message = "O ano mínimo é 2023") @Max(value = 2029, message = "O ano máximo é 2029") Integer year) {
}
