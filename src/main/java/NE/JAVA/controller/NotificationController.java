package NE.JAVA.controller;

import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.NotificationResponse;
import NE.JAVA.enums.NotificationStatus;
import NE.JAVA.service.NotificationService;
import NE.JAVA.util.AppConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST API for customer notifications (bill alerts, payment confirmations).
 * PENDING = queued; SENT = emailed to customer.
 */
@RestController
@RequestMapping(AppConstants.API_V1 + "/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification APIs")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','CUSTOMER')")
    @Operation(summary = "Get notification by id")
    public ResponseEntity<ApiResponse<NotificationResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Notification retrieved", notificationService.getById(id)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','CUSTOMER')")
    @Operation(summary = "Search notifications",
            description = "Leave sort empty. PENDING = not emailed yet; SENT = emailed.")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> search(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) NotificationStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Notifications retrieved",
                notificationService.search(customerId, status, pageable)));
    }

    @PatchMapping("/{id}/send")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    @Operation(summary = "Resend notification email and mark as SENT")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsSent(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Notification sent", notificationService.markAsSent(id)));
    }
}
