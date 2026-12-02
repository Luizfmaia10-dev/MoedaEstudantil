package moedaEstudantil.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArquivoStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void rejeitaImagemMaiorQueCincoMegabytes() {
        var storage = new ArquivoStorageService(tempDir.toString());
        var bytes = new byte[5 * 1024 * 1024 + 1];
        var arquivo = new MockMultipartFile("foto", "grande.png", "image/png", bytes);

        var erro = assertThrows(ResponseStatusException.class, () -> storage.salvarImagem(arquivo));

        assertEquals(413, erro.getStatusCode().value());
    }

    @Test
    void salvaImagemComNomeGeradoEExtensaoPermitida() {
        var storage = new ArquivoStorageService(tempDir.toString());
        var arquivo = new MockMultipartFile("foto", "../../produto.exe", "image/png", new byte[]{1, 2, 3});

        String url = storage.salvarImagem(arquivo);

        assertTrue(url.matches("/uploads/[0-9a-f-]+\\.png"));
        assertTrue(java.nio.file.Files.exists(tempDir.resolve(url.substring("/uploads/".length()))));
    }
}
