-- 서비스마다 자기 DB를 갖는다 (Database per Service).
-- 컨테이너를 빈 볼륨으로 처음 띄울 때 한 번만 실행된다.
-- DB를 추가했다면 `docker compose down -v` 로 볼륨을 지우고 다시 띄우거나 직접 CREATE DATABASE 를 실행한다.
CREATE DATABASE subart_user;
CREATE DATABASE subart_content;
CREATE DATABASE subart_payment;
CREATE DATABASE subart_settlement;
CREATE DATABASE subart_order;
CREATE DATABASE subart_policy;
CREATE DATABASE subart_consumption;
CREATE DATABASE subart_notification;
