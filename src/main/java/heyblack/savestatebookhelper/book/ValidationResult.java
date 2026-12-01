package heyblack.savestatebookhelper.book;

/**
 * Result of a protocol or configuration validation check.
 */
public final class ValidationResult {
    private static final ValidationResult OK = new ValidationResult(true, null, new Object[0]);

    private final boolean valid;
    private final String errorKey;
    private final Object[] errorArgs;

    private ValidationResult(boolean valid, String errorKey, Object[] errorArgs) {
        this.valid = valid;
        this.errorKey = errorKey;
        this.errorArgs = errorArgs;
    }

    public static ValidationResult ok() {
        return OK;
    }

    public static ValidationResult error(String errorKey, Object... errorArgs) {
        return new ValidationResult(false, errorKey, errorArgs == null ? new Object[0] : errorArgs);
    }

    public boolean isValid() {
        return this.valid;
    }

    public String getErrorKey() {
        return this.errorKey;
    }

    public Object[] getErrorArgs() {
        return this.errorArgs;
    }
}
