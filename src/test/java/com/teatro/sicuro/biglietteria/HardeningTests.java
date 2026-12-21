package com.teatro.sicuro.biglietteria;

import com.teatro.sicuro.biglietteria.config.SecurityConfig;
import com.teatro.sicuro.biglietteria.model.ArticoloAcquistoDTO;
import com.teatro.sicuro.biglietteria.model.RichiestaAcquistoDTO;
import com.teatro.sicuro.biglietteria.service.AcquistoServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class HardeningTests {
    @ParameterizedTest
    @ValueSource(ints = {-1, 0})
    void rejectsInvalidQuantitiesBeforePersistence(int count) {
        var service = new AcquistoServiceImpl(null, null, null, null);
        var order = new RichiestaAcquistoDTO(1L, List.of(new ArticoloAcquistoDTO(1L, count)));
        assertThrows(IllegalArgumentException.class, () -> service.creaAcquisto("test", order, null, false));
    }

    @Test
    void restrictsOrigins() {
        var config = new SecurityConfig().corsConfigurationSource()
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/"));
        assertNotNull(config);
        assertEquals("https://localhost", config.checkOrigin("https://localhost"));
        assertNull(config.checkOrigin("https://example.invalid"));
    }
}
