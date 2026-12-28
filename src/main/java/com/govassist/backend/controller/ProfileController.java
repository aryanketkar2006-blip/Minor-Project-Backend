
package com.govassist.backend.controller;

import com.govassist.backend.dto.ProfileResponse;
import com.govassist.backend.dto.UpdateProfileRequest;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.service.UserProfileService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserProfileService userProfileService;

    public ProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    /**
     * Returns the authenticated user's complete profile
     * along with its completion percentage.
     */
    @GetMapping
    public ResponseEntity<ProfileResponse> get(
            @AuthenticationPrincipal Jwt jwt) {

        UserProfile profile = userProfileService.getOrCreate(jwt);

        int completionPercentage =
                userProfileService.calculateProfileCompletionPercentage(profile);

        return ResponseEntity.ok(
                ProfileResponse.from(profile, completionPercentage)
        );
    }

    /**
     * Updates the authenticated user's profile.
     * At least one updatable field must be provided.
     */
    @PutMapping
    public ResponseEntity<ProfileResponse> update(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        boolean hasUpdate =
                request.getName() != null ||
                        request.getEmail() != null ||
                        request.getDateOfBirth() != null ||
                        request.getGender() != null ||
                        request.getMaritalStatus() != null ||
                        request.getNationality() != null ||
                        request.getPreferredLanguage() != null ||
                        request.getMobileNumber() != null ||
                        request.getAlternateMobileNumber() != null ||
                        request.getPreferredContactMethod() != null ||
                        request.getState() != null ||
                        request.getDistrict() != null ||
                        request.getCity() != null ||
                        request.getVillage() != null ||
                        request.getTehsil() != null ||
                        request.getBlock() != null ||
                        request.getPinCode() != null ||
                        request.getAreaType() != null ||
                        request.getAddress() != null ||
                        request.getSocialCategory() != null ||
                        request.getCategorySubgroup() != null ||
                        request.getMinorityCommunity() != null ||
                        request.getAnnualFamilyIncome() != null ||
                        request.getPersonalAnnualIncome() != null ||
                        request.getBplCardHolder() != null ||
                        request.getRationCardType() != null ||
                        request.getHouseholdSize() != null ||
                        request.getEarningMembers() != null ||
                        request.getDependants() != null ||
                        request.getChildrenCount() != null ||
                        request.getElderlyMembers() != null ||
                        request.getFamilyType() != null ||
                        request.getHighestQualification() != null ||
                        request.getEducationStatus() != null ||
                        request.getCourseOrStream() != null ||
                        request.getInstitutionType() != null ||
                        request.getEmploymentStatus() != null ||
                        request.getOccupation() != null ||
                        request.getEmploymentSector() != null ||
                        request.getSelfEmployed() != null ||
                        request.getSkills() != null ||
                        request.getHasDisability() != null ||
                        request.getDisabilityType() != null ||
                        request.getDisabilityPercentage() != null ||
                        request.getHasUdidCard() != null ||
                        request.getWidowOrWidower() != null ||
                        request.getSingleParent() != null ||
                        request.getOrphan() != null ||
                        request.getHomeless() != null ||
                        request.getFarmer() != null ||
                        request.getLandOwnership() != null ||
                        request.getLandAreaInAcres() != null ||
                        request.getCropsGrown() != null ||
                        request.getIrrigationType() != null ||
                        request.getHousingType() != null ||
                        request.getHasElectricity() != null ||
                        request.getHasToilet() != null ||
                        request.getHasDrinkingWater() != null ||
                        request.getExServiceman() != null ||
                        request.getPensionBeneficiary() != null ||
                        request.getRegisteredUnorganisedWorker() != null ||
                        request.getIncomeCertificateAvailable() != null ||
                        request.getCasteCertificateAvailable() != null ||
                        request.getDomicileCertificateAvailable() != null ||
                        request.getDisabilityCertificateAvailable() != null ||
                        request.getRationCardAvailable() != null;

        if (!hasUpdate) {
            throw new IllegalArgumentException(
                    "At least one profile field must be provided."
            );
        }

        UserProfile current = userProfileService.getOrCreate(jwt);

        UserProfile updated = userProfileService.update(
                current.getId(),
                request
        );

        int completionPercentage =
                userProfileService.calculateProfileCompletionPercentage(updated);

        return ResponseEntity.ok(
                ProfileResponse.from(updated, completionPercentage)
        );
    }
}
