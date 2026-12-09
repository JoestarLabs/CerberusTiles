package com.bl4ckswordsman.cerberustiles.shizuku;

interface ISecureSettingsGrantService {
    void destroy() = 16777114;
    int grantWriteSecureSettings(String packageName, int userId) = 1;
}
