package com.mwus.service;

import static com.mwus.dto.ResourceDtos.*;

import com.mwus.entity.*;
import com.mwus.exception.ResourceNotFoundException;
import com.mwus.repository.WellnessResourceRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Wellness resource library. Reading is open to any logged-in user; writing is admin-only (enforced in SecurityConfig). */
@Service
public class ResourceService {

    private final WellnessResourceRepository resources;

    public ResourceService(WellnessResourceRepository resources) { this.resources = resources; }

    public List<ResourceResponse> list(ResourceCategory category) {
        List<WellnessResource> found = category == null
                ? resources.findAllByOrderByCreatedAtDesc()
                : resources.findByCategoryOrderByCreatedAtDesc(category);
        return found.stream().map(ResourceResponse::from).toList();
    }

    public ResourceResponse get(Long id) {
        return ResourceResponse.from(find(id));
    }

    public ResourceResponse create(Long adminId, ResourceRequest req) {
        WellnessResource r = new WellnessResource();
        apply(r, req);
        r.setCreatedBy(adminId);
        return ResourceResponse.from(resources.save(r));
    }

    public ResourceResponse update(Long id, ResourceRequest req) {
        WellnessResource r = find(id);
        apply(r, req);
        return ResourceResponse.from(resources.save(r));
    }

    public void delete(Long id) {
        resources.delete(find(id));
    }

    private void apply(WellnessResource r, ResourceRequest req) {
        r.setTitle(req.title().trim());
        r.setCategory(req.category());
        r.setDescription(req.description().trim());
        r.setContent(req.content());
    }

    private WellnessResource find(Long id) {
        return resources.findById(id).orElseThrow(() -> new ResourceNotFoundException("Resource not found."));
    }
}
