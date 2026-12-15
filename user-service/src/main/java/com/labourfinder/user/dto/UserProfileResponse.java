package com.labourfinder.user.dto;

import com.labourfinder.user.client.LabourProfile;

/**
 * Aggregated view: the user account plus, for LABOUR users, the profile fetched from labour-service.
 *
 * @param labourServiceAvailable false when labour-service could not be reached; labourProfile is then null
 */
public record UserProfileResponse(
        UserResponse user,
        LabourProfile labourProfile,
        boolean labourServiceAvailable
) {
}
