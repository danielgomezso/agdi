package com.agdi.mapper;

import com.agdi.dto.response.AdministrationResponse;
import com.agdi.model.entity.Account;

public final class AdministrationMapper {
    private AdministrationMapper() {
    }

    public static AdministrationResponse.Staff toStaff(Account account) {
        return new AdministrationResponse.Staff(account.id, account.firstName, account.lastName, account.email, account.role.code,
                account.staffBranchIds(), account.enabled);
    }
}
