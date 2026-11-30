package com.hiresync.service;

import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;

/**
 * Service interface handling authentication and registration operations.
 */
public interface AuthService {

    /**
     * Registers a new candidate user.
     *
     * @param request the registration request containing credentials and user details
     * @return summary response of the registered user
     * @throws com.hiresync.exception.ApiException with HttpStatus.CONFLICT if email already exists
     */
    UserSummaryResponse register(RegisterRequest request);
}
