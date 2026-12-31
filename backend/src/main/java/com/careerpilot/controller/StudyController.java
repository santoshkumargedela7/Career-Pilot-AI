package com.careerpilot.controller;

import com.careerpilot.service.CurrentUserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.*;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/study")
public class StudyController {
    private final CurrentUserService user;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    public StudyController(CurrentUserService user, JdbcTemplate db, ObjectMapper json) {
        this.user=user;
        this.db=db;
        this.json=json;
    }
    public record State(long revision, Map<String,Object> saved, Map<String,String> done, int goal) {}

    @GetMapping
    public State read() {
        var rows=db.query("select revision,payload::text from study_state where account_id=?",
            (rs,n) -> {
                State s=json.readValue(rs.getString(2),State.class);
                return new State(rs.getLong(1),s.saved(),s.done(),s.goal());
            },user.id());
        return rows.isEmpty() ? new State(0,Map.of(),Map.of(),5) : rows.get(0);
    }

    @PutMapping
    @Transactional
    public Map<String,Long> save(@RequestBody State state) {
        if(state.saved()==null || state.done()==null || state.goal()<1 || state.goal()>500)
            throw new ResponseStatusException(BAD_REQUEST,"Invalid study settings");
        byte[] bytes=json.writeValueAsBytes(state);
        if(bytes.length>1500000) throw new ResponseStatusException(org.springframework.http.HttpStatus.valueOf(413),"Remove some bookmarks to continue");
        Long owner=user.id();
        db.update("insert into study_state(account_id) values (?) on conflict do nothing",owner);
        int changed=db.update("update study_state set revision=revision+1,payload=?::jsonb where account_id=? and revision=?",
            new String(bytes,java.nio.charset.StandardCharsets.UTF_8),owner,state.revision());
        if(changed!=1) throw new ResponseStatusException(CONFLICT,"Another device updated your progress. Reload and retry.");
        return Map.of("revision",state.revision()+1);
    }
}
