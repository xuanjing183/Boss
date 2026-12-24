package com.example.jobscout;

/** Pure guards for delayed work and foreground acquisition. */
public final class RunEpoch {
    public static boolean allows(int capturedToken, int currentToken, String state, String platform) {
        return capturedToken == currentToken && "RUNNING".equals(state) && "boss".equals(platform);
    }
    private RunEpoch() { }
}
