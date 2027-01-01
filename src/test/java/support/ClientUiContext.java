package support;

/**
 * Retains only the successful M5-UI-004 account for the explicitly dependent duplicate check in M5-UI-011.
 */
public final class ClientUiContext {
    private static volatile RegistrationAccount registrationFromUi004;

    private ClientUiContext() {
    }

    public static void recordRegistrationFromUi004(String username, String email) {
        registrationFromUi004 = new RegistrationAccount(username, email);
    }

    public static RegistrationAccount registrationFromUi004() {
        return registrationFromUi004;
    }

    public record RegistrationAccount(String username, String email) {
    }
}
