package com.mwus.controller;

import static com.mwus.dto.AdminDtos.*;
import static com.mwus.dto.ResourceDtos.*;

import com.mwus.entity.ReportStatus;
import com.mwus.security.AuthenticatedUser;
import com.mwus.service.AdminService;
import com.mwus.service.ResourceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Everything under /api/admin/** is restricted to ROLE_ADMIN in SecurityConfig.
 * Note what is missing on purpose: no endpoint exposes journal text or mood details.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService admin;
    private final ResourceService resources;

    public AdminController(AdminService admin, ResourceService resources) {
        this.admin = admin;
        this.resources = resources;
    }

    @GetMapping("/stats")
    public StatsResponse stats() { return admin.stats(); }

    // ----- users -----
    @GetMapping("/users")
    public List<AdminUserResponse> users() { return admin.listUsers(); }

    @PutMapping("/users/{id}/status")
    public AdminUserResponse setStatus(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                                       @Valid @RequestBody StatusRequest req) {
        return admin.setUserStatus(me.id(), id, req.status());
    }

    // ----- resources -----
    @PostMapping("/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse createResource(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody ResourceRequest req) {
        return resources.create(me.id(), req);
    }

    @PutMapping("/resources/{id}")
    public ResourceResponse updateResource(@PathVariable Long id, @Valid @RequestBody ResourceRequest req) {
        return resources.update(id, req);
    }

    @DeleteMapping("/resources/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
        resources.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ----- moderation -----
    @GetMapping("/posts")
    public List<AdminPostResponse> posts() { return admin.listPosts(); }

    @PutMapping("/posts/{id}/status")
    public AdminPostResponse setPostStatus(@PathVariable Long id, @Valid @RequestBody PostStatusRequest req) {
        return admin.setPostStatus(id, req.status());
    }

    @GetMapping("/reports")
    public List<ReportResponse> reports(@RequestParam(required = false) ReportStatus status) {
        return admin.listReports(status);
    }

    @PutMapping("/reports/{id}/resolve")
    public ReportResponse resolve(@PathVariable Long id, @Valid @RequestBody ResolveReportRequest req) {
        return admin.resolve(id, req.action());
    }
}
