package NE.JAVA.controller;

import NE.JAVA.dto.request.BillGenerateRequest;
import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.BillResponse;
import NE.JAVA.enums.BillStatus;
import NE.JAVA.service.BillService;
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
@RequestMapping(AppConstants.API_V1 + "/bills")
@RequiredArgsConstructor
@Tag(name = "Bills", description = "Bill generation and approval APIs")
@SecurityRequirement(name = "bearerAuth")
public class BillController {

    private final BillService billService;

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','OPERATOR')")
    @Operation(summary = "Generate bill from meter reading")
    public ResponseEntity<ApiResponse<BillResponse>> generate(@Valid @RequestBody BillGenerateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Bill generated", billService.generateBill(request)));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('FINANCE')")
    @Operation(summary = "Approve bill (Finance only)")
    public ResponseEntity<ApiResponse<BillResponse>> approve(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Bill approved", billService.approve(id)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','OPERATOR','CUSTOMER')")
    @Operation(summary = "Get bill by id")
    public ResponseEntity<ApiResponse<BillResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Bill retrieved", billService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','OPERATOR','CUSTOMER')")
    @Operation(summary = "Search bills")
    public ResponseEntity<ApiResponse<Page<BillResponse>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) BillStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Bills retrieved",
                billService.search(keyword, status, customerId, month, year, from, to, pageable)));
    }
}
