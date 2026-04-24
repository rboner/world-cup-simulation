package com.wcsim.api;

import com.wcsim.api.dto.WatchResponse;
import com.wcsim.match.MatchWatchService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
public class WatchController {

    private final MatchWatchService watchService;

    public WatchController(MatchWatchService watchService) {
        this.watchService = watchService;
    }

    @PostMapping("/{id}/watch")
    public WatchResponse watch(@PathVariable Long id) {
        String streamId = watchService.startWatch(id);
        return new WatchResponse(streamId, "/ws/matches/" + streamId);
    }
}
