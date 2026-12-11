package com.agdi.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import com.agdi.dto.request.ChangeRequestInput;
import com.agdi.model.entity.ChangeRequest;
import com.agdi.dto.response.ChangeResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.ChangeMapper;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.Branch;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.enums.RequestType;
import com.agdi.model.enums.ReviewStatus;
import com.agdi.repository.BranchRepository;
import com.agdi.repository.ChangeRequestRepository;
import com.agdi.repository.MembershipPackageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ChangeService {
    private final ChangeRequestRepository requests;
    private final Profiles profiles;
    private final BranchRepository branches;
    private final MembershipPackageRepository packages;
    private final Clock clock;

    ChangeService(ChangeRequestRepository requests, Profiles profiles, BranchRepository branches,
                  MembershipPackageRepository packages, Clock clock) {
        this.requests = requests;
        this.profiles = profiles;
        this.branches = branches;
        this.packages = packages;
        this.clock = clock;
    }

    public List<ChangeResponse.Request> own(Long clientId) {
        return requests.findByClientIdOrderByIdDesc(clientId).stream().map(ChangeMapper::toRequest).toList();
    }

    public List<ChangeResponse.Request> list(ReviewStatus status) {
        List<ChangeRequest> result = status == null ? requests.findAllByOrderByIdDesc() : requests.findByStatusOrderByIdDesc(status);
        return result.stream().map(ChangeMapper::toRequest).toList();
    }

    @Transactional
    public ChangeResponse.Request submit(Long clientId, ChangeRequestInput.Create input) {
        ClientProfile client = profiles.lockClient(clientId);
        if (requests.existsByClientIdAndRequestTypeAndStatus(clientId, input.type(), ReviewStatus.PENDING)) {
            throw ApiErrors.conflict("A request of this type is already pending");
        }
        Account account = profiles.account(clientId);
        validateTarget(client, account, input.type(), input.targetId());
        ChangeRequest change = new ChangeRequest();
        change.clientId = clientId;
        change.requestType = input.type();
        switch (input.type()) {
            case BRANCH -> change.targetBranchId = input.targetId();
            case MEMBERSHIP -> change.targetPackageId = input.targetId();
        }
        change.details = input.details().strip();
        change.requestedOn = LocalDate.now(clock);
        change.status = ReviewStatus.PENDING;
        return ChangeMapper.toRequest(requests.save(change));
    }

    @Transactional
    public ChangeResponse.Request review(Long reviewerId, Long requestId, ChangeRequestInput.Review input) {
        ChangeRequest change = requests.lockById(requestId).orElseThrow(() -> ApiErrors.notFound("Change request"));
        if (change.status != ReviewStatus.PENDING) {
            throw ApiErrors.conflict("The request has already been reviewed");
        }

        ClientProfile client = profiles.lockClient(change.clientId);
        if (input.approved()) {
            Account account = profiles.account(change.clientId);
            Long target = change.requestType == RequestType.BRANCH ? change.targetBranchId : change.targetPackageId;
            validateTarget(client, account, change.requestType, target);
            switch (change.requestType) {
                case BRANCH -> account.branchId = change.targetBranchId;
                case MEMBERSHIP -> client.packageId = change.targetPackageId;
            }
        }
        change.status = input.approved() ? ReviewStatus.APPROVED : ReviewStatus.REJECTED;
        change.reviewedById = reviewerId;
        change.reviewedOn = LocalDate.now(clock);
        change.reviewNotes = input.notes() == null ? null : input.notes().strip();
        return ChangeMapper.toRequest(change);
    }

    private void validateTarget(ClientProfile client, Account account, RequestType type, Long target) {
        switch (type) {
            case BRANCH -> {
                if (!branches.existsById(target)) {
                    throw ApiErrors.notFound("Branch");
                }
                if (target.equals(account.branchId)) {
                    throw ApiErrors.conflict("The client already belongs to this branch");
                }
            }
            case MEMBERSHIP -> {
                packages.findById(target).filter(plan -> plan.available)
                        .orElseThrow(() -> ApiErrors.notFound("Available membership package"));
                if (target.equals(client.packageId)) {
                    throw ApiErrors.conflict("The client already has this membership package");
                }
            }
        }
    }
}
