package com.saiteja.operations.scanjob;

import java.util.ArrayList;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ScanJobSpecifications {

    private ScanJobSpecifications() {
    }

    public static Specification<ScanJob> withFilters(
            String search, ScanJobStatus status, String departmentNumber,
            Integer requestedByEmployeeNumber, Boolean retry) {
        return (root, query, criteriaBuilder) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();

            if (StringUtils.hasText(search)) {
                var pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("jobReference")), pattern));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(departmentNumber)) {
                predicates.add(criteriaBuilder.equal(
                    root.get("department").get("departmentNumber"),
                    departmentNumber.trim().toLowerCase()));
            }
            if (requestedByEmployeeNumber != null) {
                predicates.add(criteriaBuilder.equal(
                    root.get("requestedBy").get("externalEmployeeNumber"),
                    requestedByEmployeeNumber));
            }
            if (retry != null) {
                predicates.add(retry
                    ? criteriaBuilder.isNotNull(root.get("retryOf"))
                    : criteriaBuilder.isNull(root.get("retryOf")));
            }

            return criteriaBuilder.and(
                predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
