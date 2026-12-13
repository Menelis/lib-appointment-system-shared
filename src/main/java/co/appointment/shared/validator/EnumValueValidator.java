package co.appointment.shared.validator;

import co.appointment.shared.customAnnotations.ValidEnum;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public class EnumValueValidator implements ConstraintValidator<ValidEnum, Object> {

    private Set<String> acceptedValues;
    private boolean ignoreCase;

    @Override
    public void initialize(final ValidEnum annotation) {
        this.ignoreCase = annotation.ignoreCase();
        this.acceptedValues = Arrays.stream(annotation.enumClass().getEnumConstants())
                .map(Enum::name)
                .map(name -> ignoreCase ? name.toUpperCase() : name)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isValid(final Object value, final ConstraintValidatorContext context) {
        if (value == null) {
            // Pair with @NotNull / @NotBlank if required
            return true;
        }

        String candidate = switch (value) {
            case Enum<?> e -> e.name();
            case String s -> s;
            default -> null;
        };

        if (candidate == null) {
            return false;
        }

        String normalized = ignoreCase ? candidate.toUpperCase() : candidate;
        return acceptedValues.contains(normalized);
    }
}
