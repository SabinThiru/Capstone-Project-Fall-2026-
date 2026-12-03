CREATE TABLE public.conversations
(
    conversation_id   INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_type VARCHAR(10) NOT NULL,
    name              VARCHAR(200),
    course_id         INT,
    created_by        INT         NOT NULL,
    direct_user_1     INT,
    direct_user_2     INT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (course_id)
        REFERENCES public.courses (course_id),

    FOREIGN KEY (created_by)
        REFERENCES public.users (user_id),

    FOREIGN KEY (direct_user_1)
        REFERENCES public.users (user_id),

    FOREIGN KEY (direct_user_2)
        REFERENCES public.users (user_id),

    CONSTRAINT chk_conversation_type
        CHECK (conversation_type IN ('direct', 'group')),

    CONSTRAINT chk_conversation_structure
        CHECK (
            (
                conversation_type = 'direct'
                    AND direct_user_1 IS NOT NULL
                    AND direct_user_2 IS NOT NULL
                    AND direct_user_1 < direct_user_2
                    AND created_by IN (direct_user_1, direct_user_2)
                )
                OR
            (
                conversation_type = 'group'
                    AND direct_user_1 IS NULL
                    AND direct_user_2 IS NULL
                    AND name IS NOT NULL
                    AND BTRIM(name) <> ''
                )
            )
);

CREATE TABLE public.conversation_members
(
    conversation_id INT         NOT NULL,
    user_id         INT         NOT NULL,
    member_role     VARCHAR(10) NOT NULL DEFAULT 'member',
    joined_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_read_at    TIMESTAMPTZ,
    left_at         TIMESTAMPTZ,

    PRIMARY KEY (conversation_id, user_id),

    FOREIGN KEY (conversation_id)
        REFERENCES public.conversations (conversation_id)
        ON DELETE CASCADE,

    FOREIGN KEY (user_id)
        REFERENCES public.users (user_id),

    CONSTRAINT chk_member_role
        CHECK (member_role IN ('admin', 'member')),

    CONSTRAINT chk_last_read
        CHECK (last_read_at >= joined_at),

    CONSTRAINT chk_member_left
        CHECK (left_at >= joined_at)
);

CREATE TABLE public.messages
(
    message_id      INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id INT         NOT NULL,
    sender_id       INT         NOT NULL,
    message_text    TEXT,
    sent_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    edited_at       TIMESTAMPTZ,
    deleted_at      TIMESTAMPTZ,

    FOREIGN KEY (conversation_id, sender_id)
        REFERENCES public.conversation_members (
                                                conversation_id, user_id
            )
        ON DELETE CASCADE,

    CONSTRAINT chk_message_edit_time
        CHECK (
            edited_at IS NULL
                OR edited_at BETWEEN sent_at
                AND sent_at + INTERVAL '120 minutes'
            ),

    CONSTRAINT chk_message_delete_time
        CHECK (
            deleted_at IS NULL
                OR deleted_at BETWEEN sent_at
                AND sent_at + INTERVAL '60 minutes'
            )
);

CREATE TABLE public.chat_settings
(
    user_id               INT PRIMARY KEY,

    notifications_enabled BOOLEAN     NOT NULL DEFAULT TRUE,
    sound_enabled         BOOLEAN     NOT NULL DEFAULT TRUE,
    show_previews         BOOLEAN     NOT NULL DEFAULT TRUE,
    enter_to_send         BOOLEAN     NOT NULL DEFAULT TRUE,
    group_invites         VARCHAR(15) NOT NULL DEFAULT 'classmates',

    FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON DELETE CASCADE,

    CONSTRAINT chk_group_invites
        CHECK (
            group_invites IN (
                              'anyone',
                              'classmates',
                              'nobody'
                )
            )
);

CREATE TABLE public.message_attachments
(
    attachment_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id    INT          NOT NULL,
    file_name     VARCHAR(255) NOT NULL,
    content_type  VARCHAR(255) NOT NULL,
    file_size     BIGINT       NOT NULL,
    storage_key   TEXT         NOT NULL UNIQUE,
    uploaded_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (message_id)
        REFERENCES public.messages (message_id)
        ON DELETE CASCADE,

    CONSTRAINT chk_attachment_size
        CHECK (file_size >= 0),

    CONSTRAINT chk_attachment_name
        CHECK (BTRIM(file_name) <> ''),

    CONSTRAINT chk_storage_key
        CHECK (BTRIM(storage_key) <> '')
);

