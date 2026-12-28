
package com.govassist.backend.service;

import com.govassist.backend.dto.UpdateProfileRequest;
import com.govassist.backend.entity.UserProfile;
import com.govassist.backend.exception.InvalidTokenClaimsException;
import com.govassist.backend.exception.ResourceAccessDeniedException;
import com.govassist.backend.exception.ResourceConflictException;
import com.govassist.backend.repository.UserProfileRepository;
import com.govassist.backend.util.TextUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserProfileService {

    private static final Logger log =
            LoggerFactory.getLogger(UserProfileService.class);

    private static final int MAX_NAME_LENGTH = 100;

    private static final String PLACEHOLDER_EMAIL_DOMAIN =
            "@no-email.invalid";

    private final UserProfileRepository userProfileRepository;

    public UserProfileService(
            UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    public Optional<UserProfile> findById(UUID userId) {
        return userProfileRepository.findById(userId);
    }

    public Optional<UserProfile> findByEmail(String email) {
        return userProfileRepository.findByEmail(email);
    }

    public UserProfile save(UserProfile userProfile) {
        return userProfileRepository.save(userProfile);
    }

    /**
     * Returns the authenticated user's profile.
     * Creates a profile on first login if one does not exist.
     *
     * User identity always comes from the verified JWT subject.
     */
    public UserProfile getOrCreate(Jwt jwt) {

        UUID userId = parseUserId(jwt);

        Optional<UserProfile> existing =
                userProfileRepository.findById(userId);

        if (existing.isPresent()) {
            return existing.get();
        }

        String email = normaliseEmail(
                jwt.getClaimAsString("email"));

        String name = extractName(jwt);

        try {

            return userProfileRepository.saveAndFlush(
                    newProfile(
                            userId,
                            email != null
                                    ? email
                                    : placeholderEmail(userId),
                            name
                    )
            );

        } catch (DataIntegrityViolationException ex) {

            Optional<UserProfile> raced =
                    userProfileRepository.findById(userId);

            if (raced.isPresent()) {
                return raced.get();
            }

            log.warn(
                    "E-mail from token is already used by another profile; "
                            + "creating profile {} with a placeholder e-mail",
                    userId
            );

            return userProfileRepository.saveAndFlush(
                    newProfile(
                            userId,
                            placeholderEmail(userId),
                            name
                    )
            );
        }
    }

    /**
     * Updates the authenticated user's profile.
     *
     * Null fields are ignored, allowing gradual profile completion.
     */
    public UserProfile update(
            UUID userId,
            UpdateProfileRequest request) {

        UserProfile profile = userProfileRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceAccessDeniedException(
                                "Profile not found for the authenticated user."
                        )
                );

        // Update name separately.
        if (request.getName() != null) {

            String cleaned = TextUtils.blankToNull(request.getName());

            if (cleaned == null) {
                throw new IllegalArgumentException(
                        "name must not be blank."
                );
            }

            profile.setFullName(
                    TextUtils.truncate(cleaned, MAX_NAME_LENGTH)
            );
        }

        // Handle email separately to preserve uniqueness checks.
        if (request.getEmail() != null) {

            String cleaned = normaliseEmail(request.getEmail());

            if (cleaned == null) {
                throw new IllegalArgumentException(
                        "email must not be blank."
                );
            }

            userProfileRepository.findByEmail(cleaned)
                    .filter(other -> !other.getId().equals(userId))
                    .ifPresent(other -> {
                        throw new ResourceConflictException(
                                "That e-mail address is already in use."
                        );
                    });

            profile.setEmail(cleaned);
        }

        // Copy matching, non-null properties from the request.
        BeanWrapper source = new BeanWrapperImpl(request);
        BeanWrapper target = new BeanWrapperImpl(profile);

        for (var descriptor : source.getPropertyDescriptors()) {

            String propertyName = descriptor.getName();

            if (propertyName.equals("class")
                    || propertyName.equals("name")
                    || propertyName.equals("email")
                    || propertyName.equals("profileCompleted")) {
                continue;
            }

            if (!target.isWritableProperty(propertyName)) {
                continue;
            }

            Object value = source.getPropertyValue(propertyName);

            if (value == null) {
                continue;
            }

            if (value instanceof String text) {
                value = TextUtils.blankToNull(text);

                if (value == null) {
                    continue;
                }
            }

            target.setPropertyValue(propertyName, value);
        }

        // Completion status is calculated by the backend.
        int percentage = calculateProfileCompletionPercentage(profile);

        profile.setProfileCompleted(percentage == 100);

        try {

            return userProfileRepository.saveAndFlush(profile);

        } catch (DataIntegrityViolationException ex) {

            throw new ResourceConflictException(
                    "That e-mail address is already in use."
            );
        }
    }

    /**
     * Calculates profile completion from the information provided.
     *
     * Five sections contribute equally:
     * Basic information, contact/address, background,
     * education/employment, and additional circumstances.
     *
     * This method treats false and zero as answered values.
     */
    public int calculateProfileCompletionPercentage(
            UserProfile profile) {

        int totalAnswered = 0;
        int totalApplicable = 0;

        // Section 1: Basic information
        Object[] basicFields = {
                profile.getFullName(),
                profile.getDateOfBirth(),
                profile.getGender(),
                profile.getMaritalStatus(),
                profile.getNationality(),
                profile.getPreferredLanguage()
        };

        totalAnswered += countAnswered(basicFields);
        totalApplicable += basicFields.length;

        // Section 2: Contact and address
        Object[] contactFields = {
                profile.getMobileNumber(),
                profile.getPreferredContactMethod(),
                profile.getState(),
                profile.getDistrict(),
                profile.getPinCode(),
                profile.getAreaType()
        };

        totalAnswered += countAnswered(contactFields);
        totalApplicable += contactFields.length;

        // Section 3: Social, economic and family background
        Object[] backgroundFields = {
                profile.getSocialCategory(),
                profile.getMinorityCommunity(),
                profile.getAnnualFamilyIncome(),
                profile.getBplCardHolder(),
                profile.getRationCardType(),
                profile.getHouseholdSize(),
                profile.getEarningMembers(),
                profile.getDependants()
        };

        totalAnswered += countAnswered(backgroundFields);
        totalApplicable += backgroundFields.length;

        // Section 4: Education and employment
        Object[] educationEmploymentFields = {
                profile.getHighestQualification(),
                profile.getEducationStatus(),
                profile.getEmploymentStatus(),
                profile.getOccupation(),
                profile.getEmploymentSector(),
                profile.getSelfEmployed()
        };

        totalAnswered += countAnswered(educationEmploymentFields);
        totalApplicable += educationEmploymentFields.length;

        // Section 5: Additional circumstances
        Object[] additionalFields = {
                profile.getHasDisability(),
                profile.getFarmer(),
                profile.getHousingType(),
                profile.getHasElectricity(),
                profile.getHasToilet(),
                profile.getHasDrinkingWater(),
                profile.getExServiceman(),
                profile.getPensionBeneficiary()
        };

        totalAnswered += countAnswered(additionalFields);
        totalApplicable += additionalFields.length;

        // Disability details are applicable only when the user
        // has explicitly answered yes to having a disability.
        if (Boolean.TRUE.equals(profile.getHasDisability())) {

            Object[] disabilityFields = {
                    profile.getDisabilityType(),
                    profile.getDisabilityPercentage(),
                    profile.getHasUdidCard()
            };

            totalAnswered += countAnswered(disabilityFields);
            totalApplicable += disabilityFields.length;
        }

        // Agriculture details are applicable only to farmers.
        if (Boolean.TRUE.equals(profile.getFarmer())) {

            Object[] agricultureFields = {
                    profile.getLandOwnership(),
                    profile.getLandAreaInAcres(),
                    profile.getCropsGrown(),
                    profile.getIrrigationType()
            };

            totalAnswered += countAnswered(agricultureFields);
            totalApplicable += agricultureFields.length;
        }

        if (totalApplicable == 0) {
            return 0;
        }

        return (int) Math.round(
                (totalAnswered * 100.0) / totalApplicable
        );
    }

    /**
     * Counts non-null, non-blank values.
     * Boolean false and numeric zero count as answered.
     */
    private int countAnswered(Object[] fields) {

        int count = 0;

        for (Object field : fields) {

            if (field == null) {
                continue;
            }

            if (field instanceof String text && text.isBlank()) {
                continue;
            }

            count++;
        }

        return count;
    }

    private static UserProfile newProfile(
            UUID userId,
            String email,
            String name) {

        UserProfile profile = new UserProfile();

        profile.setId(userId);
        profile.setEmail(email);
        profile.setFullName(name);

        return profile;
    }

    private static UUID parseUserId(Jwt jwt) {

        String subject = jwt == null ? null : jwt.getSubject();

        if (subject == null || subject.isBlank()) {
            throw new InvalidTokenClaimsException(
                    "Token has no subject."
            );
        }

        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            throw new InvalidTokenClaimsException(
                    "Token subject is not a valid user id."
            );
        }
    }

    private static String placeholderEmail(UUID userId) {
        return userId + PLACEHOLDER_EMAIL_DOMAIN;
    }

    private static String normaliseEmail(String email) {

        String cleaned = TextUtils.blankToNull(email);

        return cleaned == null
                ? null
                : cleaned.toLowerCase(Locale.ROOT);
    }

    /**
     * Supabase may provide a display name in user_metadata.full_name
     * or user_metadata.name.
     */
    private static String extractName(Jwt jwt) {

        String name = null;

        try {

            Map<String, Object> metadata =
                    jwt.getClaimAsMap("user_metadata");

            if (metadata != null) {

                name = asString(metadata.get("full_name"));

                if (name == null) {
                    name = asString(metadata.get("name"));
                }
            }

        } catch (RuntimeException ex) {

            name = null;
        }

        if (name == null) {
            name = TextUtils.blankToNull(
                    jwt.getClaimAsString("name")
            );
        }

        return TextUtils.truncate(name, MAX_NAME_LENGTH);
    }

    private static String asString(Object value) {

        return value instanceof String text
                ? TextUtils.blankToNull(text)
                : null;
    }
}
