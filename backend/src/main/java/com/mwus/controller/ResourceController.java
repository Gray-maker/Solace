package com.mwus.controller;

import static com.mwus.dto.ResourceDtos.*;

import com.mwus.entity.ResourceCategory;
import com.mwus.service.ResourceService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Read-only for students. Creating/editing/deleting lives under /api/admin/resources. */
@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resources;

    public ResourceController(ResourceService resources) { this.resources = resources; }

    @GetMapping
    public List<ResourceResponse> list(@RequestParam(required = false) ResourceCategory category) {
        return resources.list(category);
    }

    @GetMapping("/{id}")
    public ResourceResponse get(@PathVariable Long id) {
        return resources.get(id);
    }
}
