-- ════════════════════════════════════════════════════════════════════════
-- Qoshul.az — 0054: ÇAT SİYAHISI BƏRPASI (canlı diaqnoz, 2026-12-21)
--
-- SIMPTOM (istehsalat, iki real hesabla yoxlanıb):
--   `chat_send` İŞLƏYİR, `chat_history` İŞLƏYİR, `chat_open` İŞLƏYİR —
--   amma `chat_conversations` hər çağırışda 500 verir:
--     42883: operator does not exist: uuid = text
--   Nəticə: Mesajlar tabı HƏMİŞƏ boş qalır → istifadəçi söhbəti görə bilmir,
--   „bir hesab digərinə mesaj yaza bilmir“ təsəvvürü yaranır (mesaj getdikdən
--   sonra belə siyahıda görünmür).
--
-- KÖK SƏBƏB: `conversations.event_id` / `conversations.group_id` sütunları
--   text-dir (0015), `events.id` / `groups.id` isə canlı bazada uuid tipində
--   çıxış edir. 0015/0020/0030-dakı `left join ... on e.id = c.event_id`
--   ifadəsi `uuid = text` müqayisəsi yaradır → plpgsql planlaşdırma mərhələsində
--   xəta (məlumatdan asılı deyil: yeni hesabda da eyni xəta).
--
-- HƏLL: hər iki tərəf açıq şəkildə `::text`-ə çevrilir — sütun tipi text və
--   ya uuid olsun, müqayisə həmişə `text = text` olur. Funksiya kontraktı
--   (jsonb, sahə adları, sıralama, unread hesabı) DƏYİŞMİR — klient
--   (ChatBackend.parseConversations) eyni parserlə işləyir.
--
-- İDEMPOTENTDİR: CREATE OR REPLACE + eyni GRANT-lar. Məlumat toxunmur.
-- ════════════════════════════════════════════════════════════════════════

BEGIN;

CREATE OR REPLACE FUNCTION public.chat_conversations()
 RETURNS jsonb
 LANGUAGE plpgsql
 STABLE
 SECURITY DEFINER
 SET search_path TO 'public', 'api', 'extensions'
AS $function$
declare
  me uuid := auth.uid();
begin
  if me is null then raise exception 'NOT_AUTHENTICATED'; end if;

  return coalesce((
    select jsonb_agg(t)
    from (
      select
        c.id::text as id,
        c.kind,
        case c.kind
          when 'DM' then coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), 'İstifadəçi')
          when 'EVENT' then coalesce(e.title, 'Tədbir söhbəti')
          else coalesce(g.name, 'Qrup söhbəti')
        end as title,
        case c.kind
          when 'DM' then coalesce((
            select (p2.photo_urls -> 0 ->> 'url') from public.profiles p2
            where p2.id::text = (
              select cp2.profile_id::text from public.conversation_participants cp2
              where cp2.conversation_id = c.id and cp2.profile_id <> me limit 1
            )
          ), '')
          else ''
        end as avatar_url,
        case c.kind
          when 'DM' then coalesce((
            select cp2.profile_id::text from public.conversation_participants cp2
            where cp2.conversation_id = c.id and cp2.profile_id <> me limit 1
          ), '')
          else ''
        end as other_id,
        -- 0054: tip-sabit çıxış (uuid/text fərqi müqaviləyə təsir etmir)
        c.event_id::text as event_id,
        c.group_id::text as group_id,
        coalesce((
          select left(m.body, 120) from public.chat_messages m
          where m.conversation_id = c.id and m.deleted_at is null
            and m.id > coalesce(cp.cleared_before, 0)
          order by m.id desc limit 1
        ), '') as last_message,
        coalesce((
          select (m.sender_id = me) from public.chat_messages m
          where m.conversation_id = c.id and m.deleted_at is null
            and m.id > coalesce(cp.cleared_before, 0)
          order by m.id desc limit 1
        ), false) as last_mine,
        coalesce(c.last_message_at, c.created_at) as last_at,
        (
          select count(*) from public.chat_messages m
          where m.conversation_id = c.id
            and m.sender_id <> me
            and m.deleted_at is null
            and m.created_at > cp.last_read_at
            and m.id > coalesce(cp.cleared_before, 0)
        )::int as unread
      from public.conversations c
      join public.conversation_participants cp
        on cp.conversation_id = c.id and cp.profile_id = me
      left join public.profiles p
        on p.id::text = (
          select cp2.profile_id::text from public.conversation_participants cp2
          where cp2.conversation_id = c.id and cp2.profile_id <> me limit 1
        )
      -- 0054: hər iki tərəf text — uuid/text sürüşməsi bağlanır
      left join public.events e on e.id::text = c.event_id::text
      left join public.groups g on g.id::text = c.group_id::text
      order by coalesce(c.last_message_at, c.created_at) desc
      limit 200
    ) t
  ), '[]'::jsonb);
end;
$function$;

REVOKE ALL ON FUNCTION public.chat_conversations() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.chat_conversations() TO authenticated;
GRANT EXECUTE ON FUNCTION public.chat_conversations() TO service_role;

COMMIT;
