package com.saiteja.operations.server;

import java.util.ArrayList;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ServerSpecifications {

    private ServerSpecifications() {
    }

    public static Specification<Server> withFilters(
            String search, ServerEnvironment environment, String region,
            ServerLifecycleStatus lifecycleStatus, Boolean active,
            Integer ownerEmployeeNumber, String departmentNumber) {
        return (root, query, criteriaBuilder) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();

            if (StringUtils.hasText(search)) {
                var pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("hostname")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("operatingSystem")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("region")), pattern)
                ));
            }
            if (environment != null) {
                predicates.add(criteriaBuilder.equal(root.get("environment"), environment));
            }
            if (StringUtils.hasText(region)) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.lower(root.get("region")), region.trim().toLowerCase()));
            }
            if (lifecycleStatus != null) {
                predicates.add(criteriaBuilder.equal(root.get("lifecycleStatus"), lifecycleStatus));
            }
            if (active != null) {
                predicates.add(criteriaBuilder.equal(root.get("active"), active));
            }
            if (ownerEmployeeNumber != null) {
                predicates.add(criteriaBuilder.equal(
                    root.get("owner").get("externalEmployeeNumber"), ownerEmployeeNumber));
            }
            if (StringUtils.hasText(departmentNumber)) {
                predicates.add(criteriaBuilder.equal(
                    root.get("department").get("departmentNumber"),
                    departmentNumber.trim().toLowerCase()));
            }

            return criteriaBuilder.and(
                predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
