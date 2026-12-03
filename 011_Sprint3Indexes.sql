BEGIN;

-- Prevent duplicate direct conversations

CREATE UNIQUE INDEX IF NOT EXISTS uq_direct_conversations
    ON public.conversations (direct_user_1, direct_user_2)
    WHERE conversation_type = 'direct';


-- Quickly retrieve conversations belonging to a user

CREATE INDEX IF NOT EXISTS idx_conversation_members_user
    ON public.conversation_members (user_id);


-- Quickly retrieve messages in chronological order

CREATE INDEX IF NOT EXISTS idx_messages_conversation_time
    ON public.messages (
                        conversation_id,
                        sent_at DESC,
                        message_id DESC
        );


-- Find messages sent by a specific user

CREATE INDEX IF NOT EXISTS idx_messages_sender
    ON public.messages (sender_id);


-- Find conversations associated with a course

CREATE INDEX IF NOT EXISTS idx_conversations_course
    ON public.conversations (course_id);


-- Retrieve attachments belonging to a message

CREATE INDEX IF NOT EXISTS idx_attachments_message
    ON public.message_attachments (message_id);


-- Improve classmate discovery

CREATE INDEX IF NOT EXISTS idx_student_courses_classmates
    ON public.student_courses (
                               course_id,
                               status,
                               term_label
        );


-- Retrieve courses belonging to a student

CREATE INDEX IF NOT EXISTS idx_student_courses_user
    ON public.student_courses (user_id);


-- Retrieve unread notifications

CREATE INDEX IF NOT EXISTS idx_notifications_unread
    ON public.notifications (user_id, notify_at)
    WHERE is_read = FALSE;

COMMIT;