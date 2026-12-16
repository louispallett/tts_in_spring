package com.example.tts_in_spring.post;

import com.example.tts_in_spring.banner.Banner;
import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.tournament.Tournament;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "post", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class Post extends Base {
    @Column(nullable = false)
    private String title;

    @Column
    private String bannerUrl;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @OneToOne(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    private Banner banner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;
}
