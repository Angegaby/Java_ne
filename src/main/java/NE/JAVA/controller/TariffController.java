package NE.JAVA.controller;

import NE.JAVA.dto.request.TariffRequest;
import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.TariffResponse;
import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.service.TariffService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(AppConstants.API_V1 + "/tariffs")
@RequiredArgsConstructor
@Tag(name = "Tariffs", description = "Tariff configuration APIs")
@SecurityRequirement(name = "bearerAuth")
public class TariffController {

    private final TariffService tariffService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create tariff version")
    public ResponseEntity<ApiResponse<TariffResponse>> create(@Valid @RequestBody TariffRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Tariff created", tariffService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update tariff")
    public ResponseEntity<ApiResponse<TariffResponse>> update(@PathVariable Long id,
                                                             @Valid @RequestBody TariffRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Tariff updated", tariffService.update(id, request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    @Operation(summary = "Get tariff by id")
    public ResponseEntity<ApiResponse<TariffResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Tariff retrieved", tariffService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    @Operation(summary = "Search tariffs")
    public ResponseEntity<ApiResponse<Page<TariffResponse>>> search(
            @RequestParam(required = false) MeterType meterType,
            @RequestParam(required = false) RecordStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Tariffs retrieved",
                tariffService.search(meterType, status, pageable)));
    }
}
