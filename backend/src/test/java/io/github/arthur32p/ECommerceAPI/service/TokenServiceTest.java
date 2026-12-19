package io.github.arthur32p.ECommerceAPI.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.auth.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {

    private static final String SECRET = "test-jwt-secret-key";
    private static final String ISSUER = "ecommerce-api";

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenService();
        ReflectionTestUtils.setField(tokenService, "secret", SECRET);
    }

    @Test
    void deveGerarTokenValidoComSubjectCorreto() {
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, null);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        String token = tokenService.generateToken(userAuthenticated);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("teste@gmail.com", tokenService.validateToken(token));

        DecodedJWT decoded = JWT.decode(token);
        assertEquals(ISSUER, decoded.getIssuer());
        assertEquals("teste@gmail.com", decoded.getSubject());
        assertNotNull(decoded.getExpiresAtAsInstant());
        assertTrue(decoded.getExpiresAtAsInstant().isAfter(Instant.now()));
    }

    @Test
    void deveRetornarVazioQuandoTokenForMalformado() {
        String resultado = tokenService.validateToken("token.malformado.invalido");

        assertEquals("", resultado);
    }

    @Test
    void deveRetornarVazioQuandoTokenForAssinadoComOutraChave() {
        Algorithm outraChave = Algorithm.HMAC256("outra-chave-secreta-diferente");
        String tokenAssinadoComOutraChave = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("teste@gmail.com")
                .withExpiresAt(Instant.now().plus(2, ChronoUnit.HOURS))
                .sign(outraChave);

        String resultado = tokenService.validateToken(tokenAssinadoComOutraChave);

        assertEquals("", resultado);
    }

    @Test
    void deveRejeitarTokenExpirado() {
        Instant expiracaoUtc = Instant.now().atOffset(ZoneOffset.UTC).minusMinutes(5).toInstant();
        Algorithm algorithm = Algorithm.HMAC256(SECRET);

        String tokenExpirado = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("teste@gmail.com")
                .withExpiresAt(expiracaoUtc)
                .sign(algorithm);

        DecodedJWT decoded = JWT.decode(tokenExpirado);
        assertTrue(decoded.getExpiresAtAsInstant().isBefore(Instant.now()));

        String resultado = tokenService.validateToken(tokenExpirado);

        assertEquals("", resultado);
    }

    @Test
    void deveRetornarVazioQuandoIssuerForInvalido() {
        Algorithm algorithm = Algorithm.HMAC256(SECRET);
        String tokenComOutroIssuer = JWT.create()
                .withIssuer("outro-issuer")
                .withSubject("teste@gmail.com")
                .withExpiresAt(Instant.now().plus(2, ChronoUnit.HOURS))
                .sign(algorithm);

        String resultado = tokenService.validateToken(tokenComOutroIssuer);

        assertEquals("", resultado);
    }
}
