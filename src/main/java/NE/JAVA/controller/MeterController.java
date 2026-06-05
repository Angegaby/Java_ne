package NE.JAVA.controller;

import NE.JAVA.dto.request.MeterRequest;
import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.MeterResponse;
import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.service.MeterService;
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
@RequestMapping(AppConstants.API_V1 + "/meters")
@RequiredArgsConstructor
@Tag(name = "Meters", description = "Meter management APIs")
@SecurityRequirement(name = "bearerAuth")
public class MeterController {

    private final MeterService meterService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    @Operation(summary = "Create meter")
    public ResponseEntity<ApiResponse<MeterResponse>> create(@Valid @RequestBody MeterRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Meter created", meterService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    @Operation(summary = "Update meter")
    public ResponseEntity<ApiResponse<MeterResponse>> update(@PathVariable Long id,
                                                           @Valid @RequestBody MeterRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Meter updated", meterService.update(id, request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','FINANCE','CUSTOMER')")
    @Operation(summary = "Get meter by id")
    public ResponseEntity<ApiResponse<MeterResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Meter retrieved", meterService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','FINANCE','CUSTOMER')")
    @Operation(summary = "Search meters")
    public ResponseEntity<ApiResponse<Page<MeterResponse>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) MeterStatus status,
            @RequestParam(required = false) MeterType meterType,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Meters retrieved",
                meterService.search(keyword, status, meterType, customerId, from, to, pageable)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete meter")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        meterService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Meter deleted"));
    }
}
