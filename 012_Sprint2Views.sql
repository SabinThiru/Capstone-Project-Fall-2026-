CREATE OR REPLACE VIEW public.v_unread_messages AS

SELECT
    cm.user_id,
    cm.conversation_id,
    COUNT(m.message_id) AS unread_count

FROM public.conversation_members cm

         LEFT JOIN public.messages m
                   ON cm.conversation_id = m.conversation_id
                       AND m.sender_id <> cm.user_id
                       AND m.deleted_at IS NULL
                       AND m.sent_at > COALESCE(
                               cm.last_read_at,
                               cm.joined_at
                                       )

WHERE cm.left_at IS NULL

GROUP BY
    cm.user_id,
    cm.conversation_id;

CREATE OR REPLACE VIEW public.v_conversation_summary AS

SELECT
    c.conversation_id,
    c.conversation_type,
    c.name,
    c.course_id,
    c.created_by,
    c.created_at,

    m.message_id AS last_message_id,
    m.message_text AS last_message,
    m.sender_id AS last_sender_id,
    m.sent_at AS last_message_at

FROM public.conversations c

         LEFT JOIN LATERAL (

    SELECT
        message_id,
        message_text,
        sender_id,
        sent_at

    FROM public.messages

    WHERE conversation_id = c.conversation_id
      AND deleted_at IS NULL

    ORDER BY sent_at DESC, message_id DESC

    LIMIT 1

    ) m ON TRUE;

CREATE OR REPLACE VIEW public.v_classmates AS

SELECT DISTINCT
    sc1.user_id,
    sc2.user_id AS classmate_id,
    u.full_name AS classmate_name,
    c.course_id,
    c.subject,
    c.course_number,
    c.title AS course_title,
    sc1.term_label,
    sc1.status AS user_course_status,
    sc2.status AS classmate_course_status

FROM public.student_courses sc1

         JOIN public.student_courses sc2
              ON sc1.course_id = sc2.course_id
                  AND sc1.term_label = sc2.term_label
                  AND sc1.user_id <> sc2.user_id

         JOIN public.users u
              ON sc2.user_id = u.user_id

         JOIN public.users current_user_record
              ON sc1.user_id = current_user_record.user_id
                  AND u.university_id = current_user_record.university_id

         JOIN public.courses c
              ON sc1.course_id = c.course_id
                  AND c.university_id = u.university_id;

