package com.aksessetara.model;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.UserRole;

/**
 * Domain model representing an AksesSetara user profile (mapped to Supabase users table).
 */
public class User {

    private String userId;
    private String fullName;
    private String email;
    private UserRole role = UserRole.MEMBER;
    private AccessibilityPreference accessibilityPreference = AccessibilityPreference.WHEELCHAIR;
    private boolean sharePresence;
    private Double presenceLatitude;
    private Double presenceLongitude;
    private AssistanceStatus assistanceStatus = AssistanceStatus.NONE;
    private boolean active = true;
    private String createdAt;

    public User() {
    }

    public User(String userId, String fullName, String email, UserRole role,
                AccessibilityPreference accessibilityPreference) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role != null ? role : UserRole.MEMBER;
        this.accessibilityPreference = accessibilityPreference != null
                ? accessibilityPreference
                : AccessibilityPreference.WHEELCHAIR;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role != null ? role : UserRole.MEMBER;
    }

    public AccessibilityPreference getAccessibilityPreference() {
        return accessibilityPreference;
    }

    public void setAccessibilityPreference(AccessibilityPreference accessibilityPreference) {
        this.accessibilityPreference = accessibilityPreference != null
                ? accessibilityPreference
                : AccessibilityPreference.WHEELCHAIR;
    }

    public boolean isSharePresence() {
        return sharePresence;
    }

    public void setSharePresence(boolean sharePresence) {
        this.sharePresence = sharePresence;
    }

    public Double getPresenceLatitude() {
        return presenceLatitude;
    }

    public void setPresenceLatitude(Double presenceLatitude) {
        this.presenceLatitude = presenceLatitude;
    }

    public Double getPresenceLongitude() {
        return presenceLongitude;
    }

    public void setPresenceLongitude(Double presenceLongitude) {
        this.presenceLongitude = presenceLongitude;
    }

    public AssistanceStatus getAssistanceStatus() {
        return assistanceStatus;
    }

    public void setAssistanceStatus(AssistanceStatus assistanceStatus) {
        this.assistanceStatus = assistanceStatus != null ? assistanceStatus : AssistanceStatus.NONE;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
