INSERT INTO public.chat_settings (user_id)
SELECT user_id
FROM public.users
    ON CONFLICT (user_id) DO NOTHING;

CREATE OR REPLACE FUNCTION public.initialize_chat_settings()
    RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
INSERT INTO public.chat_settings (user_id)
VALUES (NEW.user_id)
    ON CONFLICT (user_id) DO NOTHING;

RETURN NEW;
END;
$$;

CREATE TRIGGER trg_initialize_chat_settings
    AFTER INSERT ON public.users
    FOR EACH ROW
    EXECUTE FUNCTION public.initialize_chat_settings();

