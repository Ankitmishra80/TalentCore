package com.talentcore.mapper;

import com.talentcore.dto.request.BranchCreateRequest;
import com.talentcore.dto.response.BranchResponse;
import com.talentcore.entity.Branch;
import com.talentcore.entity.Company;

public final class BranchMapper {

    private BranchMapper() {}

    public static Branch toEntity(BranchCreateRequest request, Company company) {
        return Branch.builder()
                .company(company)
                .branchCode(request.getBranchCode())
                .branchName(request.getBranchName())
                .city(request.getCity())
                .state(request.getState())
                .address(request.getAddress())
                .contactNumber(request.getContactNumber())
                .email(request.getEmail())
                .isActive(request.getStatus() != null ? request.getStatus() : true)
                .build();
    }

    public static BranchResponse toResponse(Branch branch, long activeEmployeeCount) {
        return BranchResponse.builder()
                .id(branch.getId())
                .companyId(branch.getCompany() != null ? branch.getCompany().getId() : null)
                .companyName(branch.getCompany() != null ? branch.getCompany().getName() : null)
                .branchCode(branch.getBranchCode())
                .branchName(branch.getBranchName())
                .city(branch.getCity())
                .state(branch.getState())
                .address(branch.getAddress())
                .contactNumber(branch.getContactNumber())
                .email(branch.getEmail())
                .status(branch.getIsActive())
                .activeEmployeeCount(activeEmployeeCount)
                .createdAt(branch.getCreatedAt())
                .updatedAt(branch.getUpdatedAt())
                .build();
    }

    public static BranchResponse toResponse(Branch branch) {
        return toResponse(branch, 0);
    }
}
