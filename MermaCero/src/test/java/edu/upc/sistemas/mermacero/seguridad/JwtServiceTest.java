package edu.upc.sistemas.mermacero.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRETO = "Y2xhdmUtc2VjcmV0YS1zb2xvLXBhcmEtcHJ1ZWJhcy1tZXJtYWNlcm8tMDEyMzQ1Njc4OQ==";
    private static final String OTRO_SECRETO = "b3Ryby1zZWNyZXRvLWRpc3RpbnRvLXBhcmEtcHJ1ZWJhcy1tZXJtYWNlcm8tOTg3NjU0MzIxMA==";

    private final JwtService jwtService = new JwtService(SECRETO, 3_600_000L);

    @Test
    void debeGenerarUnTokenFirmadoConTresPartes() {
        String token = jwtService.generarToken("admin@mermacero.pe", "ADMINISTRADOR");

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void debeExtraerElEmailDelToken() {
        String token = jwtService.generarToken("admin@mermacero.pe", "ADMINISTRADOR");

        assertThat(jwtService.extraerEmail(token)).isEqualTo("admin@mermacero.pe");
    }

    @Test
    void debeIncluirElRolEnLosClaimsDelToken() {
        String token = jwtService.generarToken("caja@mermacero.pe", "CAJERO");

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRETO)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertThat(claims.get("rol", String.class)).isEqualTo("CAJERO");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void debeValidarUnTokenRecienGenerado() {
        String token = jwtService.generarToken("admin@mermacero.pe", "ADMINISTRADOR");

        assertThat(jwtService.esTokenValido(token)).isTrue();
    }

    @Test
    void debeRechazarUnTokenVencido() {
        JwtService conExpiracionPasada = new JwtService(SECRETO, -1_000L);
        String token = conExpiracionPasada.generarToken("admin@mermacero.pe", "ADMINISTRADOR");

        assertThat(jwtService.esTokenValido(token)).isFalse();
        assertThatThrownBy(() -> jwtService.extraerEmail(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void debeRechazarUnTokenFirmadoConOtraClave() {
        String token = new JwtService(OTRO_SECRETO, 3_600_000L).generarToken("admin@mermacero.pe", "ADMINISTRADOR");

        assertThat(jwtService.esTokenValido(token)).isFalse();
    }

    @Test
    void debeRechazarUnTokenMalFormado() {
        assertThat(jwtService.esTokenValido("no-es-un-token")).isFalse();
    }

    @Test
    void debeRechazarUnTokenAlteradoEnElContenido() {
        String token = jwtService.generarToken("admin@mermacero.pe", "ADMINISTRADOR");
        String[] partes = token.split("\\.");
        String alterado = partes[0] + "." + partes[1] + "x." + partes[2];

        assertThat(jwtService.esTokenValido(alterado)).isFalse();
    }

    @Test
    void debeRechazarUnTokenVacioONulo() {
        assertThat(jwtService.esTokenValido("")).isFalse();
        assertThat(jwtService.esTokenValido(null)).isFalse();
    }
}
