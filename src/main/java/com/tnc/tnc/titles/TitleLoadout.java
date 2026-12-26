package com.tnc.tnc.titles;

import java.util.function.Predicate;

/** Display privacy is independent of the active passive. Never trust slot IDs sent by a client. */
record TitleLoadout(String show,String active,boolean hidden) {
    String visible(){return hidden?"":show;}
    TitleLoadout change(String op,String id,Predicate<Title> owned,boolean fighting){
        if("hide".equals(op))return new TitleLoadout(show,active,!hidden);
        Title t=Title.of(id);
        if(!id.isEmpty()&&(t==null||!owned.test(t)))return this;
        return switch(op){
            case "show" -> new TitleLoadout(id,active,hidden);
            case "active" -> fighting||t!=null&&!t.usable()?this:new TitleLoadout(show,id,hidden);
            default -> this;
        };
    }
}
