
package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public class UpdateProfileRequest {

    @Size(max = 100, message = "Name cannot exceed 100 characters.")
    private String name;

    @Email(message = "Email must be a valid email address.")
    @Size(max = 254, message = "Email cannot exceed 254 characters.")
    private String email;

    // Basic information
    private LocalDate dateOfBirth;
    private String gender;
    private String maritalStatus;
    private String nationality;
    private String preferredLanguage;

    // Contact information
    @Size(max = 15)
    private String mobileNumber;

    @Size(max = 15)
    private String alternateMobileNumber;

    private String preferredContactMethod;

    // Address information
    private String state;
    private String district;
    private String city;
    private String village;
    private String tehsil;
    private String block;
    private String pinCode;
    private String areaType;
    private String address;

    // Social background
    private String socialCategory;
    private String categorySubgroup;
    private Boolean minorityCommunity;

    // Economic information
    @Min(0)
    private BigDecimal annualFamilyIncome;

    @Min(0)
    private BigDecimal personalAnnualIncome;

    private Boolean bplCardHolder;
    private String rationCardType;

    // Family information
    @Min(1)
    private Integer householdSize;

    @Min(0)
    private Integer earningMembers;

    @Min(0)
    private Integer dependants;

    @Min(0)
    private Integer childrenCount;

    @Min(0)
    private Integer elderlyMembers;

    private String familyType;

    // Education information
    private String highestQualification;
    private String educationStatus;
    private String courseOrStream;
    private String institutionType;

    // Employment information
    private String employmentStatus;
    private String occupation;
    private String employmentSector;
    private Boolean selfEmployed;

    @Size(max = 500)
    private String skills;

    // Disability and special circumstances
    private Boolean hasDisability;
    private String disabilityType;

    @Min(0)
    @Max(100)
    private Integer disabilityPercentage;

    private Boolean hasUdidCard;
    private Boolean widowOrWidower;
    private Boolean singleParent;
    private Boolean orphan;
    private Boolean homeless;

    // Agriculture information
    private Boolean farmer;
    private String landOwnership;

    @Min(0)
    private BigDecimal landAreaInAcres;

    private String cropsGrown;
    private String irrigationType;

    // Housing information
    private String housingType;
    private Boolean hasElectricity;
    private Boolean hasToilet;
    private Boolean hasDrinkingWater;

    // Other eligibility information
    private Boolean exServiceman;
    private Boolean pensionBeneficiary;
    private Boolean registeredUnorganisedWorker;

    // Document availability
    private Boolean incomeCertificateAvailable;
    private Boolean casteCertificateAvailable;
    private Boolean domicileCertificateAvailable;
    private Boolean disabilityCertificateAvailable;
    private Boolean rationCardAvailable;

    // Profile progress
    private Boolean profileCompleted;

    // Constructors

    public UpdateProfileRequest() {
    }

    // Retained for compatibility with existing tests and code.
    public UpdateProfileRequest(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // Getters and setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getMaritalStatus() {
        return maritalStatus;
    }

    public void setMaritalStatus(String maritalStatus) {
        this.maritalStatus = maritalStatus;
    }

    public String getNationality() {
        return nationality;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getAlternateMobileNumber() {
        return alternateMobileNumber;
    }

    public void setAlternateMobileNumber(String alternateMobileNumber) {
        this.alternateMobileNumber = alternateMobileNumber;
    }

    public String getPreferredContactMethod() {
        return preferredContactMethod;
    }

    public void setPreferredContactMethod(String preferredContactMethod) {
        this.preferredContactMethod = preferredContactMethod;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getVillage() {
        return village;
    }

    public void setVillage(String village) {
        this.village = village;
    }

    public String getTehsil() {
        return tehsil;
    }

    public void setTehsil(String tehsil) {
        this.tehsil = tehsil;
    }

    public String getBlock() {
        return block;
    }

    public void setBlock(String block) {
        this.block = block;
    }

    public String getPinCode() {
        return pinCode;
    }

    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }

    public String getAreaType() {
        return areaType;
    }

    public void setAreaType(String areaType) {
        this.areaType = areaType;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getSocialCategory() {
        return socialCategory;
    }

    public void setSocialCategory(String socialCategory) {
        this.socialCategory = socialCategory;
    }

    public String getCategorySubgroup() {
        return categorySubgroup;
    }

    public void setCategorySubgroup(String categorySubgroup) {
        this.categorySubgroup = categorySubgroup;
    }

    public Boolean getMinorityCommunity() {
        return minorityCommunity;
    }

    public void setMinorityCommunity(Boolean minorityCommunity) {
        this.minorityCommunity = minorityCommunity;
    }

    public BigDecimal getAnnualFamilyIncome() {
        return annualFamilyIncome;
    }

    public void setAnnualFamilyIncome(BigDecimal annualFamilyIncome) {
        this.annualFamilyIncome = annualFamilyIncome;
    }

    public BigDecimal getPersonalAnnualIncome() {
        return personalAnnualIncome;
    }

    public void setPersonalAnnualIncome(BigDecimal personalAnnualIncome) {
        this.personalAnnualIncome = personalAnnualIncome;
    }

    public Boolean getBplCardHolder() {
        return bplCardHolder;
    }

    public void setBplCardHolder(Boolean bplCardHolder) {
        this.bplCardHolder = bplCardHolder;
    }

    public String getRationCardType() {
        return rationCardType;
    }

    public void setRationCardType(String rationCardType) {
        this.rationCardType = rationCardType;
    }

    public Integer getHouseholdSize() {
        return householdSize;
    }

    public void setHouseholdSize(Integer householdSize) {
        this.householdSize = householdSize;
    }

    public Integer getEarningMembers() {
        return earningMembers;
    }

    public void setEarningMembers(Integer earningMembers) {
        this.earningMembers = earningMembers;
    }

    public Integer getDependants() {
        return dependants;
    }

    public void setDependants(Integer dependants) {
        this.dependants = dependants;
    }

    public Integer getChildrenCount() {
        return childrenCount;
    }

    public void setChildrenCount(Integer childrenCount) {
        this.childrenCount = childrenCount;
    }

    public Integer getElderlyMembers() {
        return elderlyMembers;
    }

    public void setElderlyMembers(Integer elderlyMembers) {
        this.elderlyMembers = elderlyMembers;
    }

    public String getFamilyType() {
        return familyType;
    }

    public void setFamilyType(String familyType) {
        this.familyType = familyType;
    }

    public String getHighestQualification() {
        return highestQualification;
    }

    public void setHighestQualification(String highestQualification) {
        this.highestQualification = highestQualification;
    }

    public String getEducationStatus() {
        return educationStatus;
    }

    public void setEducationStatus(String educationStatus) {
        this.educationStatus = educationStatus;
    }

    public String getCourseOrStream() {
        return courseOrStream;
    }

    public void setCourseOrStream(String courseOrStream) {
        this.courseOrStream = courseOrStream;
    }

    public String getInstitutionType() {
        return institutionType;
    }

    public void setInstitutionType(String institutionType) {
        this.institutionType = institutionType;
    }

    public String getEmploymentStatus() {
        return employmentStatus;
    }

    public void setEmploymentStatus(String employmentStatus) {
        this.employmentStatus = employmentStatus;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public String getEmploymentSector() {
        return employmentSector;
    }

    public void setEmploymentSector(String employmentSector) {
        this.employmentSector = employmentSector;
    }

    public Boolean getSelfEmployed() {
        return selfEmployed;
    }

    public void setSelfEmployed(Boolean selfEmployed) {
        this.selfEmployed = selfEmployed;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public Boolean getHasDisability() {
        return hasDisability;
    }

    public void setHasDisability(Boolean hasDisability) {
        this.hasDisability = hasDisability;
    }

    public String getDisabilityType() {
        return disabilityType;
    }

    public void setDisabilityType(String disabilityType) {
        this.disabilityType = disabilityType;
    }

    public Integer getDisabilityPercentage() {
        return disabilityPercentage;
    }

    public void setDisabilityPercentage(Integer disabilityPercentage) {
        this.disabilityPercentage = disabilityPercentage;
    }

    public Boolean getHasUdidCard() {
        return hasUdidCard;
    }

    public void setHasUdidCard(Boolean hasUdidCard) {
        this.hasUdidCard = hasUdidCard;
    }

    public Boolean getWidowOrWidower() {
        return widowOrWidower;
    }

    public void setWidowOrWidower(Boolean widowOrWidower) {
        this.widowOrWidower = widowOrWidower;
    }

    public Boolean getSingleParent() {
        return singleParent;
    }

    public void setSingleParent(Boolean singleParent) {
        this.singleParent = singleParent;
    }

    public Boolean getOrphan() {
        return orphan;
    }

    public void setOrphan(Boolean orphan) {
        this.orphan = orphan;
    }

    public Boolean getHomeless() {
        return homeless;
    }

    public void setHomeless(Boolean homeless) {
        this.homeless = homeless;
    }

    public Boolean getFarmer() {
        return farmer;
    }

    public void setFarmer(Boolean farmer) {
        this.farmer = farmer;
    }

    public String getLandOwnership() {
        return landOwnership;
    }

    public void setLandOwnership(String landOwnership) {
        this.landOwnership = landOwnership;
    }

    public BigDecimal getLandAreaInAcres() {
        return landAreaInAcres;
    }

    public void setLandAreaInAcres(BigDecimal landAreaInAcres) {
        this.landAreaInAcres = landAreaInAcres;
    }

    public String getCropsGrown() {
        return cropsGrown;
    }

    public void setCropsGrown(String cropsGrown) {
        this.cropsGrown = cropsGrown;
    }

    public String getIrrigationType() {
        return irrigationType;
    }

    public void setIrrigationType(String irrigationType) {
        this.irrigationType = irrigationType;
    }

    public String getHousingType() {
        return housingType;
    }

    public void setHousingType(String housingType) {
        this.housingType = housingType;
    }

    public Boolean getHasElectricity() {
        return hasElectricity;
    }

    public void setHasElectricity(Boolean hasElectricity) {
        this.hasElectricity = hasElectricity;
    }

    public Boolean getHasToilet() {
        return hasToilet;
    }

    public void setHasToilet(Boolean hasToilet) {
        this.hasToilet = hasToilet;
    }

    public Boolean getHasDrinkingWater() {
        return hasDrinkingWater;
    }

    public void setHasDrinkingWater(Boolean hasDrinkingWater) {
        this.hasDrinkingWater = hasDrinkingWater;
    }

    public Boolean getExServiceman() {
        return exServiceman;
    }

    public void setExServiceman(Boolean exServiceman) {
        this.exServiceman = exServiceman;
    }

    public Boolean getPensionBeneficiary() {
        return pensionBeneficiary;
    }

    public void setPensionBeneficiary(Boolean pensionBeneficiary) {
        this.pensionBeneficiary = pensionBeneficiary;
    }

    public Boolean getRegisteredUnorganisedWorker() {
        return registeredUnorganisedWorker;
    }

    public void setRegisteredUnorganisedWorker(Boolean registeredUnorganisedWorker) {
        this.registeredUnorganisedWorker = registeredUnorganisedWorker;
    }

    public Boolean getIncomeCertificateAvailable() {
        return incomeCertificateAvailable;
    }

    public void setIncomeCertificateAvailable(Boolean incomeCertificateAvailable) {
        this.incomeCertificateAvailable = incomeCertificateAvailable;
    }

    public Boolean getCasteCertificateAvailable() {
        return casteCertificateAvailable;
    }

    public void setCasteCertificateAvailable(Boolean casteCertificateAvailable) {
        this.casteCertificateAvailable = casteCertificateAvailable;
    }

    public Boolean getDomicileCertificateAvailable() {
        return domicileCertificateAvailable;
    }

    public void setDomicileCertificateAvailable(Boolean domicileCertificateAvailable) {
        this.domicileCertificateAvailable = domicileCertificateAvailable;
    }

    public Boolean getDisabilityCertificateAvailable() {
        return disabilityCertificateAvailable;
    }

    public void setDisabilityCertificateAvailable(Boolean disabilityCertificateAvailable) {
        this.disabilityCertificateAvailable = disabilityCertificateAvailable;
    }

    public Boolean getRationCardAvailable() {
        return rationCardAvailable;
    }

    public void setRationCardAvailable(Boolean rationCardAvailable) {
        this.rationCardAvailable = rationCardAvailable;
    }

    public Boolean getProfileCompleted() {
        return profileCompleted;
    }

    public void setProfileCompleted(Boolean profileCompleted) {
        this.profileCompleted = profileCompleted;
    }
}
