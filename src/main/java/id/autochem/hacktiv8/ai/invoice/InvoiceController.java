package id.autochem.hacktiv8.ai.invoice;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 11.45
 */
@Tag(name = "8. Use Case: Faktur, Tiket, Variance")
@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceIntakeService intake;

    @Operation(summary = "UC1: upload faktur (PNG/JPEG) -> ekstraksi AI -> validasi -> jurnal DRAFT + daftar masalah")
    @PostMapping(value = "/intake", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public IntakeResult intake(@RequestPart("scan") MultipartFile scan) throws IOException {
        String name = scan.getOriginalFilename() == null ? "faktur" : scan.getOriginalFilename();
        return intake.intake(CurrentUser.get(), name, scan.getContentType(), scan.getBytes());
    }
}
