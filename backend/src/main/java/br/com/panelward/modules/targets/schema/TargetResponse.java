package br.com.panelward.modules.targets.schema;

import br.com.panelward.modules.targets.entity.*;
import java.math.BigDecimal;
import java.util.UUID;

public record TargetResponse(
    UUID id, 
    TargetType indicatorType,
    BigDecimal value,
    int year
) {
    public static TargetResponse from(Target target) {
        return new TargetResponse(
            target.getId(), 
            target.getIndicatorType(), 
            target.getValue(), 
            target.getYear()
        );
    }
}
