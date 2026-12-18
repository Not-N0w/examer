create or replace function user_today(p_user_id bigint) returns date as $$
    select (now() at time zone timezone)::date from users where id = p_user_id;
$$ language sql;

create or replace function check_exam_moderator(p_user_id bigint, p_exam_id bigint) returns void as $$
begin
    if not exists (
        select 1 from exam_member
        where user_id = p_user_id
          and exam_id = p_exam_id
          and role in ('OWNER', 'MODERATOR')
          and not is_blocked
    ) then
        raise exception 'User % is not a moderator of exam %', p_user_id, p_exam_id;
    end if;
end;
$$ language plpgsql;

create or replace function review_change_request(p_cr_id bigint, p_moderator_id bigint, p_accept boolean)
returns void as $$
declare
    request record;
begin
    select cr.card_id, c.exam_id, cr.note_id, cr.new_answer, cr.status, e.stage
    into request
    from change_request cr
    join card c on c.id = cr.card_id
    join exam e on e.id = c.exam_id
    where cr.id = p_cr_id
    for update of cr, c
    for share of e;

    if not found then
        raise exception 'Change request % not found', p_cr_id;
    end if;
    perform check_exam_moderator(p_moderator_id, request.exam_id);
    if request.status <> 'PENDING' then
        raise exception 'Change request % is already %', p_cr_id, request.status;
    end if;
    if p_accept and request.stage = 'FINISHED' then
        raise exception 'Cannot accept change request: exam is FINISHED';
    end if;

    update change_request
    set status = case when p_accept then 'ACCEPTED' else 'REJECTED' end,
        moderator_id = p_moderator_id,
        reviewed_at = clock_timestamp()
    where id = p_cr_id;

    if p_accept then
        update card
        set answer = case
                when answer is null or answer ~ '^[[:space:]]*$' then request.new_answer
                else answer || E'\n\n' || request.new_answer
            end,
            is_fixed = true
        where id = request.card_id;

        update card_progress set coef = 0, next_review = null where card_id = request.card_id;
        delete from note where id = request.note_id;
    else
        update note set status = 'LOCAL' where id = request.note_id;
    end if;
end;
$$ language plpgsql;

create or replace function apply_change_request(p_cr_id bigint, p_moderator_id bigint) returns void as $$
    select review_change_request(p_cr_id, p_moderator_id, true);
$$ language sql;

create or replace function submit_change_request(p_cr_id bigint, p_moderator_id bigint) returns void as $$
    select apply_change_request(p_cr_id, p_moderator_id);
$$ language sql;

create or replace function reject_change_request(p_cr_id bigint, p_moderator_id bigint) returns void as $$
    select review_change_request(p_cr_id, p_moderator_id, false);
$$ language sql;

create or replace function join_exam(p_user_id bigint, p_invite_code varchar) returns bigint as $$
declare
    v_exam_id bigint;
begin
    select id into v_exam_id from exam where invite_code = p_invite_code;

    if not found then
        raise exception 'Invalid invite code';
    end if;

    if exists (select 1 from exam_member where user_id = p_user_id and exam_id = v_exam_id) then
        raise exception 'User % is already a member or blocked in exam %', p_user_id, v_exam_id;
    end if;

    insert into exam_member (user_id, exam_id, priority)
    select p_user_id, v_exam_id, coalesce(max(priority), 0) + 1
    from exam_member where user_id = p_user_id;

    insert into card_progress (user_id, card_id)
    select p_user_id, id from card where exam_id = v_exam_id
    on conflict (user_id, card_id) do nothing;

    return v_exam_id;
end;
$$ language plpgsql;

create or replace function push_note_as_change_request(p_note_id bigint) returns bigint as $$
declare
    proposal record;
    v_cr_id bigint;
begin
    select n.card_id, n.user_id, n.text, n.status, e.stage into proposal
    from note n
    join card c on c.id = n.card_id
    join exam e on e.id = c.exam_id
    where n.id = p_note_id
    for update of n;

    if not found then
        raise exception 'Note % not found', p_note_id;
    end if;
    if proposal.status <> 'LOCAL' then
        raise exception 'Note % is already %', p_note_id, proposal.status;
    end if;
    if proposal.stage = 'FINISHED' then
        raise exception 'Cannot push note as change request: exam is FINISHED';
    end if;

    update change_request set note_id = null where note_id = p_note_id;

    insert into change_request (card_id, author_id, note_id, new_answer)
    values (proposal.card_id, proposal.user_id, p_note_id, proposal.text)
    returning id into v_cr_id;

    update note set status = 'PROPOSED' where id = p_note_id;

    return v_cr_id;
end;
$$ language plpgsql;

update change_request cr
set new_answer = n.text
from note n
where cr.note_id = n.id
  and cr.card_id = n.card_id
  and cr.status = 'PENDING'
  and right(cr.new_answer, length(n.text) + 2) = E'\n\n' || n.text;
