package com.talentcore.service.impl;

import com.talentcore.dto.AnnouncementResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.Announcement;
import com.talentcore.entity.Branch;
import com.talentcore.entity.Company;
import com.talentcore.entity.Department;
import com.talentcore.entity.User;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.AnnouncementRepository;
import com.talentcore.repository.BranchRepository;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.DepartmentRepository;
import com.talentcore.repository.UserRepository;
import com.talentcore.service.AnnouncementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public AnnouncementResponse createAnnouncement(Long companyId, Long branchId, Long departmentId,
                                                   String title, String content, String priority,
                                                   LocalDateTime expiresAt, Long createdByUserId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        User user = userRepository.findById(createdByUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Author not found"));

        Branch branch = branchId != null ? branchRepository.findById(branchId).orElse(null) : null;
        Department dept = departmentId != null ? departmentRepository.findById(departmentId).orElse(null) : null;

        Announcement announcement = Announcement.builder()
                .company(company)
                .branch(branch)
                .department(dept)
                .title(title)
                .content(content)
                .priority(priority != null ? priority : "NORMAL")
                .isPublished(true)
                .publishedAt(LocalDateTime.now())
                .expiresAt(expiresAt)
                .createdByUser(user)
                .build();

        return mapToResponse(announcementRepository.save(announcement));
    }

    @Override
    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, String title, String content,
                                                   String priority, Boolean isPublished, LocalDateTime expiresAt) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        if (title != null) a.setTitle(title);
        if (content != null) a.setContent(content);
        if (priority != null) a.setPriority(priority);
        if (isPublished != null) a.setIsPublished(isPublished);
        if (expiresAt != null) a.setExpiresAt(expiresAt);

        return mapToResponse(announcementRepository.save(a));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getActiveAnnouncementsForUser(Long companyId, Long branchId) {
        return announcementRepository.findActiveAnnouncements(companyId, branchId, LocalDateTime.now()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> getAnnouncements(Long companyId, Pageable pageable) {
        Page<Announcement> page = announcementRepository.findByCompanyIdOrderByCreatedAtDesc(companyId, pageable);
        return PageResponse.<AnnouncementResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public void deleteAnnouncement(Long id) {
        announcementRepository.deleteById(id);
    }

    private AnnouncementResponse mapToResponse(Announcement a) {
        return AnnouncementResponse.builder()
                .id(a.getId())
                .companyId(a.getCompany().getId())
                .branchId(a.getBranch() != null ? a.getBranch().getId() : null)
                .branchName(a.getBranch() != null ? a.getBranch().getBranchName() : "All Branches")
                .departmentId(a.getDepartment() != null ? a.getDepartment().getId() : null)
                .departmentName(a.getDepartment() != null ? a.getDepartment().getDepartmentName() : "All Departments")
                .title(a.getTitle())
                .content(a.getContent())
                .priority(a.getPriority())
                .isPublished(a.getIsPublished())
                .publishedAt(a.getPublishedAt())
                .expiresAt(a.getExpiresAt())
                .createdBy(a.getCreatedByUser().getFullName())
                .build();
    }
}
