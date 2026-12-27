package com.ticketingsystem.yuzhonblog.dto.game;

/** Null filters were not specified; empty source/status explicitly means all. */
public record GameSearchResult(String keyword, String source, String status, String sort, boolean fallback) {
}
