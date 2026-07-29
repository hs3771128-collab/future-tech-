package com.futuretech.auth.api.dto;

public class OAuthProviderStatus {

    private String provider;
    private boolean linked;
    private String displayName;
    private String avatarUrl;

    public OAuthProviderStatus() {}

    public OAuthProviderStatus(String provider, boolean linked, String displayName, String avatarUrl) {
        this.provider = provider;
        this.linked = linked;
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
    }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public boolean isLinked() { return linked; }
    public void setLinked(boolean linked) { this.linked = linked; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
}
