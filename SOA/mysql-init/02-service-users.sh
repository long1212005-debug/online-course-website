#!/bin/sh
set -eu
provision() {
    service=$1
    password=$2
    # Encode the value before passing it to SQL, including quotes and backslashes.
    encoded=$(printf %s "$password" | od -An -v -tx1 | tr -d ' \n')
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot <<SQL
SET SESSION sql_mode = '';
SET @password = CONVERT(UNHEX('$encoded') USING utf8mb4);
SET @stmt = CONCAT('CREATE USER IF NOT EXISTS ''${service}_app''@''%'' IDENTIFIED BY ', QUOTE(@password));
PREPARE create_account FROM @stmt;
EXECUTE create_account;
GRANT ALL PRIVILEGES ON \`${service}\\_service\\_db\`.* TO '${service}_app'@'%';
SQL
}
provision user "${USER_DB_PASSWORD:?}"
provision course "${COURSE_DB_PASSWORD:?}"
provision enrollment "${ENROLLMENT_DB_PASSWORD:?}"
provision payment "${PAYMENT_DB_PASSWORD:?}"
