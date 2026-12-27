package com.ticketingsystem.yuzhonblog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MusicCustomSongDurationTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void measuresThePartThatTheEmbedOpens() throws Exception {
        var course = mapper.readTree("""
            {"duration":62124,"pages":[{"duration":416},{"duration":435}]}
            """);
        assertEquals(416, MusicCustomSongService.playbackDuration(course));
    }

    @Test
    void fallsBackToVideoDurationWhenNoPartIsAvailable() {
        var video = mapper.createObjectNode();
        assertEquals(0, MusicCustomSongService.playbackDuration(video));
        video.put("duration", 143);
        assertEquals(143, MusicCustomSongService.playbackDuration(video));
        video.putArray("pages").addObject().put("duration", 0);
        assertEquals(143, MusicCustomSongService.playbackDuration(video));
    }
}
