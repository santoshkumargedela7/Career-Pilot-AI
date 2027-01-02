package com.careerpilot.controller;

import com.careerpilot.service.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationsController {
    private final JdbcTemplate db;
    private final CurrentUserService user;
    private final ObjectMapper json;

    public ApplicationsController(JdbcTemplate db, CurrentUserService user, ObjectMapper json) {
        this.db=db;
        this.user=user;
        this.json=json;
    }

    public enum Stage { Saved, Applied, Screening, Interview, Offer, Accepted, Closed }
    public record Details(@NotBlank @Size(max=100) String company, @NotBlank @Size(max=120) String role,
                          @NotNull Stage stage, LocalDate applied, LocalDate followUp,
                          @Size(max=100) String compensation, @Size(max=150) String contact,
                          @Size(max=120) String resume, @Size(max=2000) String notes) {}
    public record Entry(UUID id, int revision, Details details) {}

    @GetMapping
    public List<Entry> all() {
        return db.query("SELECT id,revision,details::text FROM job_applications WHERE account_id=? ORDER BY updated_at DESC",
                (rs,i)->new Entry(rs.getObject(1,UUID.class),rs.getInt(2),json.readValue(rs.getString(3),Details.class)),user.id());
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Entry create(@Valid @RequestBody Details details) {
        UUID id=UUID.randomUUID();
        db.update("INSERT INTO job_applications(id,account_id,details) VALUES(?,?,?::jsonb)",id,user.id(),json.writeValueAsString(details));
        return new Entry(id,0,details);
    }

    @PutMapping("/{id}/{revision}")
    public Entry edit(@PathVariable UUID id, @PathVariable int revision,@Valid @RequestBody Details details) {
        check(db.update("""
            UPDATE job_applications SET details=?::jsonb,revision=revision+1,updated_at=now()
            WHERE id=? AND account_id=? AND revision=?
            """,json.writeValueAsString(details),id,user.id(),revision));
        return new Entry(id,revision+1,details);
    }

    @DeleteMapping("/{id}/{revision}")
    @ResponseStatus(NO_CONTENT)
    public void remove(@PathVariable UUID id,@PathVariable int revision) {
        check(db.update("DELETE FROM job_applications WHERE id=? AND account_id=? AND revision=?",id,user.id(),revision));
    }

    private void check(int count) {
        if(count==0) throw new ResponseStatusException(CONFLICT,"Application unavailable or changed. Reload and retry.");
    }
}
