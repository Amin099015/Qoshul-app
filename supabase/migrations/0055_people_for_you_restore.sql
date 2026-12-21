-- ════════════════════════════════════════════════════════════════════════
-- Qoshul.az — 0055: „İNSANLARI TAP“ SİYAHISININ BƏRPASI (2026-12-21)
--
-- SIMPTOM (canlı diaqnoz): `people_for_you` RPC-si istehsalatda YOXDUR —
--   PostgREST 404 / PGRST202 „Could not find the function public.people_for_you“.
--   Nəticə: „Sənə uyğun insanlar“ dəsti həmişə boş → istifadəçi yeni insan
--   tapa bilmir → söhbət başlatmaq mümkün olmur.
--
-- KÖK SƏBƏB: 0010/0012-də təyin olunan funksiya canlı bazaya düşməyib
--   (miqrasiya qeydə alınmayıb və ya sonrakı bərpa zamanı düşüb).
--   0043-cü miqrasiyanın `chat_history` üçün etdiyi kimi, bu fayl da
--   kanonik kontraktı bərpa edir — eyni ad, eyni imza (p_limit integer),
--   eyni jsonb sahə adları (PeopleScreen.parsePeopleCards uyğundur).
--
-- MÜQAVİLƏ (dəyişməz): jsonb massivi; hər elementdə
--   id, username, first_name, last_name, age, city, status, bio,
--   photo_url, interests[], common_interests[], distance_m, match_percent.
--
-- İDEMPOTENTDİR: CREATE OR REPLACE + GRANT. Məlumat toxunmur.
-- ════════════════════════════════════════════════════════════════════════

BEGIN;

CREATE OR REPLACE FUNCTION public.people_for_you(p_limit integer)
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path TO 'public', 'api', 'extensions'
AS $$
declare
  me uuid := auth.uid();
  my_city text;
  my_loc extensions.geography;
  my_interests text[];
  rec record;
  out_items jsonb := '[]'::jsonb;
  item jsonb;
  dist_m double precision;
  score int;
  n int := 0;
  lim int := coalesce(nullif(p_limit, 0), 20);
begin
  if me is null then
    return '[]'::jsonb;  -- anonim: boş siyahı — xəta deyil
  end if;

  select city, last_location into my_city, my_loc
    from public.profiles where id = me;
  my_city := coalesce(my_city, '');

  select coalesce(array_agg(category_slug), '{}') into my_interests
    from public.user_interests where profile_id = me;

  for rec in
    select p.id, p.username, p.first_name, p.last_name, p.birth_date,
           p.city, p.status, p.bio, p.photo_urls, p.map_visibility,
           p.show_distance, p.last_location, p.updated_at,
           (select count(*) from public.user_interests ui
             where ui.profile_id = p.id
               and ui.category_slug = any(my_interests)) as shared,
           coalesce((
             select coalesce(jsonb_agg(category_slug), '[]'::jsonb)
               from (select category_slug from public.user_interests
                      where profile_id = p.id order by category_slug limit 6) t),
             '[]'::jsonb) as interests_json,
           coalesce((
             select coalesce(jsonb_agg(c.slug), '[]'::jsonb) from (
               select t.slug from (select unnest(my_interests) as slug) t
                where t.slug in (select category_slug from public.user_interests
                                 where profile_id = p.id)
                limit 3
             ) c), '[]'::jsonb) as common_json
      from public.profiles p
     where p.id <> me
       and p.onboarded
       and not exists (select 1 from public.blocks b
                        where (b.blocker_id = me and b.blocked_id = p.id)
                           or (b.blocker_id = p.id and b.blocked_id = me))
       and not exists (select 1 from public.friendships f
                        where (f.requester_id = me and f.addressee_id = p.id)
                           or (f.requester_id = p.id and f.addressee_id = me))
       and not exists (select 1 from public.swipes s
                        where s.swiper_id = me and s.target_id = p.id)
     order by p.updated_at desc
     limit lim * 3
  loop
    dist_m := null;
    if my_loc is not null and rec.last_location is not null
       and rec.map_visibility <> 'OFF' then
      dist_m := round(st_distance(my_loc, rec.last_location)::numeric)::double precision;
    end if;

    score := least(20 * rec.shared, 40)
           + (case when rec.city = my_city and my_city <> '' then 20 else 0 end)
           + (case when coalesce(rec.photo_urls -> 0 ->> 'url', '') <> '' then 12 else 0 end)
           + (case when coalesce(rec.status, '') <> '' or coalesce(rec.bio, '') <> ''
                   then 8 else 0 end)
           + (case when dist_m is not null and dist_m < 5000 then 12
                   when dist_m is not null and dist_m < 20000 then 6 else 0 end)
           + 12;
    score := greatest(5, least(score, 99));

    item := jsonb_build_object(
      'id', rec.id,
      'username', coalesce(rec.username, ''),
      'first_name', coalesce(rec.first_name, ''),
      'last_name', coalesce(rec.last_name, ''),
      'age', case when rec.birth_date is null then null
                  else date_part('year', age(rec.birth_date))::int end,
      'city', coalesce(rec.city, ''),
      'status', coalesce(rec.status, ''),
      'bio', left(coalesce(rec.bio, ''), 120),
      -- 0055: birbaşa jsonb oxunuşu — first_photo_url asılılığı yoxdur
      'photo_url', coalesce(rec.photo_urls -> 0 ->> 'url', ''),
      'interests', rec.interests_json,
      'common_interests', rec.common_json,
      'distance_m', case when rec.show_distance then dist_m else null end,
      'match_percent', score
    );

    out_items := out_items || item;
    n := n + 1;
    exit when n >= lim;
  end loop;

  return out_items;
end $$;

REVOKE ALL ON FUNCTION public.people_for_you(integer) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.people_for_you(integer) TO authenticated;
GRANT EXECUTE ON FUNCTION public.people_for_you(integer) TO service_role;

COMMIT;
