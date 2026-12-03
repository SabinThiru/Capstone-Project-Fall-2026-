package com.campuspath.backend.chat;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "conversations", schema = "public")
public class Conversation {

    public static final String DIRECT = "direct";
    public static final String GROUP = "group";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "conversation_id")
    private Integer id;

    @Column(name = "conversation_type", nullable = false, length = 10)
    private String type;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "course_id")
    private Integer courseId;

    @Column(name = "created_by", nullable = false)
    private Integer createdBy;

    @Column(name = "direct_user_1")
    private Integer directUser1;

    @Column(name = "direct_user_2")
    private Integer directUser2;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Conversation() { }

    public static Conversation direct(Integer createdBy, Integer userA, Integer userB) {
        Conversation c = new Conversation();
        c.type = DIRECT;
        c.createdBy = createdBy;
        c.directUser1 = Math.min(userA, userB);
        c.directUser2 = Math.max(userA, userB);
        c.createdAt = Instant.now();
        return c;
    }

    public static Conversation group(Integer createdBy, String name) {
        Conversation c = new Conversation();
        c.type = GROUP;
        c.createdBy = createdBy;
        c.name = name;
        c.createdAt = Instant.now();
        return c;
    }

    public Integer getId() { return id; }
    public String getType() { return type; }
    public String getName() { return name; }
    public Integer getCourseId() { return courseId; }
    public Integer getCreatedBy() { return createdBy; }
    public Integer getDirectUser1() { return directUser1; }
    public Integer getDirectUser2() { return directUser2; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isDirect() { return DIRECT.equals(type); }
}