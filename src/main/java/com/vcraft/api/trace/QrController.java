package com.vcraft.api.trace;

import com.vcraft.domain.model.Batch;
import com.vcraft.domain.service.BatchService;
import com.vcraft.domain.service.QrCodeGenerator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/qr")
@Tag(name = "5. QR Code", description = "Các API truy xuất và tải mã QR lô sản xuất gốm & yêu cầu báo giá")
public class QrController {

    private final BatchService batchService;
    private final QrCodeGenerator qrCodeGenerator;
    private final String frontendUrl;

    public QrController(BatchService batchService,
                        QrCodeGenerator qrCodeGenerator,
                        @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.batchService = batchService;
        this.qrCodeGenerator = qrCodeGenerator;
        this.frontendUrl = frontendUrl;
    }

    @GetMapping("/{batchId}")
    @Operation(summary = "Lấy đường dẫn ảnh mã QR Code của lô sản xuất")
    public ResponseEntity<Map<String, String>> getQrCode(@PathVariable UUID batchId) {
        Batch batch = batchService.ensureQrCode(batchId);
        return ResponseEntity.ok(Map.of(
                "batchId", batch.id().toString(),
                "qrCodeUrl", batch.qrCodeUrl() != null ? batch.qrCodeUrl() : "",
                "downloadUrl", batch.qrCodeUrl() != null ? batch.qrCodeUrl() : ""
        ));
    }

    @GetMapping("/quote/{quoteId}")
    @Operation(summary = "Sinh và lấy mã QR Code theo dõi tiến trình yêu cầu báo giá")
    public ResponseEntity<Map<String, String>> getQuoteQrCode(@PathVariable UUID quoteId) {
        String traceUrl = frontendUrl + "/quote/" + quoteId;
        String qrUrl = qrCodeGenerator.generateQrCode(traceUrl, "qr_quote_" + quoteId);
        return ResponseEntity.ok(Map.of(
                "batchId", quoteId.toString(),
                "qrCodeUrl", qrUrl != null ? qrUrl : "",
                "downloadUrl", qrUrl != null ? qrUrl : ""
        ));
    }
}
