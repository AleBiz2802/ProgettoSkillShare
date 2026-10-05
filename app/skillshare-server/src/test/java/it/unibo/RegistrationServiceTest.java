package it.unibo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationServiceTest {

    private UserRepository userRepository;
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        DatabaseCore.enableTestMode();
        userRepository = new MapDBUserRepository();
        registrationService = new RegistrationService(userRepository);
    }

    @AfterEach
    void tearDown() {
        DatabaseCore.close();
        DatabaseCore.disableTestMode();
    }

    @Test
    void registra_conCredenzialiValide_registraConSuccesso() throws AuthException {
        Utente registrato = registrationService.registra("Mario@Email.IT", "Password!1");

        assertEquals("mario@email.it", registrato.getEmail());
        assertNotNull(userRepository.trovaPerEmail("mario@email.it"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "email-non-valida", "mario@email"})
    void registra_emailVuotaONonValida_lanciaEccezione(String email) {
        AuthException exception = assertThrows(AuthException.class,
                () -> registrationService.registra(email, "Password!1"));

        assertEquals("Email non valida", exception.getMessage());
    }

    @Test
    void registra_emailGiaUsata_lanciaEccezione() throws AuthException {
        registrationService.registra("mario@email.it", "Password!1");

        AuthException exception = assertThrows(AuthException.class,
                () -> registrationService.registra(" Mario@Email.IT ", "Password!1"));

        assertEquals("Email già usata", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1234567", "password123", "Password123"})
    void registra_passwordNonConforme_lanciaEccezione(String password) {
        AuthException exception = assertThrows(AuthException.class,
                () -> registrationService.registra("mario@email.it", password));

        assertEquals("Password non conforme", exception.getMessage());
    }
}
