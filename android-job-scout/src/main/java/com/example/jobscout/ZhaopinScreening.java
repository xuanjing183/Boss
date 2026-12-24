package com.example.jobscout;

/** Read-only screening inputs for Zhaopin. Never establishes identity or authorizes a click. */
public final class ZhaopinScreening {
    public static Screening.Result card(Screening.Config config, ZhaopinPage.Candidate card) {
        if (config == null || card == null || !card.hasIdentityFields() || card.cardText.trim().isEmpty())
            return new Screening.Result(Screening.Decision.UNKNOWN, "职位卡片信息不足");
        Screening.Result hr = Screening.cardHr(config, card.status);
        if (hr.decision != Screening.Decision.PASS) return hr;
        return Screening.card(config, card.cardText, card.salary);
    }
    public static Screening.Result detail(Screening.Config config, ZhaopinPage.Detail detail) {
        if (config == null || detail == null || !detail.descriptionComplete)
            return new Screening.Result(Screening.Decision.UNKNOWN, "职位描述完整性未确认");
        return Screening.detail(config, detail.description);
    }
    /** Candidate field agreement cannot establish a unique cross-page identity. */
    public static Screening.Result overall(Screening.Result card, Screening.Result detail) {
        return Screening.combine(card, detail, false);
    }
    public static Screening.Result overall(Screening.Result card, Screening.Result detail, boolean uniqueMatch) {
        return Screening.combine(card, detail, uniqueMatch);
    }
    private ZhaopinScreening() { }
}
