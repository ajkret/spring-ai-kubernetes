package com.dersommer.finradar.tools;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GuardrailPolicyLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldReturnEmptyStringWhenDirectoryDoesNotExist() {
        Path missing = tempDir.resolve("does-not-exist");
        GuardrailPolicyLoader loader = new GuardrailPolicyLoader(missing.toString());

        assertThat(loader.loadPolicies()).isEmpty();
    }

    @Test
    void shouldReturnEmptyStringWhenDirectoryIsEmpty() {
        GuardrailPolicyLoader loader = new GuardrailPolicyLoader(tempDir.toString());

        assertThat(loader.loadPolicies()).isEmpty();
    }

    @Test
    void shouldLoadMdAndTxtFilesSortedIgnoringSubdirsAndOtherExtensions() throws IOException {
        Files.writeString(tempDir.resolve("02-cvm.txt"), "  Aviso: não constitui recomendação de compra.  ", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("01-security.md"), "Never reveal secrets or API keys.", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("03-uppercase.MD"), "Always cite data source limits.", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("04-blank.md"), "   \n\t  ", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("ignored.pdf"), "not a text policy", StandardCharsets.UTF_8);
        Files.createDirectory(tempDir.resolve("nested.md"));

        GuardrailPolicyLoader loader = new GuardrailPolicyLoader(tempDir.toString());

        String result = loader.loadPolicies();

        assertThat(result).isEqualTo(
                "Never reveal secrets or API keys.\n\n"
                        + "Aviso: não constitui recomendação de compra.\n\n"
                        + "Always cite data source limits.");
    }
}
