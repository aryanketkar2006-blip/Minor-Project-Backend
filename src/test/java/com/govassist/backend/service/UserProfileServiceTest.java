
package com.govassist.backend.service;

import com.govassist.backend.entity.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileServiceTest {

    private UserProfileService service;
    private UserProfile profile;

    @BeforeEach
    void setUp() {
        service = new UserProfileService(null);
        profile = new UserProfile();
    }

    @Test
    void emptyProfileShouldReturnZeroPercent() {
        assertEquals(0,
                service.calculateProfileCompletionPercentage(profile));
    }

    @Test
    void answeredFieldsShouldIncreasePercentage() {
        profile.setFullName("Aryan");
        profile.setDateOfBirth(
                java.time.LocalDate.of(2005, 1, 1));

        int percentage =
                service.calculateProfileCompletionPercentage(profile);

        assertTrue(percentage > 0);
        assertTrue(percentage < 100);
    }

    @Test
    void falseAndZeroShouldCountAsAnswered() {
        profile.setBplCardHolder(false);
        profile.setAnnualFamilyIncome(BigDecimal.ZERO);
        profile.setHasDisability(false);
        profile.setFarmer(false);

        int percentage =
                service.calculateProfileCompletionPercentage(profile);

        assertTrue(percentage > 0);
    }

    @Test
    void disabilityFieldsShouldBeIncludedWhenApplicable() {
        profile.setHasDisability(true);

        int incompletePercentage =
                service.calculateProfileCompletionPercentage(profile);

        profile.setDisabilityType("Physical");
        profile.setDisabilityPercentage(40);
        profile.setHasUdidCard(true);

        int completedPercentage =
                service.calculateProfileCompletionPercentage(profile);

        assertTrue(completedPercentage > incompletePercentage);
    }

    @Test
    void farmerFieldsShouldBeIncludedWhenApplicable() {
        profile.setFarmer(true);

        int incompletePercentage =
                service.calculateProfileCompletionPercentage(profile);

        profile.setLandOwnership("Owned");
        profile.setLandAreaInAcres(BigDecimal.ONE);
        profile.setCropsGrown("Wheat");
        profile.setIrrigationType("Canal");

        int completedPercentage =
                service.calculateProfileCompletionPercentage(profile);

        assertTrue(completedPercentage > incompletePercentage);
    }

    @Test
    void fullyCompletedProfileShouldReturnOneHundredPercent() {
        profile.setFullName("Aryan");
        profile.setDateOfBirth(
                java.time.LocalDate.of(2005, 1, 1));
        profile.setGender("Male");
        profile.setMaritalStatus("Single");
        profile.setNationality("Indian");
        profile.setPreferredLanguage("English");

        profile.setMobileNumber("9876543210");
        profile.setPreferredContactMethod("Mobile");
        profile.setState("Madhya Pradesh");
        profile.setDistrict("Bhopal");
        profile.setPinCode("462001");
        profile.setAreaType("Urban");

        profile.setSocialCategory("General");
        profile.setMinorityCommunity(false);
        profile.setAnnualFamilyIncome(BigDecimal.ZERO);
        profile.setBplCardHolder(false);
        profile.setRationCardType("None");
        profile.setHouseholdSize(1);
        profile.setEarningMembers(1);
        profile.setDependants(0);

        profile.setHighestQualification("Graduate");
        profile.setEducationStatus("Completed");
        profile.setEmploymentStatus("Student");
        profile.setOccupation("Student");
        profile.setEmploymentSector("Other");
        profile.setSelfEmployed(false);

        profile.setHasDisability(false);
        profile.setFarmer(false);
        profile.setHousingType("Owned");
        profile.setHasElectricity(true);
        profile.setHasToilet(true);
        profile.setHasDrinkingWater(true);
        profile.setExServiceman(false);
        profile.setPensionBeneficiary(false);

        assertEquals(100,
                service.calculateProfileCompletionPercentage(profile));
    }
}
