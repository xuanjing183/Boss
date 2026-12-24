package com.example.jobscout;

import java.util.*;
import com.example.jobscout.YingjieshengPage.Candidate;
import com.example.jobscout.YingjieshengFavoriteAppearance.Observation;

/** One selected card, one expansion at most and one favorite transaction. */
public final class YingjieshengRun {
    public enum Action { OPEN, EXPAND, REJECT, CHECK, CLICK, SAVED, EXISTING, PAUSE }
    private final List<Candidate> cards;
    private final int index;
    private final Screening.Config cfg;
    private final YingjieshengDetailGuard guard=new YingjieshengDetailGuard();
    private final long token;
    private Candidate original, ready;
    private FavoriteTransaction transaction;
    private Observation first;
    private Action state;
    public String reason="";
    public YingjieshengRun(List<Candidate> cards,int index,Screening.Config cfg,long token) {
        this.cards=new ArrayList<>(cards); this.index=index; this.cfg=cfg; this.token=token;
    }
    private Action stop(String why) { reason=why; return state=Action.PAUSE; }
    public Action begin(String text) {
        if(state!=null || index<0 || index>=cards.size()) return stop("卡片已变化");
        Candidate card=cards.get(index);
        if(!card.hasIdentityFields()) return stop("卡片身份字段缺失");
        Screening.Result r=YingjieshengAdapter.screenCard(cfg,card,text);
        if(r.decision==Screening.Decision.PASS) r=YingjieshengAdapter.screenActivity(cfg,card.activity);
        reason=r.reason;
        return state=r.decision==Screening.Decision.PASS ? Action.OPEN :
                r.decision==Screening.Decision.REJECT ? Action.REJECT : Action.PAUSE;
    }
    // The company can move below the viewport after our own expansion. Never
    // borrow it from a card, a different window or a changed description.
    public Candidate afterExpansion(Candidate d,boolean sameWindow) {
        if(!sameWindow || original==null || d==null || !d.company.isEmpty()
                || !original.descriptionLooksCollapsed || d.descriptionLooksCollapsed) return d;
        if(ready!=null ? !ready.description.equals(d.description)
                : !YingjieshengDetailGuard.extendsDescription(original.description,d.description)) return d;
        Candidate joined=d.withCompany(original.company);
        return matches(joined) ? joined : d;
    }
    public boolean matches(Candidate d) {
        return index>=0 && YingjieshengIdentity.uniqueMatch(cards,d)==index
                && (original==null || YingjieshengIdentity.sameDetail(original,d));
    }
    /** Called after two stable text reads. The driver reports failed actions immediately. */
    public Action detail(long current,Candidate d) {
        if(current!=token || !matches(d) || (state!=Action.OPEN && state!=Action.EXPAND))
            return stop("职位身份或任务已变化");
        if(original==null) original=d;
        YingjieshengDetailGuard.Action step=state==Action.OPEN
                ? guard.begin(token,true,true,true,d.descriptionLooksCollapsed?1:0,d)
                : guard.after(token,true,true,true,true,d);
        if(step==YingjieshengDetailGuard.Action.EXPAND_ONCE) return state=Action.EXPAND;
        if(step!=YingjieshengDetailGuard.Action.REVIEW || d.description.endsWith("...") || d.description.endsWith("…"))
            return stop("正文未完整展开");
        Screening.Result r=YingjieshengAdapter.screenDetail(cfg,d,true);
        reason=r.reason;
        if(r.decision!=Screening.Decision.PASS)
            return state=r.decision==Screening.Decision.REJECT?Action.REJECT:Action.PAUSE;
        ready=d;
        transaction=new FavoriteTransaction(d.title);
        return state=Action.CHECK;
    }
    public Action observe(long current,Candidate d,Observation look) {
        if(state!=Action.CHECK || token!=current || !matches(d) || !ready.description.equals(d.description)
                || look==null || look==Observation.UNKNOWN) return stop("岗位或星标无法确认");
        if(first==null) { first=look; return Action.CHECK; }
        if(first!=look) return stop("星标变化，请核对");
        first=null;
        FavoriteColor.State star=look==Observation.OUTLINE_LIKE?FavoriteColor.State.EMPTY:FavoriteColor.State.FILLED;
        switch(transaction.observe(d.title,star)) {
            case CLICK_ONCE: return Action.CLICK;
            case SUCCESS: return state=Action.SAVED;
            case ALREADY_FAVORITED: return state=Action.EXISTING;
            default: return stop("收藏结果待确认");
        }
    }
}
