package com.govy.base.controller;

import com.govy.base.service.impl.TeamService;
import com.govy.model.Requests.InvitationResponse;
import com.govy.model.Requests.TeamAdvisor;
import com.govy.model.Requests.TeamInvite;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Validated
public class TeamInvitationController {
    private final TeamService teams;

    public TeamInvitationController(TeamService teams) {
        this.teams = teams;
    }

    @PostMapping("/competitions/{cid}/team/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> invite(@PathVariable long cid, @Valid @RequestBody TeamInvite input) {
        teams.invite(cid, input.username());
        return Map.of("message", "邀请已发送");
    }

    @PutMapping("/competitions/{cid}/team/advisor")
    public Map<String, String> advisor(@PathVariable long cid, @Valid @RequestBody TeamAdvisor input) {
        teams.advisor(cid, input.advisor());
        return Map.of("message", "指导教师已更新");
    }

    @GetMapping("/me/team-invitations")
    public List<Map<String, Object>> inbox(@RequestParam(defaultValue = "false") boolean sent,
                                          @RequestParam(defaultValue = "1") @Min(1) @Max(1000) int page) {
        return teams.invitations(sent, page);
    }

    @PutMapping("/me/team-invitations/{cid}/{id}")
    public Map<String, String> respond(@PathVariable long cid, @PathVariable long id,
                                       @RequestBody @Valid InvitationResponse input) {
        teams.respond(cid, id, input.status());
        return Map.of("message", "邀请状态已更新");
    }
}
