package com.example.ytclient;

import org.json.JSONObject;

/** Builds the JavaScript that applies layout cleanup and playback tweaks to the YouTube page (ES5 only, for old WebViews). */
final class Injector {
    private Injector() {}

    static String build(Prefs p) {
        StringBuilder css = new StringBuilder();
        if (p.hideYtNav()) css.append("ytm-pivot-bar-renderer{display:none!important}");
        if (p.hideTopbar()) css.append("ytm-mobile-topbar-renderer,header.mobile-topbar-header{display:none!important}");
        if (p.hideShorts()) css.append("ytm-reel-shelf-renderer,ytm-shorts-lockup-view-model,ytm-shorts-lockup-view-model-v2{display:none!important}");
        if (p.hideComments()) css.append("ytm-comments-entry-point-header-renderer,ytm-comment-section-renderer,ytm-item-section-renderer[section-identifier=\"comments-entry-point\"]{display:none!important}");
        if (p.hideRelated()) css.append("ytm-item-section-renderer[section-identifier=\"related-items\"],ytm-watch-next-secondary-results-renderer{display:none!important}");
        if (p.reduceAnimations()) css.append("*{animation:none!important;transition:none!important;scroll-behavior:auto!important}");
        String custom = p.customCss();
        if (custom != null && custom.trim().length() > 0) css.append(custom);

        StringBuilder js = new StringBuilder();
        js.append("(function(){var d=document;");
        js.append("var CSS=").append(JSONObject.quote(css.toString())).append(";");
        js.append("function st(){var s=d.getElementById('ytc-style');");
        js.append("if(!s){s=d.createElement('style');s.id='ytc-style';(d.head||d.documentElement).appendChild(s);}");
        js.append("if(s.textContent!==CSS)s.textContent=CSS;}");
        js.append("try{st();}catch(e){}");
        js.append("if(window.__ytc)return;window.__ytc=1;");
        js.append("try{d.addEventListener('DOMContentLoaded',st);}catch(e){}");

        String codec = p.codecMode();
        if ("h264".equals(codec) || p.limit30fps()) {
            js.append("try{var BAD=").append("h264".equals(codec) ? "/(vp8|vp9|vp09|av01|av1)/i" : "null")
                    .append(";var F30=").append(p.limit30fps()).append(";");
            js.append("var chk=function(t){if(!t)return true;t=String(t);if(BAD&&BAD.test(t))return false;");
            js.append("if(F30){var m=/framerate=(\\d+)/.exec(t);if(m&&parseInt(m[1],10)>30)return false;}return true;};");
            js.append("if(window.MediaSource&&MediaSource.isTypeSupported){var oi=MediaSource.isTypeSupported.bind(MediaSource);");
            js.append("MediaSource.isTypeSupported=function(t){return chk(t)?oi(t):false;};}");
            js.append("var oc=HTMLMediaElement.prototype.canPlayType;");
            js.append("HTMLMediaElement.prototype.canPlayType=function(t){return chk(t)?oc.call(this,t):'';};}catch(e){}");
        }

        if (p.backgroundPlay()) {
            js.append("try{var H={get:function(){return false;}},V={get:function(){return 'visible';}};");
            js.append("Object.defineProperty(d,'hidden',H);Object.defineProperty(d,'webkitHidden',H);");
            js.append("Object.defineProperty(d,'visibilityState',V);Object.defineProperty(d,'webkitVisibilityState',V);");
            js.append("var stop=function(e){e.stopImmediatePropagation();};");
            js.append("window.addEventListener('visibilitychange',stop,true);d.addEventListener('visibilitychange',stop,true);");
            js.append("d.addEventListener('webkitvisibilitychange',stop,true);}catch(e){}");
        }

        double speed = p.playbackSpeed();
        if (speed != 1.0) {
            js.append("try{var SP=").append(speed).append(";");
            js.append("d.addEventListener('loadedmetadata',function(e){var v=e.target;if(v&&v.tagName==='VIDEO'){v.playbackRate=SP;}},true);");
            js.append("var vs=d.getElementsByTagName('video');for(var i=0;i<vs.length;i++){vs[i].playbackRate=SP;}}catch(e){}");
        }

        int q = p.maxQuality();
        if (q > 0) {
            js.append("try{var Q=").append(q).append(",n=Date.now();");
            js.append("localStorage.setItem('yt-player-quality',JSON.stringify({data:JSON.stringify({quality:Q,previousQuality:Q}),expiration:n+2592000000,creation:n}));}catch(e){}");
        }

        if (p.hideShorts()) {
            js.append("try{var T={'YTM-RICH-ITEM-RENDERER':1,'YTM-VIDEO-WITH-CONTEXT-RENDERER':1,'YTM-COMPACT-VIDEO-RENDERER':1,");
            js.append("'YTM-REEL-ITEM-RENDERER':1,'YTM-SHORTS-LOCKUP-VIEW-MODEL':1,'YTM-SHORTS-LOCKUP-VIEW-MODEL-V2':1};");
            js.append("var hs=function(){var a=d.querySelectorAll('a[href^=\"/shorts\"]');");
            js.append("for(var i=0;i<a.length;i++){var e=a[i];while(e&&e!==d.body){if(T[e.tagName]){e.style.display='none';break;}e=e.parentNode;}}};");
            js.append("var t;new MutationObserver(function(){clearTimeout(t);t=setTimeout(hs,300);}).observe(d.documentElement,{childList:true,subtree:true});hs();}catch(e){}");
        }

        js.append("})();");
        return js.toString();
    }
}
