create table if not exists chat_messages (
  id bigserial primary key,
  session_id text not null,
  role text not null,
  content text not null
);
create table if not exists memories (
  id bigserial primary key,
  fact text not null unique
);