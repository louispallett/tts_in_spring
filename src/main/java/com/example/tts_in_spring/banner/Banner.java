package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.post.Post;
import com.example.tts_in_spring.base.Base;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "banner", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Banner extends Base {
    @Column(columnDefinition = "TEXT", nullable = false)
    private String url;

    @Column(nullable = false)
    private String cloudinaryId;

    @Column
    private String caption;

    @Column
    private String alternativeText;

    @OneToOne
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;
}
