package com.agdi;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ChangeService {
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

    List<ChangeDtos.Request> own(Long clientId) {
        return requests.findByClientIdOrderByIdDesc(clientId).stream().map(ChangeDtos.Request::of).toList();
    }

    List<ChangeDtos.Request> list(ReviewStatus status) {
        List<ChangeRequest> result = status == null ? requests.findAllByOrderByIdDesc() : requests.findByStatusOrderByIdDesc(status);
        return result.stream().map(ChangeDtos.Request::of).toList();
    }

    @Transactional
    ChangeDtos.Request submit(Long clientId, ChangeDtos.Create input) {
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
        return ChangeDtos.Request.of(requests.save(change));
    }

    @Transactional
    ChangeDtos.Request review(Long reviewerId, Long requestId, ChangeDtos.Review input) {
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
        return ChangeDtos.Request.of(change);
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
