package com.ticketingsystem.yuzhonblog.entity;
import com.ticketingsystem.yuzhonblog.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Formula;

@Data @EqualsAndHashCode(callSuper=true) @Entity @DynamicUpdate
@Table(name="game_library_entry", uniqueConstraints=@UniqueConstraint(name="uk_game_steam_account_app",columnNames={"steam_account_id","steam_app_id"}),indexes={@Index(name="idx_game_visibility_sort",columnList="visible,sort_order"),@Index(name="idx_game_source_account",columnList="source,steam_account_id")})
public class GameLibraryEntry extends BaseEntity {
    @Version @Column(name="row_version",nullable=false) private long rowVersion;
    @Column(nullable=false,length=16) private String source="MANUAL";
    @Column(name="steam_account_id",length=20) private String steamAccountId;
    @Column(name="steam_app_id") private Long steamAppId;
    @Column(name="steam_name",length=250) private String steamName;
    @Formula("coalesce(display_name, steam_name)") private String effectiveName;
    @Column(name="playtime_minutes") private Long playtimeMinutes;
    @Column(name="recent_playtime_minutes") private Long recentPlaytimeMinutes;
    @Column(name="last_played_at") private Long lastPlayedAt;
    @Column(name="missing_from_latest",nullable=false) private boolean missingFromLatest;
    @Column(name="keep_when_missing",nullable=false) private boolean keepWhenMissing;
    @Column(name="display_name",length=250) private String displayName;
    @Column(name="cover_url",length=1024) private String coverUrl;
    @Column(length=100) private String platform;
    @Column(name="link_url",length=1024) private String linkUrl;
    @Column(length=2000) private String note;
    @Column(length=20) private String status;
    @Column(nullable=false) private boolean visible=true;
    @Column(name="sort_order",nullable=false) private int sortOrder;
}
