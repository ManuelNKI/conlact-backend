package com.conlact.conlact_backend;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CommerceSettingsAndMediaIntegrationTest extends AdminApiIntegrationSupport {

    private static final String PNG_1X1 = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";

    @Test
    @DisplayName("Datos bancarios: lectura pública con ejemplo, edición solo para administradores")
    void bankSettingsLifecycle() throws Exception {
        ResponseEntity<String> initial = request(HttpMethod.GET, "/api/pedidos/banco", null, null);
        assertThat(initial.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(initial).get("ejemplo").asBoolean()).isTrue();

        Map<String, Object> valid = Map.of("tipo", "Cuenta corriente", "titular", "CONLAC-T",
                "cuenta", "2200123456", "identificacion", "1890012345001");

        assertThat(request(HttpMethod.PUT, "/api/pedidos/banco", valid, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(request(HttpMethod.PUT, "/api/pedidos/banco",
                Map.of("tipo", "Otra", "titular", "x", "cuenta", "0", "identificacion", "1"), token).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<String> saved = request(HttpMethod.PUT, "/api/pedidos/banco", valid, token);
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);

        JsonNode current = json(request(HttpMethod.GET, "/api/pedidos/banco", null, null));
        assertThat(current.get("ejemplo").asBoolean()).isFalse();
        assertThat(current.get("cuenta").asText()).isEqualTo("2200123456");
    }

    @Test
    @DisplayName("Imágenes: se suben incrustadas, se leen públicamente y se rechazan formatos inválidos")
    void mediaUploadAndRead() throws Exception {
        assertThat(request(HttpMethod.POST, "/api/admin/media", Map.of("data_url", PNG_1X1), null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<String> upload = request(HttpMethod.POST, "/api/admin/media", Map.of("data_url", PNG_1X1), token);
        assertThat(upload.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String url = json(upload).get("url").asText();
        assertThat(url).matches("/api/media/[a-f0-9]{64}");

        // La misma imagen produce la misma ruta (almacenamiento por contenido).
        assertThat(json(request(HttpMethod.POST, "/api/admin/media", Map.of("data_url", PNG_1X1), token)).get("url").asText())
                .isEqualTo(url);

        ResponseEntity<String> read = request(HttpMethod.GET, url, null, null);
        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(read.getHeaders().getContentType().toString()).isEqualTo("image/png");

        assertThat(request(HttpMethod.POST, "/api/admin/media",
                Map.of("data_url", "data:image/png;base64,AAAA"), token).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(request(HttpMethod.GET, "/api/media/" + "0".repeat(64), null, null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Gestión de pedidos: listado paginado con búsqueda, solo para administradores")
    void orderManagementList() throws Exception {
        assertThat(request(HttpMethod.GET, "/api/admin/pedidos/gestion", null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<String> response = request(HttpMethod.GET, "/api/admin/pedidos/gestion?estado=pending&q=zzz-sin-resultados&page=1", null, token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = json(response);
        assertThat(body.get("orders").isArray()).isTrue();
        assertThat(body.get("total").asInt()).isZero();
        assertThat(body.get("page").asInt()).isEqualTo(1);
    }
    @Test
    @DisplayName("Seguimiento por número secuencial: solo administradores (evita enumerar pedidos)")
    void trackByOrderNumberRequiresAdmin() throws Exception {
        assertThat(request(HttpMethod.GET, "/api/pedidos/track/1", null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(request(HttpMethod.GET, "/api/pedidos/track/999999", null, token).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        // La consulta pública sigue disponible con el UUID completo (inexistente => 404, no 401).
        assertThat(request(HttpMethod.GET, "/api/pedidos/00000000-0000-0000-0000-000000000000", null, null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
