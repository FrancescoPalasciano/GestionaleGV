package it.gestionalegv.backend.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtProviderTest {

    @Test
    void refusesTheExampleSecretPublishedInTheRepository() {
        JwtProperties props = new JwtProperties();
        props.setJwtSecret("cambia-questa-chiave-con-una-stringa-segreta-di-almeno-64-caratteri-base64");
        assertThrows(IllegalStateException.class, () -> new JwtProvider(props));
    }
}
