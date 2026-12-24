package com.example.jobscout;

import java.util.List;

/** Pure transaction coordinator. Android caller must revalidate foreground and nodes before each action. */
public final class ZhaopinRun {
    public enum Action { OPEN, EXPAND, CHECK_FAVORITE, CLICK_ONCE, WAIT, ALREADY_SAVED, SAVED, DEFER, REJECT, PAUSE }
    private enum Phase { NEW, DETAIL, EXPANDING, FAVORITE, VERIFY, DONE }
    private Phase phase=Phase.NEW;
    private int token, selectedIndex;
    private List<ZhaopinPage.Candidate> cards;
    private ZhaopinPage.Candidate selected;
    private Screening.Result cardResult;
    private Screening.Config config;
    private FavoriteTransaction favorite;
    private String identity, screenedText;
    private ZhaopinPage.Detail bound;
    private ZhaopinIdentity.Access access;
    public boolean accepts(ZhaopinPage.Detail d) {
        return d!=null && bound!=null && bound.title.equals(d.title) && bound.salary.equals(d.salary)
                && bound.company.equals(d.company) && bound.client.equals(d.client)
                && access==ZhaopinIdentity.access(cards,selectedIndex,d);
    }
    private Action stop() { phase=Phase.DONE; return Action.PAUSE; }
    public Action begin(int runToken, boolean running, boolean foreground, List<ZhaopinPage.Candidate> list,
                        int index, Screening.Config cfg) {
        if(phase!=Phase.NEW || !running || !foreground || list==null || cfg==null || index<0 || index>=list.size()) return stop();
        selected=list.get(index); if(selected==null || !selected.hasIdentityFields()) return stop();
        cards=new java.util.ArrayList<>(list); selectedIndex=index; token=runToken; config=cfg;
        cardResult=ZhaopinScreening.card(cfg,selected);
        if(cardResult.decision==Screening.Decision.REJECT) { phase=Phase.DONE; return Action.REJECT; }
        if(cardResult.decision!=Screening.Decision.PASS) return stop();
        identity=selected.title+"\u001f"+selected.company+"\u001f"+selected.salary;
        phase=Phase.DETAIL; return Action.OPEN;
    }
    public Action detail(int runToken, boolean running, boolean foreground, ZhaopinPage.Detail detail, int expandCount) {
        if((phase!=Phase.DETAIL && phase!=Phase.EXPANDING) || token!=runToken || !running || !foreground || detail==null
                || ZhaopinIdentity.access(cards,selectedIndex,detail)==ZhaopinIdentity.Access.MISMATCH) return stop();
        if(bound==null) {
            bound=detail;
            access=ZhaopinIdentity.access(cards,selectedIndex,detail);
        } else if(!accepts(detail)) return stop();
        if(!detail.descriptionComplete) {
            if(phase==Phase.DETAIL && detail.description.contains("展开") && expandCount==1) { phase=Phase.EXPANDING; return Action.EXPAND; }
            return stop();
        }
        Screening.Result result=ZhaopinScreening.detail(config,detail);
        if(access==ZhaopinIdentity.Access.READ_ONLY) { phase=Phase.DONE; return Action.DEFER; }
        if(result.decision==Screening.Decision.REJECT) { phase=Phase.DONE; return Action.REJECT; }
        if(result.decision!=Screening.Decision.PASS) return stop();
        screenedText=detail.description; favorite=new FavoriteTransaction(identity); phase=Phase.FAVORITE; return Action.CHECK_FAVORITE;
    }
    public Action observe(int runToken, boolean running, boolean foreground, ZhaopinPage.Detail detail, FavoriteColor.State state) {
        if((phase!=Phase.FAVORITE && phase!=Phase.VERIFY) || token!=runToken || !running || !foreground || detail==null
                || access!=ZhaopinIdentity.Access.FULL || !accepts(detail) || !detail.descriptionComplete || !screenedText.equals(detail.description)) return stop();
        FavoriteTransaction.Action result=favorite.observe(identity,state);
        switch(result) {
            case CLICK_ONCE: phase=Phase.VERIFY; return Action.CLICK_ONCE;
            case WAIT: return Action.WAIT;
            case SUCCESS: phase=Phase.DONE; return Action.SAVED;
            case ALREADY_FAVORITED: phase=Phase.DONE; return Action.ALREADY_SAVED;
            default: return stop();
        }
    }
}
