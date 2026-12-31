package com.careerpilot.service;

import java.util.concurrent.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

public final class AiCalls {
    private AiCalls() {}
    private static final ExecutorService pool = new ThreadPoolExecutor(0, 3, 30, TimeUnit.SECONDS,
            new SynchronousQueue<>(), Thread.ofPlatform().daemon().name("model-",0).factory());
    private static final ThreadLocal<Integer> budget = new ThreadLocal<>();
    public static void countTool() {
        Integer left=budget.get();
        if(left==null) return;
        if(left<=0) throw new ResponseStatusException(BAD_GATEWAY,"Tool limit reached");
        budget.set(left-1);
    }
    public static <T> T run(Callable<T> call) {
        if(budget.get()!=null) {
            try { return call.call(); }
            catch(Exception e) { throw new ResponseStatusException(BAD_GATEWAY,"AI request failed"); }
        }
        var auth=SecurityContextHolder.getContext().getAuthentication();
        Future<T> work;
        try {
            work=pool.submit(() -> {
                SecurityContextHolder.getContext().setAuthentication(auth);
                budget.set(8);
                try { return call.call(); }
                finally { budget.remove(); SecurityContextHolder.clearContext(); }
            });
        } catch(RejectedExecutionException e) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,"AI is busy. Try again shortly.");
        }
        try { return work.get(110,TimeUnit.SECONDS); }
        catch(TimeoutException e) {
            work.cancel(true);
            throw new ResponseStatusException(GATEWAY_TIMEOUT,"AI took too long. Please retry.");
        } catch(InterruptedException e) {
            work.cancel(true);
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(SERVICE_UNAVAILABLE);
        } catch(ExecutionException e) {
            if(e.getCause() instanceof ResponseStatusException status) throw status;
            throw new ResponseStatusException(BAD_GATEWAY,"AI service unavailable or returned invalid data.");
        }
    }
}
