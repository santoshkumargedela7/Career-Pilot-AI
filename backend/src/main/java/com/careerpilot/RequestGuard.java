package com.careerpilot;

import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;

@Component
public class RequestGuard implements WebMvcConfigurer, HandlerInterceptor {
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    public RequestGuard(org.springframework.jdbc.core.JdbcTemplate jdbc) { this.jdbc=jdbc; }
    private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(RequestGuard.class);
    private final Map<String,Window> windows=new HashMap<>();
    private record Window(long end,int count) {}
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/v1/**");
    }
    private synchronized boolean allow(String key,int max,long duration) {
        long now=System.currentTimeMillis();
        if(windows.size()>=4096) windows.values().removeIf(w -> w.end()<=now);
        Window old=windows.get(key);
        if(old==null && windows.size()>=4096) return false;
        if(old==null || now>=old.end()) old=new Window(now+duration,0);
        if(old.count()>=max) return false;
        windows.put(key,new Window(old.end(),old.count()+1));
        return true;
    }
    @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler) throws Exception {
        String path=String.valueOf(req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        String id=UUID.randomUUID().toString();
        res.setHeader("X-Request-ID",id);
        req.setAttribute("start",System.nanoTime());
        var principal=req.getUserPrincipal();
        if (principal!=null && !path.endsWith("/logout")) {
            var session=req.getSession(false);
            Object hash=session==null?null:session.getAttribute("signedPasswordHash");
            if (hash==null || !Boolean.TRUE.equals(jdbc.queryForObject(
                    "SELECT EXISTS(SELECT 1 FROM careerpilot_accounts WHERE lower(username)=lower(?) AND enabled AND password_hash=?)",
                    Boolean.class,principal.getName(),hash))) {
                if(session!=null) session.invalidate();
                res.setStatus(401);
                return false;
            }
        }
        if(principal!=null && req.getHeader("X-Account")!=null &&
           !principal.getName().equals(req.getHeader("X-Account"))) {
            res.setStatus(401);
            return false;
        }
        boolean auth=path.endsWith("/login") || path.endsWith("/signup") || path.endsWith("/forgot") || path.endsWith("/resend") || path.endsWith("/reset");
        boolean ai=path.matches(".*/(generate|preview|question|ask|chat|upload|extract|chunks|start|answer|match)$");
        if(!auth && !ai) return true;
        String who=auth || principal==null ? req.getRemoteAddr() : principal.getName();
        int max=auth ? 8 : path.endsWith("/upload") ? 5 : path.endsWith("/generate") ? 10 : 30;
        if(allow(path+":"+who,max,auth?300000L:3600000L)) return true;
        log.warn("rate limited id={} route={}",id,path);
        res.setStatus(429);
        res.setContentType("application/problem+json");
        res.getWriter().write("{\"detail\":\"Request limit reached. Please try later.\"}");
        return false;
    }
    @Override public void afterCompletion(HttpServletRequest req,HttpServletResponse res,Object handler,Exception ex) {
        if(req.getAttribute("start") instanceof Long start)
            log.info("id={} method={} route={} status={} ms={}",res.getHeader("X-Request-ID"),req.getMethod(),
                req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE),res.getStatus(),(System.nanoTime()-start)/1000000);
    }
}
