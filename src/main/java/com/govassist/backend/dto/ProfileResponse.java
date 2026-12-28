
package com.govassist.backend.dto;

import com.govassist.backend.entity.UserProfile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Complete profile information for the authenticated user.
 */
public record ProfileResponse(

        UUID id,
        String name,
        String email,

        // Basic information
        LocalDate dateOfBirth,
        String gender,
        String maritalStatus,
        String nationality,
        String preferredLanguage,

        // Contact information
        String mobileNumber,
        String alternateMobileNumber,
        String preferredContactMethod,

        // Address information
        String state,
        String district,
        String city,
        String village,
        String tehsil,
        String block,
        String pinCode,
        String areaType,
        String address,

        // Social background
        String socialCategory,
        String categorySubgroup,
        Boolean minorityCommunity,

        // Economic information
        BigDecimal annualFamilyIncome,
        BigDecimal personalAnnualIncome,
        Boolean bplCardHolder,
        String rationCardType,

        // Family information
        Integer householdSize,
        Integer earningMembers,
        Integer dependants,
        Integer childrenCount,
        Integer elderlyMembers,
        String familyType,

        // Education information
        String highestQualification,
        String educationStatus,
        String courseOrStream,
        String institutionType,

        // Employment information
        String employmentStatus,
        String occupation,
        String employmentSector,
        Boolean selfEmployed,
        String skills,

        // Disability and special circumstances
        Boolean hasDisability,
        String disabilityType,
        Integer disabilityPercentage,
        Boolean hasUdidCard,
        Boolean widowOrWidower,
        Boolean singleParent,
        Boolean orphan,
        Boolean homeless,

        // Agriculture information
        Boolean farmer,
        String landOwnership,
        BigDecimal landAreaInAcres,
        String cropsGrown,
        String irrigationType,

        // Housing information
        String housingType,
        Boolean hasElectricity,
        Boolean hasToilet,
        Boolean hasDrinkingWater,

        // Other eligibility information
        Boolean exServiceman,
        Boolean pensionBeneficiary,
        Boolean registeredUnorganisedWorker,

        // Document availability
        Boolean incomeCertificateAvailable,
        Boolean casteCertificateAvailable,
        Boolean domicileCertificateAvailable,
        Boolean disabilityCertificateAvailable,
        Boolean rationCardAvailable,

        // Profile progress
        Boolean profileCompleted,
        Integer profileCompletionPercentage,

        // Timestamps
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    /**
     * Maps a UserProfile entity to its response.
     */
    public static ProfileResponse from(
            UserProfile profile,
            int profileCompletionPercentage) {

        return new ProfileResponse(
                profile.getId(),
                profile.getFullName(),
                profile.getEmail(),

                profile.getDateOfBirth(),
                profile.getGender(),
                profile.getMaritalStatus(),
                profile.getNationality(),
                profile.getPreferredLanguage(),

                profile.getMobileNumber(),
                profile.getAlternateMobileNumber(),
                profile.getPreferredContactMethod(),

                profile.getState(),
                profile.getDistrict(),
                profile.getCity(),
                profile.getVillage(),
                profile.getTehsil(),
                profile.getBlock(),
                profile.getPinCode(),
                profile.getAreaType(),
                profile.getAddress(),

                profile.getSocialCategory(),
                profile.getCategorySubgroup(),
                profile.getMinorityCommunity(),

                profile.getAnnualFamilyIncome(),
                profile.getPersonalAnnualIncome(),
                profile.getBplCardHolder(),
                profile.getRationCardType(),

                profile.getHouseholdSize(),
                profile.getEarningMembers(),
                profile.getDependants(),
                profile.getChildrenCount(),
                profile.getElderlyMembers(),
                profile.getFamilyType(),

                profile.getHighestQualification(),
                profile.getEducationStatus(),
                profile.getCourseOrStream(),
                profile.getInstitutionType(),

                profile.getEmploymentStatus(),
                profile.getOccupation(),
                profile.getEmploymentSector(),
                profile.getSelfEmployed(),
                profile.getSkills(),

                profile.getHasDisability(),
                profile.getDisabilityType(),
                profile.getDisabilityPercentage(),
                profile.getHasUdidCard(),
                profile.getWidowOrWidower(),
                profile.getSingleParent(),
                profile.getOrphan(),
                profile.getHomeless(),

                profile.getFarmer(),
                profile.getLandOwnership(),
                profile.getLandAreaInAcres(),
                profile.getCropsGrown(),
                profile.getIrrigationType(),

                profile.getHousingType(),
                profile.getHasElectricity(),
                profile.getHasToilet(),
                profile.getHasDrinkingWater(),

                profile.getExServiceman(),
                profile.getPensionBeneficiary(),
                profile.getRegisteredUnorganisedWorker(),

                profile.getIncomeCertificateAvailable(),
                profile.getCasteCertificateAvailable(),
                profile.getDomicileCertificateAvailable(),
                profile.getDisabilityCertificateAvailable(),
                profile.getRationCardAvailable(),

                profile.getProfileCompleted(),
                profileCompletionPercentage,

                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
