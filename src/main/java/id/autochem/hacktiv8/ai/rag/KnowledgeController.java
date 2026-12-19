package id.autochem.hacktiv8.ai.rag;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 10.44
 */
@Tag(name = "6. Asisten SOP (RAG)")
@Validated
@RestController
@RequestMapping("/api/v1/knowledge/documents")
@RequiredArgsConstructor
public class KnowledgeController {

    private static final Set<String> ALLOWED = Set.of("pdf", "docx", "txt", "md");

    private final AccountingPolicyRag rag;

    @Operation(summary = "Ingest dokumen SOP ke knowledge base perusahaan dari token (ADMIN)")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public AccountingPolicyRag.IngestResult ingest(
            @RequestPart("file") MultipartFile file,
            @RequestParam @Pattern(regexp = "[A-Za-z0-9 ._-]{3,120}") String source) throws IOException {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED.contains(ext) || file.isEmpty()) {
            throw new IllegalArgumentException("Hanya file " + ALLOWED + " yang tidak kosong yang diizinkan");
        }
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return name;
            }
        };
        return rag.ingest(resource, source, CurrentUser.get().companyKey());
    }

    @GetMapping
    public List<AccountingPolicyRag.DocumentInfo> list() {
        return rag.documents(CurrentUser.get().companyKey());
    }

    @DeleteMapping("/{source}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable String source) {
        rag.delete(source, CurrentUser.get().companyKey());
    }
}
