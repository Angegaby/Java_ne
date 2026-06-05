package NE.JAVA.controller;

import NE.JAVA.dto.request.MeterReadingRequest;
import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.MeterReadingCaptureResponse;
import NE.JAVA.dto.response.MeterReadingResponse;
import NE.JAVA.service.MeterReadingService;
import NE.JAVA.util.AppConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping(AppConstants.API_V1 + "/meter-readings")
@RequiredArgsConstructor
@Tag(name = "Meter Readings", description = "Meter reading capture APIs")
@SecurityRequirement(name = "bearerAuth")
public class MeterReadingController {

    private final MeterReadingService meterReadingService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    @Operation(summary = "Capture meter reading and auto-generate bill")
    public ResponseEntity<ApiResponse<MeterReadingCaptureResponse>> capture(
            @Valid @RequestBody MeterReadingRequest request) {
        var result = meterReadingService.capture(request);
        return ResponseEntity.ok(ApiResponse.success("Meter reading captured and bill generated",
                MeterReadingCaptureResponse.builder()
                        .reading(result.reading())
                        .bill(result.bill())
                        .build()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','FINANCE')")
    @Operation(summary = "Get meter reading by id")
    public ResponseEntity<ApiResponse<MeterReadingResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Meter reading retrieved", meterReadingService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','FINANCE')")
    @Operation(summary = "Search meter readings")
    public ResponseEntity<ApiResponse<Page<MeterReadingResponse>>> search(
            @RequestParam(required = false) Long meterId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Meter readings retrieved",
                meterReadingService.search(meterId, month, year, from, to, pageable)));
    }
}
